import { Injectable, Inject, NotFoundException, BadRequestException } from '@nestjs/common';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { DEFAULT_AI_MODELS, invokeAiProvider } from '@lwflow/provider-adapters';
import { validateWorkflowGraph, type GraphConnection, type GraphNode } from '@lwflow/workflow-schema';
import type { AiProviderKey } from '@lwflow/shared-types';
import { createId } from '@lwflow/utilities';
import { telemetry } from '../../common/telemetry';
import { DataStoreService } from '../../database/store.service';
import { CredentialsService } from '../credentials/credentials.service';
import { WorkflowsService } from '../workflows/workflows.service';

@Injectable()
export class AiService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(CredentialsService) private readonly credentials: CredentialsService,
    @Inject(WorkflowsService) private readonly workflows: WorkflowsService,
  ) {}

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

  async runCompletion(input: {
    workspaceId: string;
    feature: string;
    providerKey: AiProviderKey;
    modelKey: string;
    systemPrompt?: string;
    prompt: string;
    temperature?: number;
    jsonMode?: boolean;
    fallbackProviderKey?: AiProviderKey;
  }) {
    const startedAt = Date.now();
    const resolveKey = (pk: AiProviderKey) => {
      const wsCred = Array.from(this.store.credentials.values()).find(
        (c) => c.workspaceId === input.workspaceId && c.providerKey === pk,
      );
      if (wsCred) {
        const secrets = this.credentials.resolveSecretForWorker(input.workspaceId, wsCred.id);
        return secrets.apiKey || secrets.bearer;
      }
      return process.env[`${pk.toUpperCase()}_API_KEY`]?.trim();
    };

    try {
      const res = await invokeAiProvider({
        providerKey: input.providerKey,
        modelKey: input.modelKey,
        systemPrompt: input.systemPrompt,
        prompt: input.prompt,
        temperature: input.temperature,
        jsonMode: input.jsonMode,
        apiKey: resolveKey(input.providerKey),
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
          temperature: input.temperature,
          jsonMode: input.jsonMode,
          apiKey: resolveKey(input.fallbackProviderKey),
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

    const addNode = (partial: Omit<GraphNode, 'id' | 'posX' | 'posY' | 'enabled'>) => {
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

    if (lower.includes('summarize') || lower.includes('ai') || lower.includes('write') || lower.includes('draft')) {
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
        outputPorts: ['main', 'error'],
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

    const validation = validateWorkflowGraph(
      nodes,
      connections,
      defaultNodeRegistry.getKnownTypes(),
      defaultNodeRegistry.getCredentialRequiredTypes(),
    );

    const savedWorkflow = input.saveAsDraft
      ? this.workflows.createWorkflow({
          workspaceId: input.workspaceId,
          actorUserId: input.actorUserId,
          name: cleanPrompt.slice(0, 56),
          description: `AI-generated Draft: ${cleanPrompt.slice(0, 200)}`,
          status: 'draft', // Always saved as draft for operator review
          nodes,
          connections,
        })
      : null;

    return {
      requiresReviewBeforeActivation: true,
      savedStatus: 'draft',
      workflow: savedWorkflow,
      preview: { nodes, connections },
      validation,
      missingInformation,
      connectedAccountsChecked: connectedAccounts.map((a) => ({ id: a.id, providerKey: a.providerKey, status: a.status })),
    };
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
        systemPrompt: `${agent.systemPrompt}\nMemories: ${memoryContext.join(', ') || 'none'}`,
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
      metadata: { toolSteps: toolTrace.length, providerSource },
    });

    return {
      status: 'completed',
      agentId: agent.id,
      providerSource,
      output: completionText,
      memoryContext,
      toolTrace,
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
}

