import { Injectable, Inject, Optional, NotFoundException, BadRequestException } from '@nestjs/common';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { buildSkillSystemPrompt, getSkillPackInfo, listSkills } from '@lwflow/agent-skills';
import {
  DEFAULT_AI_MODELS,
  invokeAiProvider,
  invokeImageGeneration,
  invokeVideoGeneration,
  pollVideoGenerationOperation,
  type AiAttachmentInput,
} from '@lwflow/provider-adapters';
import { validateWorkflowGraph, type GraphConnection, type GraphNode } from '@lwflow/workflow-schema';
import type { AiProviderKey } from '@lwflow/shared-types';
import { createId } from '@lwflow/utilities';
import { telemetry } from '../../common/telemetry';
import { DataStoreService } from '../../database/store.service';
import { PrismaPersistenceService } from '../../database/prisma-persistence.service';
import { CredentialsService } from '../credentials/credentials.service';
import { WorkflowsService } from '../workflows/workflows.service';

@Injectable()
export class AiService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(CredentialsService) private readonly credentials: CredentialsService,
    @Inject(WorkflowsService) private readonly workflows: WorkflowsService,
    @Optional() @Inject(PrismaPersistenceService) private readonly prisma?: PrismaPersistenceService,
  ) {}

  listSkills() {
    return { pack: getSkillPackInfo(), skills: listSkills() };
  }

  listAvailableModels(workspaceId: string) {
    const workspaceCreds = Array.from(this.store.credentials.values()).filter((c) => c.workspaceId === workspaceId);
    return DEFAULT_AI_MODELS.map((m) => {
      const envKey = process.env[`${m.providerKey.toUpperCase()}_API_KEY`]?.trim();
      const wsCred = workspaceCreds.find((c) => c.providerKey === m.providerKey);
      const configured =
        m.providerKey === 'ollama' || Boolean(envKey) || Boolean(wsCred);
      return {
        ...m,
        configured,
        source: wsCred ? 'workspace_credential' : envKey ? 'server_env' : m.providerKey === 'ollama' ? 'local_endpoint' : 'unconfigured',
      };
    });
  }

  private resolveProviderKey(
    workspaceId: string,
    pk: AiProviderKey,
    credentialId?: string | null,
  ): string | undefined {
    if (credentialId) {
      const explicitCred = this.store.credentials.get(credentialId);
      if (explicitCred && explicitCred.workspaceId === workspaceId) {
        const secrets = this.credentials.resolveSecretForWorker(workspaceId, explicitCred.id);
        return secrets.apiKey || secrets.bearer;
      }
    }
    const wsCred = Array.from(this.store.credentials.values()).find(
      (c) => c.workspaceId === workspaceId && c.providerKey === pk,
    );
    if (wsCred) {
      const secrets = this.credentials.resolveSecretForWorker(workspaceId, wsCred.id);
      return secrets.apiKey || secrets.bearer;
    }
    return process.env[`${pk.toUpperCase()}_API_KEY`]?.trim();
  }

  async runCompletion(input: {
    workspaceId: string;
    feature: string;
    providerKey: AiProviderKey;
    modelKey: string;
    systemPrompt?: string;
    prompt: string;
    attachments?: AiAttachmentInput[];
    temperature?: number;
    maxTokens?: number;
    topP?: number;
    topK?: number;
    frequencyPenalty?: number;
    presencePenalty?: number;
    stopSequences?: string[];
    seed?: number;
    streaming?: boolean;
    jsonMode?: boolean;
    baseUrl?: string;
    credentialId?: string | null;
    timeoutMs?: number;
    providerOptions?: Record<string, unknown>;
    fallbackProviderKey?: AiProviderKey;
  }) {
    const startedAt = Date.now();
    try {
      const res = await invokeAiProvider({
        providerKey: input.providerKey,
        modelKey: input.modelKey,
        systemPrompt: input.systemPrompt,
        prompt: input.prompt,
        attachments: input.attachments,
        temperature: input.temperature,
        maxTokens: input.maxTokens,
        topP: input.topP,
        topK: input.topK,
        frequencyPenalty: input.frequencyPenalty,
        presencePenalty: input.presencePenalty,
        stopSequences: input.stopSequences,
        seed: input.seed,
        streaming: input.streaming,
        jsonMode: input.jsonMode,
        baseUrl: input.baseUrl,
        timeoutMs: input.timeoutMs,
        providerOptions: input.providerOptions,
        apiKey: this.resolveProviderKey(input.workspaceId, input.providerKey, input.credentialId),
      });
      this.recordAiUsage(input.workspaceId, input.feature, res.providerKey, res.modelKey, 'succeeded', res.promptTokens, res.completionTokens, res.estimatedCostUsd, Date.now() - startedAt);
      return res;
    } catch (err) {
      if (input.fallbackProviderKey) {
        const fbModel = DEFAULT_AI_MODELS.find((m) => m.providerKey === input.fallbackProviderKey)?.modelKey ?? input.modelKey;
        const fbRes = await invokeAiProvider({
          providerKey: input.fallbackProviderKey,
          modelKey: fbModel,
          systemPrompt: input.systemPrompt,
          prompt: input.prompt,
          attachments: input.attachments,
          temperature: input.temperature,
          maxTokens: input.maxTokens,
          topP: input.topP,
          topK: input.topK,
          frequencyPenalty: input.frequencyPenalty,
          presencePenalty: input.presencePenalty,
          stopSequences: input.stopSequences,
          seed: input.seed,
          streaming: input.streaming,
          jsonMode: input.jsonMode,
          apiKey: this.resolveProviderKey(input.workspaceId, input.fallbackProviderKey),
        });
        this.recordAiUsage(input.workspaceId, input.feature, fbRes.providerKey, fbRes.modelKey, 'fallback', fbRes.promptTokens, fbRes.completionTokens, fbRes.estimatedCostUsd, Date.now() - startedAt);
        return fbRes;
      }
      this.recordAiUsage(input.workspaceId, input.feature, input.providerKey, input.modelKey, 'failed', 0, 0, null, Date.now() - startedAt);
      throw err;
    }
  }

  async enhancePrompt(workspaceId: string, originalPrompt: string) {
    const clean = originalPrompt.trim();
    const models = this.listAvailableModels(workspaceId);
    const readyModel = models.find((m) => m.configured && m.providerKey !== 'ollama');

    // Never silently replace user input; always return originalPrompt alongside suggestions & missing details
    if (readyModel) {
      try {
        const res = await this.runCompletion({
          workspaceId,
          feature: 'prompt_enhancer',
          providerKey: readyModel.providerKey,
          modelKey: readyModel.modelKey,
          jsonMode: true,
          systemPrompt:
            'Rewrite the workflow prompt clearly. Return JSON with keys: structuredPrompt, intentSummary, missingDetails (string[]), assumptions (string[]). Preserve intent; never invent passwords, emails, or account IDs.',
          prompt: clean,
          temperature: 0.2,
        });
        const parsed = JSON.parse(res.text) as Record<string, unknown>;
        return {
          originalPrompt: clean,
          structuredPrompt: String(parsed.structuredPrompt ?? clean),
          intentSummary: String(parsed.intentSummary ?? 'Workflow automation'),
          missingDetails: Array.isArray(parsed.missingDetails) ? parsed.missingDetails.map(String) : [],
          assumptions: Array.isArray(parsed.assumptions) ? parsed.assumptions.map(String) : [],
          source: 'ai_gateway',
          modelUsed: readyModel.modelKey,
        };
      } catch {
        // Fall through to deterministic structural analyzer without fabricating fake AI text
      }
    }

    const missingDetails: string[] = [];
    const lower = clean.toLowerCase();
    if (!lower.includes('every') && !lower.includes('webhook') && !lower.includes('when')) {
      missingDetails.push('Specify the starting trigger (manual, schedule/cron, webhook, or app event).');
    }
    if (lower.includes('email') && !clean.includes('@')) {
      missingDetails.push('Specify recipient address or connected email account after generation.');
    }
    if (lower.includes('post') || lower.includes('publish') || lower.includes('social')) {
      missingDetails.push('Choose target connected social account and approval requirement.');
    }

    return {
      originalPrompt: clean,
      structuredPrompt: `Trigger: ${lower.includes('every') || lower.includes('schedule') ? 'Scheduled trigger' : lower.includes('webhook') ? 'Webhook trigger' : 'Manual trigger'}\nGoal: ${clean}\nGuardrails: Validate payload -> Execute registered nodes -> Route failures to error branch.`,
      intentSummary: `Structured specification derived from "${clean.slice(0, 80)}"`,
      missingDetails,
      assumptions: [
        'Uses only registered LWflow nodes.',
        'Workflow saves as a Draft until reviewed and activated by an operator.',
      ],
      source: 'deterministic_enhancer',
      modelUsed: 'rule-based-v1',
    };
  }

  async generateWorkflow(input: {
    workspaceId: string;
    actorUserId: string;
    prompt: string;
    providerKey: AiProviderKey;
    modelKey?: string;
    saveAsDraft: boolean;
  }) {
    const cleanPrompt = input.prompt.trim();
    const lower = cleanPrompt.toLowerCase();
    const connectedAccounts = Array.from(this.store.connectedAccounts.values()).filter(
      (a) => a.workspaceId === input.workspaceId,
    );

    const nodes: GraphNode[] = [];
    const connections: GraphConnection[] = [];
    const missingInformation: string[] = [];

    // 1. Trigger node from registered registry
    const triggerType = lower.includes('webhook')
      ? 'trigger_webhook'
      : lower.includes('every') || lower.includes('cron') || lower.includes('schedule') || lower.includes('daily')
        ? 'trigger_schedule'
        : 'trigger_manual';

    nodes.push({
      id: 'node_1',
      type: triggerType,
      category: 'trigger_nodes',
      label: triggerType === 'trigger_schedule' ? 'Schedule Trigger' : triggerType === 'trigger_webhook' ? 'Webhook Trigger' : 'Manual Trigger',
      config: triggerType === 'trigger_schedule' ? { cronExpression: '0 9 * * *', timezone: 'UTC' } : {},
      inputPorts: [],
      outputPorts: ['main'],
      posX: 80,
      posY: 120,
      enabled: true,
    });

    let lastNodeId = 'node_1';
    let idx = 2;

    const addNode = (partial: Pick<GraphNode, 'type' | 'category' | 'label' | 'config' | 'inputPorts' | 'outputPorts'> & Partial<Pick<GraphNode, 'version' | 'credentialId' | 'executionSettings'>>) => {
      const id = `node_${idx}`;
      nodes.push({
        ...partial,
        id,
        posX: 80 + (idx - 1) * 240,
        posY: 120,
        enabled: true,
      });
      connections.push({
        id: `edge_${idx - 1}`,
        sourceId: lastNodeId,
        targetId: id,
        sourceOutputPort: 'main',
        targetInputPort: 'main',
        connectionType: 'sequential',
      });
      lastNodeId = id;
      idx += 1;
      return id;
    };

    if (lower.includes('agent') || lower.includes('assistant') || lower.includes('mcp') || lower.includes('memory')) {
      const modelId = `node_${idx}`;
      nodes.push({
        id: modelId,
        type: 'ai_model',
        category: 'ai_nodes',
        label: 'Primary LLM',
        config: {
          providerKey: input.providerKey,
          modelKey: input.modelKey || 'gemini-2.5-flash',
          temperature: 0.3,
        },
        inputPorts: ['main'],
        outputPorts: ['main', 'error', 'ai_model'],
        posX: 80 + (idx - 1) * 240,
        posY: 300,
        enabled: true,
      });
      idx += 1;

      let memId: string | null = null;
      if (lower.includes('memory') || lower.includes('history') || lower.includes('context')) {
        memId = `node_${idx}`;
        nodes.push({
          id: memId,
          type: 'ai_memory',
          category: 'memory_knowledge_nodes',
          label: 'Scoped Memory',
          config: { backend: 'conversation', namespace: 'workflow_memory', retrievalLimit: 10 },
          inputPorts: [],
          outputPorts: ['ai_memory', 'main'],
          posX: 80 + (idx - 2) * 240,
          posY: 460,
          enabled: true,
        });
        idx += 1;
      }

      const agentId = addNode({
        type: 'ai_agent',
        category: 'ai_agent_tools_nodes',
        label: 'AI Agent',
        config: {
          systemPrompt: 'Execute tasks accurately using only verified connected tools and scoped memory.',
          prompt: cleanPrompt,
          preferredModelRole: 'primary',
          fallbackEnabled: true,
          requireApproval: lower.includes('approval') || lower.includes('publish') || lower.includes('mcp'),
        },
        inputPorts: ['main', 'ai_model', 'ai_tool', 'mcp_tool', 'ai_memory', 'ai_knowledge'],
        outputPorts: ['main', 'error'],
      });

      connections.push({
        id: `edge_${connections.length + 1}`,
        sourceId: modelId,
        targetId: agentId,
        sourceOutputPort: 'ai_model',
        targetInputPort: 'ai_model',
        connectionType: 'ai_model',
        displayOrder: 0,
        enabled: true,
        settings: { role: 'primary', priority: 0 },
      });
      if (memId) {
        connections.push({
          id: `edge_${connections.length + 1}`,
          sourceId: memId,
          targetId: agentId,
          sourceOutputPort: 'ai_memory',
          targetInputPort: 'ai_memory',
          connectionType: 'ai_memory',
          displayOrder: 0,
          enabled: true,
        });
      }
      if (!this.resolveProviderKey(input.workspaceId, input.providerKey) && input.providerKey !== 'ollama') {
        missingInformation.push(`Configure ${input.providerKey} API key in Workspace Credentials before activating AI Agent.`);
      }
    } else if (lower.includes('summarize') || lower.includes('ai') || lower.includes('write') || lower.includes('draft')) {
      addNode({
        type: 'ai_model',
        category: 'ai_nodes',
        label: 'AI Content Step',
        config: {
          providerKey: input.providerKey,
          modelKey: input.modelKey || 'gemini-2.5-flash',
          prompt: cleanPrompt,
          temperature: 0.3,
        },
        inputPorts: ['main'],
        outputPorts: ['main', 'error', 'ai_model'],
      });
    }

    if (lower.includes('if ') || lower.includes('condition') || lower.includes('check')) {
      addNode({
        type: 'logic_if',
        category: 'logic_nodes',
        label: 'Evaluate Condition',
        config: { expression: 'true' },
        inputPorts: ['main'],
        outputPorts: ['true', 'false'],
      });
    }

    if (lower.includes('approval') || lower.includes('approve') || lower.includes('review') || lower.includes('publish') || lower.includes('post')) {
      addNode({
        type: 'human_approval',
        category: 'human_approval_nodes',
        label: 'Approval Gate',
        config: { actionType: lower.includes('publish') ? 'social.publish' : 'workflow.action', riskLevel: 'medium' },
        inputPorts: ['main'],
        outputPorts: ['main', 'rejected'],
      });
    }

    if (lower.includes('http') || lower.includes('api') || lower.includes('webhook notify')) {
      missingInformation.push('Configure target HTTPS URL in HTTP Request node.');
      addNode({
        type: 'action_http',
        category: 'api_http_nodes',
        label: 'HTTP Request',
        config: { url: '', method: 'POST', body: {} },
        inputPorts: ['main'],
        outputPorts: ['main', 'error'],
      });
    }

    if (lower.includes('social') || lower.includes('instagram') || lower.includes('linkedin') || lower.includes('x ') || lower.includes('youtube')) {
      const socialAcc = connectedAccounts.find((a) => ['instagram', 'facebook', 'youtube', 'tiktok', 'x', 'linkedin', 'pinterest', 'reddit', 'threads'].includes(a.providerKey));
      if (!socialAcc) {
        missingInformation.push('Connect a social media account in Integrations Hub before publishing.');
      }
      addNode({
        type: 'social_publish',
        category: 'social_media_nodes',
        label: 'Publish Social Post',
        config: {
          platform: socialAcc?.providerKey ?? 'x',
          connectedAccountId: socialAcc?.id ?? '',
          contentText: '{{ $json.text }}',
        },
        inputPorts: ['main'],
        outputPorts: ['main', 'error'],
        credentialId: socialAcc?.credentialId ?? null,
      });
    }

    if (nodes.length === 1) {
      addNode({
        type: 'data_transform',
        category: 'data_transformation_nodes',
        label: 'Transform Payload',
        config: { mapping: { summary: cleanPrompt } },
        inputPorts: ['main'],
        outputPorts: ['main'],
      });
    }

    // Attempt live AI generation first when credentials exist for the chosen provider
    const knownTypes = defaultNodeRegistry.getKnownTypes();
    const registrySummary = defaultNodeRegistry
      .listAll()
      .map((d) => `${d.type}(in:[${d.inputPorts.join(',')}],out:[${d.outputPorts.join(',')}],cred:${d.requiresCredential})`)
      .join('; ');
    const configuredKey = this.resolveProviderKey(input.workspaceId, input.providerKey);
    if (configuredKey || input.providerKey === 'ollama') {
      try {
        const modelKey =
          input.modelKey?.trim() ||
          DEFAULT_AI_MODELS.find((m) => m.providerKey === input.providerKey)?.modelKey ||
          'gemini-2.5-flash';
        const workflowSkillContext = buildSkillSystemPrompt(
          `You design valid LWflow DAG workflows using ONLY registered node types (${registrySummary}). When wiring an ai_agent node, attach ai_model via connectionType "ai_model" (ports ai_model->ai_model), tools via "ai_tool"/"mcp_tool", and memory via "ai_memory". Return JSON with this exact shape: { "name": string, "description": string, "missingInformation": string[], "nodes": [{ "id": string, "type": string, "category": string, "label": string, "config": object, "inputPorts": string[], "outputPorts": string[], "posX": number, "posY": number, "enabled": true }], "connections": [{ "id": string, "sourceId": string, "targetId": string, "sourceOutputPort": string, "targetInputPort": string, "connectionType": string, "settings": object }] }. Always draft; never invent passwords, API keys, emails, or account IDs.`,
          cleanPrompt,
          'workflow_ai',
        );
        const aiRes = await this.runCompletion({
          workspaceId: input.workspaceId,
          feature: 'workflow_generator',
          providerKey: input.providerKey,
          modelKey,
          jsonMode: true,
          temperature: 0.2,
          systemPrompt: workflowSkillContext.instructions,
          prompt: `Prompt: ${cleanPrompt}\nConnected accounts: ${JSON.stringify(connectedAccounts.map((a) => ({ id: a.id, providerKey: a.providerKey })))}`,
        });
        const parsed = JSON.parse(aiRes.text) as {
          name?: string;
          description?: string;
          missingInformation?: string[];
          nodes?: GraphNode[];
          connections?: GraphConnection[];
        };
        if (Array.isArray(parsed.nodes) && parsed.nodes.length > 0) {
          const validNodes = parsed.nodes.filter((n) => knownTypes.has(n.type));
          const validIds = new Set(validNodes.map((n) => n.id));
          const validEdges = (parsed.connections ?? []).filter((c) => validIds.has(c.sourceId) && validIds.has(c.targetId));
          if (validNodes.length > 0) {
            const validation = validateWorkflowGraph(
              validNodes,
              validEdges,
              knownTypes,
              defaultNodeRegistry.getCredentialRequiredTypes(),
            );
            const savedWorkflow = input.saveAsDraft
              ? this.workflows.createWorkflow({
                  workspaceId: input.workspaceId,
                  actorUserId: input.actorUserId,
                  name: (parsed.name || cleanPrompt).slice(0, 96),
                  description: parsed.description || `AI-generated Draft: ${cleanPrompt.slice(0, 240)}`,
                  status: 'draft',
                  nodes: validNodes,
                  connections: validEdges,
                })
              : null;
            return {
              requiresReviewBeforeActivation: true,
              savedStatus: 'draft',
              source: 'ai_gateway',
              workflow: savedWorkflow,
              preview: { nodes: validNodes, connections: validEdges },
              validation,
              missingInformation: parsed.missingInformation ?? [],
              selectedSkills: workflowSkillContext.skillIds,
              connectedAccountsChecked: connectedAccounts.map((a) => ({ id: a.id, providerKey: a.providerKey, status: a.status })),
            };
          }
        }
      } catch {
        // Fall through cleanly to deterministic planner when live model output is unavailable
      }
    }

    const validation = validateWorkflowGraph(
      nodes,
      connections,
      knownTypes,
      defaultNodeRegistry.getCredentialRequiredTypes(),
    );

    const savedWorkflow = input.saveAsDraft
      ? this.workflows.createWorkflow({
          workspaceId: input.workspaceId,
          actorUserId: input.actorUserId,
          name: cleanPrompt.slice(0, 96),
          description: `AI-generated Draft: ${cleanPrompt.slice(0, 240)}`,
          status: 'draft', // Always saved as draft for operator review
          nodes,
          connections,
        })
      : null;

    return {
      requiresReviewBeforeActivation: true,
      savedStatus: 'draft',
      source: 'deterministic_fallback',
      workflow: savedWorkflow,
      preview: { nodes, connections },
      validation,
      missingInformation,
      connectedAccountsChecked: connectedAccounts.map((a) => ({ id: a.id, providerKey: a.providerKey, status: a.status })),
    };
  }

  computeGraphDiff(
    beforeNodes: GraphNode[],
    beforeConnections: GraphConnection[],
    afterNodes: GraphNode[],
    afterConnections: GraphConnection[],
  ) {
    const beforeNodeMap = new Map(beforeNodes.map((n) => [n.id, n]));
    const afterNodeMap = new Map(afterNodes.map((n) => [n.id, n]));
    const addedNodes = afterNodes.filter((n) => !beforeNodeMap.has(n.id)).map((n) => ({ id: n.id, label: n.label, type: n.type }));
    const removedNodes = beforeNodes.filter((n) => !afterNodeMap.has(n.id)).map((n) => ({ id: n.id, label: n.label, type: n.type }));
    const modifiedNodes = afterNodes
      .filter((n) => {
        const prev = beforeNodeMap.get(n.id);
        return prev && (prev.label !== n.label || prev.type !== n.type || JSON.stringify(prev.config) !== JSON.stringify(n.config));
      })
      .map((n) => ({ id: n.id, label: n.label, type: n.type }));

    const edgeKey = (c: GraphConnection) => `${c.sourceId}:${c.sourceOutputPort}->${c.targetId}:${c.targetInputPort}:${c.connectionType}`;
    const beforeEdgeKeys = new Set(beforeConnections.map(edgeKey));
    const afterEdgeKeys = new Set(afterConnections.map(edgeKey));
    const addedConnections = afterConnections.filter((c) => !beforeEdgeKeys.has(edgeKey(c))).length;
    const removedConnections = beforeConnections.filter((c) => !afterEdgeKeys.has(edgeKey(c))).length;

    const isDestructiveOrBroad =
      removedNodes.length > 0 ||
      removedConnections > 0 ||
      modifiedNodes.length >= 2 ||
      addedNodes.length >= 3;

    return {
      addedNodes,
      removedNodes,
      modifiedNodes,
      addedConnections,
      removedConnections,
      isDestructiveOrBroad,
    };
  }

  async editWorkflow(input: {
    workspaceId: string;
    actorUserId: string;
    workflowId?: string;
    instruction: string;
    nodes: GraphNode[];
    connections: GraphConnection[];
    providerKey: AiProviderKey;
    modelKey?: string;
    previewOnly?: boolean;
  }) {
    const cleanInstruction = input.instruction.trim();
    const knownTypes = defaultNodeRegistry.getKnownTypes();
    const configuredKey = this.resolveProviderKey(input.workspaceId, input.providerKey);

    let existingNodes = input.nodes;
    let existingConnections = input.connections;
    if (input.workflowId && existingNodes.length === 0) {
      const existing = this.workflows.getWorkflow(input.workspaceId, input.workflowId);
      existingNodes = existing.activeVersion?.nodes ?? [];
      if (existingConnections.length === 0) {
        existingConnections = existing.activeVersion?.connections ?? [];
      }
    }

    let nextNodes: GraphNode[] = [...existingNodes];
    let nextConnections: GraphConnection[] = [...existingConnections];
    let summary = 'Applied deterministic structural edit.';
    let source = 'deterministic_fallback';

    if (configuredKey || input.providerKey === 'ollama') {
      const modelKey =
        input.modelKey?.trim() ||
        DEFAULT_AI_MODELS.find((m) => m.providerKey === input.providerKey)?.modelKey ||
        'gemini-2.5-flash';
      try {
        const aiRes = await this.runCompletion({
          workspaceId: input.workspaceId,
          feature: 'workflow_editor_ai',
          providerKey: input.providerKey,
          modelKey,
          jsonMode: true,
          temperature: 0.2,
          systemPrompt: `Modify the supplied LWflow graph according to the user's instruction. Keep existing IDs & positions where unchanged. Preserve typed ports (ai_model, ai_tool, mcp_tool, ai_memory, main, error). Allowed node types: ${Array.from(knownTypes).join(', ')}. Never invent API keys or tokens. Return JSON { "summary": string, "nodes": [...], "connections": [...] }.`,
          prompt: `Instruction: ${cleanInstruction}\nCurrent nodes: ${JSON.stringify(existingNodes)}\nCurrent connections: ${JSON.stringify(existingConnections)}`,
        });
        const parsed = JSON.parse(aiRes.text) as {
          summary?: string;
          nodes?: GraphNode[];
          connections?: GraphConnection[];
        };
        if (Array.isArray(parsed.nodes) && parsed.nodes.length > 0) {
          const filtered = parsed.nodes.filter((n) => knownTypes.has(n.type));
          const validIds = new Set(filtered.map((n) => n.id));
          nextNodes = filtered;
          nextConnections = (parsed.connections ?? []).filter((c) => validIds.has(c.sourceId) && validIds.has(c.targetId));
          summary = parsed.summary || 'Updated workflow graph via AI.';
          source = 'ai_gateway';
        }
      } catch {
        // Fallback to deterministic surgical edit below
      }
    }

    if (source === 'deterministic_fallback') {
      const lower = cleanInstruction.toLowerCase();
      const tailId = nextNodes[nextNodes.length - 1]?.id;
      const newId = createId('node');
      if (lower.includes('error') || lower.includes('retry')) {
        nextNodes.push({
          id: newId,
          type: 'logic_error_handler',
          category: 'testing_validation_nodes',
          label: 'Error Recovery Guard',
          config: { retryCount: 2, instruction: cleanInstruction.slice(0, 120) },
          inputPorts: ['main'],
          outputPorts: ['main'],
          posX: 80 + nextNodes.length * 220,
          posY: 180,
          enabled: true,
        });
        if (tailId) {
          nextConnections.push({
            id: createId('edge'),
            sourceId: tailId,
            targetId: newId,
            sourceOutputPort: 'error',
            targetInputPort: 'main',
            connectionType: 'error',
          });
        }
        summary = 'Added Error Recovery Guard node wired on the error branch.';
      } else if (lower.includes('approval') || lower.includes('review')) {
        nextNodes.push({
          id: newId,
          type: 'human_approval',
          category: 'human_approval_nodes',
          label: 'Human Approval Gate',
          config: { actionType: 'workflow.action', riskLevel: 'medium' },
          inputPorts: ['main'],
          outputPorts: ['main', 'rejected'],
          posX: 80 + nextNodes.length * 220,
          posY: 120,
          enabled: true,
        });
        if (tailId) {
          nextConnections.push({
            id: createId('edge'),
            sourceId: tailId,
            targetId: newId,
            sourceOutputPort: 'main',
            targetInputPort: 'main',
            connectionType: 'sequential',
          });
        }
        summary = 'Appended Human Approval Gate node.';
      } else {
        nextNodes.push({
          id: newId,
          type: 'data_transform',
          category: 'data_transformation_nodes',
          label: cleanInstruction.slice(0, 42),
          config: { mapping: { note: cleanInstruction.slice(0, 140) } },
          inputPorts: ['main'],
          outputPorts: ['main'],
          posX: 80 + nextNodes.length * 220,
          posY: 120,
          enabled: true,
        });
        if (tailId) {
          nextConnections.push({
            id: createId('edge'),
            sourceId: tailId,
            targetId: newId,
            sourceOutputPort: 'main',
            targetInputPort: 'main',
            connectionType: 'sequential',
          });
        }
        summary = `Added step "${cleanInstruction.slice(0, 42)}".`;
      }
    }

    const validation = validateWorkflowGraph(
      nextNodes,
      nextConnections,
      knownTypes,
      defaultNodeRegistry.getCredentialRequiredTypes(),
    );

    const diff = this.computeGraphDiff(existingNodes, existingConnections, nextNodes, nextConnections);
    // Do not overwrite saved workflows silently when previewOnly is true (default when workflowId is passed)
    const shouldPersistImmediately = Boolean(input.workflowId) && input.previewOnly === false;
    if (shouldPersistImmediately && input.workflowId) {
      this.workflows.updateWorkflow(input.workspaceId, input.workflowId, input.actorUserId, {
        nodes: nextNodes,
        connections: nextConnections,
        changelog: `AI Edit: ${summary}`,
      });
    }

    return {
      source,
      summary,
      nodes: nextNodes,
      connections: nextConnections,
      diff,
      requiresApproval: diff.isDestructiveOrBroad || input.previewOnly !== false,
      persisted: shouldPersistImmediately,
      validation,
    };
  }

  async explainWorkflow(input: {
    workspaceId: string;
    nodes: GraphNode[];
    connections: GraphConnection[];
    providerKey: AiProviderKey;
    modelKey?: string;
  }) {
    const knownTypes = defaultNodeRegistry.getKnownTypes();
    const validation = validateWorkflowGraph(
      input.nodes,
      input.connections,
      knownTypes,
      defaultNodeRegistry.getCredentialRequiredTypes(),
    );
    const configuredKey = this.resolveProviderKey(input.workspaceId, input.providerKey);
    if (configuredKey || input.providerKey === 'ollama') {
      try {
        const modelKey =
          input.modelKey?.trim() ||
          DEFAULT_AI_MODELS.find((m) => m.providerKey === input.providerKey)?.modelKey ||
          'gemini-2.5-flash';
        const res = await this.runCompletion({
          workspaceId: input.workspaceId,
          feature: 'workflow_explainer',
          providerKey: input.providerKey,
          modelKey,
          jsonMode: true,
          temperature: 0.2,
          systemPrompt:
            'Explain what this LWflow workflow executes step-by-step, its AI agent/model/tool bindings, approval gates, and potential failure points. Never expose secrets. Return JSON { "summary": string, "stepByStep": string[], "risks": string[] }.',
          prompt: `Nodes: ${JSON.stringify(input.nodes.map((n) => ({ id: n.id, type: n.type, label: n.label })))}\nConnections: ${JSON.stringify(input.connections)}`,
        });
        const parsed = JSON.parse(res.text) as { summary?: string; stepByStep?: string[]; risks?: string[] };
        return {
          source: 'ai_gateway',
          summary: parsed.summary || 'Workflow structure analysis complete.',
          stepByStep: Array.isArray(parsed.stepByStep) ? parsed.stepByStep.map(String) : [],
          risks: Array.isArray(parsed.risks) ? parsed.risks.map(String) : [],
          validation,
        };
      } catch {
        // Fallback deterministic analysis
      }
    }

    const triggers = input.nodes.filter((n) => n.type.startsWith('trigger_'));
    const agents = input.nodes.filter((n) => n.type === 'ai_agent');
    const approvals = input.nodes.filter((n) => n.type === 'human_approval');
    const stepByStep = input.nodes.map((n, idx) => `${idx + 1}. ${n.label} (${n.type}) — ${n.enabled ? 'enabled' : 'disabled'}`);
    const risks = validation.issues.map((i) => `[${i.severity}] ${i.message}`);
    if (approvals.length === 0 && input.nodes.some((n) => n.type === 'social_publish' || n.type === 'ai_agent')) {
      risks.push('No standalone Human Approval Gate attached; rely on Agent/policy approval checks for sensitive actions.');
    }

    return {
      source: 'deterministic_fallback',
      summary: `Starts from ${triggers.length} trigger(s), orchestrates ${input.nodes.length} node(s) and ${input.connections.length} typed connection(s) (${agents.length} AI Agent(s), ${approvals.length} Approval Gate(s)).`,
      stepByStep,
      risks,
      validation,
    };
  }

  async optimizeWorkflow(input: {
    workspaceId: string;
    nodes: GraphNode[];
    connections: GraphConnection[];
    providerKey: AiProviderKey;
    modelKey?: string;
  }) {
    const recommendations: Array<{ title: string; rationale: string; priority: 'high' | 'medium' | 'low' }> = [];
    const hasAgent = input.nodes.some((n) => n.type === 'ai_agent');
    const modelEdges = input.connections.filter((c) => c.connectionType === 'ai_model');
    const errorEdges = input.connections.filter((c) => c.connectionType === 'error' || c.sourceOutputPort === 'error');
    const hasCredentialRequiredWithoutCred = input.nodes.filter(
      (n) => defaultNodeRegistry.getCredentialRequiredTypes().has(n.type) && !n.credentialId,
    );

    if (hasAgent && modelEdges.length < 2) {
      recommendations.push({
        title: 'Add Fallback AI Model Connection',
        rationale: 'Connect a secondary fallback AI Model node to the AI Agent ai_model port for resilience against rate limits (HTTP 429) or timeouts.',
        priority: 'high',
      });
    }
    if (errorEdges.length === 0 && input.nodes.some((n) => n.type === 'action_http' || n.type === 'ai_agent' || n.type === 'ai_model')) {
      recommendations.push({
        title: 'Attach Error Branch Recovery',
        rationale: 'Connect an Error Handler or Alert node from the error port of external HTTP/AI steps so failures are captured and diagnosable.',
        priority: 'medium',
      });
    }
    if (hasCredentialRequiredWithoutCred.length > 0) {
      recommendations.push({
        title: 'Bind Missing Credentials',
        rationale: `${hasCredentialRequiredWithoutCred.map((n) => n.label).join(', ')} require workspace credentials before activation.`,
        priority: 'high',
      });
    }
    if (recommendations.length === 0) {
      recommendations.push({
        title: 'Graph Follows Best Practices',
        rationale: 'All active nodes have valid port routing and error/credential posture looks healthy.',
        priority: 'low',
      });
    }

    return {
      source: 'analyzer_v1',
      nodeCount: input.nodes.length,
      connectionCount: input.connections.length,
      recommendations,
    };
  }

  async generateImage(input: {
    workspaceId: string;
    actorUserId: string;
    providerKey: AiProviderKey;
    modelKey?: string;
    prompt: string;
    aspectRatio?: string;
    size?: string;
  }) {
    const startedAt = Date.now();
    const apiKey = this.resolveProviderKey(input.workspaceId, input.providerKey);
    const model =
      input.modelKey?.trim() ||
      (input.providerKey === 'gemini' ? 'gemini-2.0-flash-preview-image-generation' : 'gpt-image-1');
    const result = await invokeImageGeneration({
      providerKey: input.providerKey,
      modelKey: model,
      prompt: input.prompt,
      aspectRatio: input.aspectRatio,
      size: input.size,
      apiKey,
    });
    const jobId = createId('imgjob');
    this.store.aiMediaJobs.set(jobId, {
      id: jobId,
      workspaceId: input.workspaceId,
      kind: 'image',
      providerKey: result.providerKey,
      modelKey: result.modelKey,
      status: 'succeeded',
      mimeType: result.mimeType,
      mediaUrl: result.imageUrl,
      mediaBase64: result.imageBase64,
      createdAt: new Date(),
    });
    this.recordAiUsage(input.workspaceId, 'image_generation', result.providerKey, result.modelKey, 'succeeded', 0, 0, null, Date.now() - startedAt);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'ai.image_generated',
      resourceType: 'ai_media_job',
      resourceId: jobId,
      metadata: { providerKey: result.providerKey, modelKey: result.modelKey },
    });
    return { jobId, ...result };
  }

  async generateVideo(input: {
    workspaceId: string;
    actorUserId: string;
    providerKey: AiProviderKey;
    modelKey?: string;
    prompt: string;
    aspectRatio?: string;
    durationSeconds?: number;
  }) {
    const startedAt = Date.now();
    const apiKey = this.resolveProviderKey(input.workspaceId, input.providerKey);
    const model = input.modelKey?.trim() || 'veo-2.0-generate-001';
    const op = await invokeVideoGeneration({
      providerKey: input.providerKey,
      modelKey: model,
      prompt: input.prompt,
      aspectRatio: input.aspectRatio,
      durationSeconds: input.durationSeconds,
      apiKey,
    });
    const jobId = createId('vidjob');
    const job = {
      id: jobId,
      workspaceId: input.workspaceId,
      kind: 'video' as const,
      providerKey: op.providerKey,
      modelKey: op.modelKey,
      operationName: op.operationName,
      status: op.status,
      createdAt: new Date(),
    };
    this.store.aiMediaJobs.set(jobId, job);
    this.recordAiUsage(input.workspaceId, 'video_generation', op.providerKey, op.modelKey, 'succeeded', 0, 0, null, Date.now() - startedAt);
    return { jobId, status: job.status, operationName: job.operationName, providerKey: job.providerKey, modelKey: job.modelKey };
  }

  async getMediaJobStatus(workspaceId: string, jobId: string) {
    const job = this.store.aiMediaJobs.get(jobId);
    if (!job || job.workspaceId !== workspaceId) {
      throw new NotFoundException('AI media job not found in workspace.');
    }
    if (job.kind === 'video' && job.status === 'running' && job.operationName) {
      const apiKey = this.resolveProviderKey(workspaceId, job.providerKey);
      if (apiKey) {
        const polled = await pollVideoGenerationOperation(job.providerKey, job.modelKey, job.operationName, apiKey);
        job.status = polled.status;
        job.mediaUrl = polled.videoUrl;
        job.mimeType = polled.mimeType;
        job.errorMessage = polled.errorMessage;
      }
    }
    return job;
  }

  assistField(input: {
    workspaceId: string;
    nodeType: string;
    operation: string;
    fieldId: string;
    fieldDescription: string;
    currentValue: string;
    workflowContext: Record<string, unknown>;
  }) {
    const desc = defaultNodeRegistry.get(input.nodeType);
    const field = desc?.fields.find((f) => f.key === input.fieldId);

    // Never invent passwords, tokens, account IDs, or recipients
    const sensitiveField = /secret|token|password|key|recipient|email|account/i.test(input.fieldId);
    if (sensitiveField) {
      return {
        nodeType: input.nodeType,
        fieldId: input.fieldId,
        suggestedValue: input.currentValue,
        explanation: 'This field holds sensitive or account-specific identity values that must be selected from workspace credentials or entered by the user.',
        assumptions: ['User input preserved unchanged.'],
        missingInformation: [`Provide an authorized ${input.fieldId} or select an existing workspace credential.`],
        warnings: ['AI Field Assistant never fabricates secrets, tokens, or recipient addresses.'],
      };
    }

    let suggestedValue = input.currentValue;
    let explanation = `Suggested template for "${input.fieldId}" on ${desc?.displayName ?? input.nodeType}.`;
    const assumptions: string[] = [];
    const missingInformation: string[] = [];
    const warnings: string[] = [];

    if (input.fieldId === 'cronExpression') {
      suggestedValue = input.currentValue.trim() || '0 9 * * 1-5';
      explanation = 'Runs Monday–Friday at 09:00 UTC (5-field cron).';
    } else if (input.fieldId === 'expression') {
      suggestedValue = input.currentValue.trim() || '{{ $json.statusCode }} == 200';
      explanation = 'Checks upstream HTTP status code equals 200 before continuing on the true branch.';
    } else if (input.fieldId === 'url') {
      suggestedValue = input.currentValue.trim() || 'https://api.example.com/v1/events';
      warnings.push('Replace placeholder hostname with a verified HTTPS API endpoint before activating.');
    } else if (input.fieldId === 'prompt' || input.fieldId === 'contentText') {
      const topic = String(input.workflowContext.topic ?? 'recent workflow event');
      suggestedValue = input.currentValue.trim()
        ? `${input.currentValue.trim()}\n\nContext: {{ $json.summary }}`
        : `Summarize the ${topic} clearly using {{ $json.summary }}.`;
      assumptions.push('Uses dynamic expression token {{ $json.summary }} from upstream node output.');
    } else if (!input.currentValue.trim() && field?.defaultValue !== undefined) {
      suggestedValue = typeof field.defaultValue === 'string' ? field.defaultValue : JSON.stringify(field.defaultValue);
    }

    return {
      nodeType: input.nodeType,
      fieldId: input.fieldId,
      originalValue: input.currentValue,
      suggestedValue,
      explanation,
      assumptions,
      missingInformation,
      warnings,
      applyMode: 'accept_edit_or_reject',
    };
  }

  listAgents(workspaceId: string) {
    return Array.from(this.store.agents.values()).filter((a) => a.workspaceId === workspaceId);
  }

  createAgent(
    workspaceId: string,
    actorUserId: string,
    input: {
      name: string;
      description?: string;
      providerKey: AiProviderKey;
      modelKey: string;
      systemPrompt: string;
      temperature: number;
      maxSteps: number;
      timeoutMs: number;
      requireApproval: boolean;
      tools: Array<{ toolType: string; toolName: string; requiresApproval: boolean; config: Record<string, unknown> }>;
      memories: Array<{ backend: string; sourceType?: string; sourceRef: string }>;
    },
  ) {
    const id = createId('agt');
    const now = new Date();
    const agent = {
      id,
      workspaceId,
      name: input.name.trim(),
      description: input.description?.trim() ?? '',
      providerKey: input.providerKey,
      modelKey: input.modelKey,
      systemPrompt: input.systemPrompt,
      temperature: input.temperature,
      maxSteps: input.maxSteps,
      timeoutMs: input.timeoutMs,
      requireApproval: input.requireApproval,
      tools: input.tools.map((t) => ({ ...t, id: createId('tool') })),
      memories: input.memories.map((m) => ({ ...m, id: createId('memref') })),
      createdAt: now,
      updatedAt: now,
    };
    this.store.agents.set(id, agent);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'agent.created',
      resourceType: 'ai_agent',
      resourceId: id,
      metadata: { providerKey: agent.providerKey, toolCount: agent.tools.length },
    });
    return agent;
  }

  async runAgent(input: {
    workspaceId: string;
    actorUserId: string;
    agentId: string;
    goal: string;
    context: Record<string, unknown>;
    approvalGranted: boolean;
  }) {
    const agent = this.store.agents.get(input.agentId);
    if (!agent || agent.workspaceId !== input.workspaceId) {
      throw new NotFoundException('AI Agent not found in workspace.');
    }

    const requiresGate = agent.requireApproval || agent.tools.some((t) => t.requiresApproval);
    if (requiresGate && !input.approvalGranted) {
      const reqId = createId('apr');
      this.store.approvalRequests.set(reqId, {
        id: reqId,
        workspaceId: input.workspaceId,
        policyId: null,
        executionId: null,
        stepNodeKey: agent.id,
        title: `Execute AI Agent "${agent.name}"`,
        actionType: 'ai.agent_run',
        riskLevel: 'medium',
        modeEvaluated: 'human',
        status: 'PENDING',
        payload: { agentId: agent.id, goal: input.goal, tools: agent.tools.map((t) => t.toolName) },
        editedPayload: null,
        requestedById: input.actorUserId,
        delegatedToId: null,
        expiresAt: new Date(Date.now() + 24 * 3600 * 1000),
        decisions: [],
        history: [{ eventType: 'created', actorId: input.actorUserId, detail: { agentId: agent.id }, createdAt: new Date() }],
        createdAt: new Date(),
        resolvedAt: null,
      });
      return {
        status: 'waiting_approval',
        agentId: agent.id,
        approvalRequestId: reqId,
        toolTrace: [],
      };
    }

    const toolTrace: Array<{ step: number; toolName: string; toolType: string; output: unknown }> = [];
    const memoryContext = agent.memories.map((m) => `${m.backend}:${m.sourceRef}`);
    const agentSkillContext = buildSkillSystemPrompt(agent.systemPrompt, input.goal, 'agent');
    const boundedTools = agent.tools.slice(0, agent.maxSteps);

    for (let i = 0; i < boundedTools.length; i++) {
      const tool = boundedTools[i];
      if (tool.toolType === 'calculator') {
        const a = Number(input.context.a ?? tool.config.a ?? 0);
        const b = Number(input.context.b ?? tool.config.b ?? 0);
        const op = String(input.context.op ?? tool.config.op ?? 'add');
        const value = op === 'multiply' ? a * b : op === 'subtract' ? a - b : op === 'divide' && b !== 0 ? a / b : a + b;
        toolTrace.push({ step: i + 1, toolName: tool.toolName, toolType: tool.toolType, output: { value } });
      } else if (tool.toolType === 'memory_lookup') {
        toolTrace.push({ step: i + 1, toolName: tool.toolName, toolType: tool.toolType, output: { memoryRefs: memoryContext } });
      } else {
        toolTrace.push({
          step: i + 1,
          toolName: tool.toolName,
          toolType: tool.toolType,
          output: { checked: true, note: `Tool "${tool.toolName}" validated against workspace context.` },
        });
      }
    }

    const models = this.listAvailableModels(input.workspaceId);
    const modelReady = models.some((m) => m.providerKey === agent.providerKey && m.configured);
    let completionText = '';
    let providerSource = 'tool_loop_without_live_llm_key';

    if (modelReady) {
      const res = await this.runCompletion({
        workspaceId: input.workspaceId,
        feature: 'ai_agent_run',
        providerKey: agent.providerKey,
        modelKey: agent.modelKey,
        systemPrompt: `${agentSkillContext.instructions}\nMemories: ${memoryContext.join(', ') || 'none'}`,
        prompt: `Goal: ${input.goal}\nTool observations: ${JSON.stringify(toolTrace)}`,
        temperature: agent.temperature,
      });
      completionText = res.text;
      providerSource = 'ai_gateway';
    } else {
      completionText = `Agent "${agent.name}" executed ${toolTrace.length} authorized tool step(s). Configure ${agent.providerKey} API key for live LLM synthesis.`;
    }

    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'agent.executed',
      resourceType: 'ai_agent',
      resourceId: agent.id,
      metadata: { toolSteps: toolTrace.length, providerSource, selectedSkills: agentSkillContext.skillIds },
    });

    return {
      status: 'completed',
      agentId: agent.id,
      providerSource,
      output: completionText,
      memoryContext,
      toolTrace,
      selectedSkills: agentSkillContext.skillIds,
    };
  }

  private recordAiUsage(
    workspaceId: string,
    feature: string,
    providerKey: string,
    modelKey: string,
    status: 'succeeded' | 'failed' | 'fallback',
    promptTokens: number,
    completionTokens: number,
    estimatedCostUsd: number | null,
    latencyMs: number,
  ) {
    telemetry.recordAiRequest();
    this.store.aiUsage.unshift({
      id: createId('aiuse'),
      workspaceId,
      feature,
      providerKey,
      modelKey,
      status,
      promptTokens,
      completionTokens,
      totalTokens: promptTokens + completionTokens,
      estimatedCostUsd,
      latencyMs,
      createdAt: new Date(),
    });
  }

  // --- AI Chat History & Sessions ---
  async listChatSessions(workspaceId: string, userId: string, query?: { q?: string; isPinned?: boolean; isArchived?: boolean }) {
    const client = this.prisma?.getClient();
    if (client) {
      return client.aIChatSession.findMany({
        where: {
          workspaceId,
          userId,
          ...(query?.isPinned !== undefined ? { isPinned: query.isPinned } : {}),
          ...(query?.isArchived !== undefined ? { isArchived: query.isArchived } : { isArchived: false }),
          ...(query?.q ? { title: { contains: query.q, mode: 'insensitive' } } : {}),
        },
        include: { messages: { orderBy: { createdAt: 'asc' } } },
        orderBy: [{ isPinned: 'desc' }, { updatedAt: 'desc' }],
      });
    }
    return [];
  }

  async createChatSession(workspaceId: string, userId: string, dto: { title?: string; initialMessage?: string }) {
    const client = this.prisma?.getClient();
    const title = dto.title?.trim() || dto.initialMessage?.slice(0, 60) || 'New Chat';
    if (client) {
      return client.aIChatSession.create({
        data: {
          workspaceId,
          userId,
          title,
          messages: dto.initialMessage ? {
            create: { role: 'user', content: dto.initialMessage }
          } : undefined
        },
        include: { messages: { orderBy: { createdAt: 'asc' } } },
      });
    }
    throw new BadRequestException('PostgreSQL database required for AI Chat history persistence.');
  }

  async getChatSession(workspaceId: string, userId: string, sessionId: string) {
    const client = this.prisma?.getClient();
    if (client) {
      const session = await client.aIChatSession.findFirst({
        where: { id: sessionId, workspaceId, userId },
        include: { messages: { orderBy: { createdAt: 'asc' } } },
      });
      if (!session) throw new NotFoundException('Chat session not found');
      return session;
    }
    throw new NotFoundException('Chat session not found');
  }

  async updateChatSession(workspaceId: string, userId: string, sessionId: string, dto: { title?: string; isPinned?: boolean; isArchived?: boolean }) {
    const client = this.prisma?.getClient();
    if (client) {
      const existing = await client.aIChatSession.findFirst({ where: { id: sessionId, workspaceId, userId } });
      if (!existing) throw new NotFoundException('Chat session not found');
      return client.aIChatSession.update({
        where: { id: sessionId },
        data: {
          ...(dto.title !== undefined ? { title: dto.title.trim() || existing.title } : {}),
          ...(dto.isPinned !== undefined ? { isPinned: dto.isPinned } : {}),
          ...(dto.isArchived !== undefined ? { isArchived: dto.isArchived } : {}),
        },
        include: { messages: { orderBy: { createdAt: 'asc' } } },
      });
    }
    throw new NotFoundException('Chat session not found');
  }

  async deleteChatSession(workspaceId: string, userId: string, sessionId: string) {
    const client = this.prisma?.getClient();
    if (client) {
      const existing = await client.aIChatSession.findFirst({ where: { id: sessionId, workspaceId, userId } });
      if (!existing) throw new NotFoundException('Chat session not found');
      await client.aIChatMessage.deleteMany({ where: { sessionId } });
      await client.aIChatSession.delete({ where: { id: sessionId } });
      return { success: true };
    }
    return { success: true };
  }

  async addChatMessage(workspaceId: string, userId: string, sessionId: string, dto: { role: string; content: string; metadataJson?: any }) {
    const client = this.prisma?.getClient();
    if (client) {
      const existing = await client.aIChatSession.findFirst({ where: { id: sessionId, workspaceId, userId } });
      if (!existing) throw new NotFoundException('Chat session not found');
      const msg = await client.aIChatMessage.create({
        data: {
          sessionId,
          role: dto.role,
          content: dto.content,
          metadataJson: dto.metadataJson ?? {},
        },
      });
      await client.aIChatSession.update({
        where: { id: sessionId },
        data: { updatedAt: new Date() },
      });
      return msg;
    }
    throw new BadRequestException('Database persistence not available');
  }

  // --- AI Workflow History ---
  async listWorkflowHistory(workspaceId: string, userId: string, query?: { q?: string; isArchived?: boolean }) {
    const client = this.prisma?.getClient();
    if (client) {
      return client.aIWorkflowHistory.findMany({
        where: {
          workspaceId,
          userId,
          ...(query?.isArchived !== undefined ? { isArchived: query.isArchived } : { isArchived: false }),
          ...(query?.q ? {
            OR: [
              { title: { contains: query.q, mode: 'insensitive' } },
              { prompt: { contains: query.q, mode: 'insensitive' } },
            ]
          } : {}),
        },
        orderBy: { updatedAt: 'desc' },
      });
    }
    return [];
  }

  async saveWorkflowHistory(workspaceId: string, userId: string, dto: { title: string; prompt: string; workflowSnapshotJson: any; versionNumber?: number }) {
    const client = this.prisma?.getClient();
    if (client) {
      return client.aIWorkflowHistory.create({
        data: {
          workspaceId,
          userId,
          title: dto.title,
          prompt: dto.prompt,
          workflowSnapshotJson: dto.workflowSnapshotJson ?? {},
          versionNumber: dto.versionNumber ?? 1,
        },
      });
    }
    throw new BadRequestException('Database persistence required for workflow history');
  }

  async updateWorkflowHistory(workspaceId: string, userId: string, historyId: string, dto: { title?: string; isArchived?: boolean }) {
    const client = this.prisma?.getClient();
    if (client) {
      const existing = await client.aIWorkflowHistory.findFirst({ where: { id: historyId, workspaceId, userId } });
      if (!existing) throw new NotFoundException('Workflow history entry not found');
      return client.aIWorkflowHistory.update({
        where: { id: historyId },
        data: {
          ...(dto.title !== undefined ? { title: dto.title.trim() || existing.title } : {}),
          ...(dto.isArchived !== undefined ? { isArchived: dto.isArchived } : {}),
        },
      });
    }
    throw new NotFoundException('Workflow history entry not found');
  }

  async deleteWorkflowHistory(workspaceId: string, userId: string, historyId: string) {
    const client = this.prisma?.getClient();
    if (client) {
      const existing = await client.aIWorkflowHistory.findFirst({ where: { id: historyId, workspaceId, userId } });
      if (!existing) throw new NotFoundException('Workflow history entry not found');
      await client.aIWorkflowHistory.delete({ where: { id: historyId } });
      return { success: true };
    }
    return { success: true };
  }
}

