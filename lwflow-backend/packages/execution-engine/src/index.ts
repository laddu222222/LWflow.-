import {
  isResourceConnection,
  migrateLegacyWorkflowGraph,
  normalizePortAlias,
  topologicalSort,
  type GraphConnection,
  type GraphNode,
} from '@lwflow/workflow-schema';
import {
  NodeRegistry,
  type AgentConnectedMemoryBinding,
  type AgentConnectedModelBinding,
  type AgentConnectedToolBinding,
  type NodeRuntimeContext,
} from '@lwflow/node-sdk';
import { getModelCapabilities } from '@lwflow/provider-adapters';
import { redactSecrets } from '@lwflow/security';
import type { AiProviderKey } from '@lwflow/shared-types';

export interface StepExecutionRecord {
  nodeKey: string;
  nodeType: string;
  nodeLabel: string;
  attempt: number;
  status: 'succeeded' | 'failed' | 'waiting_approval' | 'skipped';
  input: Record<string, unknown>;
  output: Record<string, unknown>;
  activeOutputPort: string;
  errorCategory?: string;
  errorMessage?: string;
  durationMs: number;
  startedAt?: string;
  finishedAt?: string;
}

export interface ExecutionLogRecord {
  level: 'INFO' | 'WARN' | 'ERROR';
  nodeKey?: string;
  message: string;
  timestamp: string;
}

export interface GraphRunResult {
  status: 'SUCCEEDED' | 'FAILED' | 'WAITING_APPROVAL' | 'CANCELLED';
  pausedAtNodeKey?: string;
  steps: StepExecutionRecord[];
  logs: ExecutionLogRecord[];
  finalOutput: Record<string, unknown>;
  errorCategory?: string;
  errorSummary?: string;
  totalDurationMs: number;
}

export interface ApprovalDecisionHook {
  (params: {
    executionId: string;
    node: GraphNode;
    input: Record<string, unknown>;
  }): Promise<{ approved: boolean; pauseRequired: boolean; editedPayload?: Record<string, unknown>; reason?: string }>;
}

export interface SecretResolverHook {
  (credentialId: string): Promise<Record<string, string>>;
}

export interface GraphRunOptions {
  executionId: string;
  workspaceId: string;
  actorUserId?: string;
  nodes: GraphNode[];
  connections: GraphConnection[];
  initialPayload: Record<string, unknown>;
  resumeFromNodeKey?: string;
  resumeApproved?: boolean;
  priorStepOutputs?: Record<string, Record<string, unknown>>;
  registry: NodeRegistry;
  secretResolver?: SecretResolverHook;
  approvalHook?: ApprovalDecisionHook;
  aiRunner?: NodeRuntimeContext['aiRunner'];
  toolExecutor?: NodeRuntimeContext['toolExecutor'];
  memoryAccessor?: NodeRuntimeContext['memoryAccessor'];
  isCancelled?: () => Promise<boolean>;
}

function isResourceOnlyNode(
  node: GraphNode,
  connections: GraphConnection[],
): boolean {
  const incoming = connections.filter((c) => c.targetId === node.id && !isResourceConnection(c));
  const outgoing = connections.filter((c) => c.sourceId === node.id);
  if (incoming.length > 0) return false;
  if (outgoing.length === 0) return false;
  return outgoing.every((c) => isResourceConnection(c));
}

function resolveAgentBindings(
  agentNode: GraphNode,
  nodeMap: Map<string, GraphNode>,
  connections: GraphConnection[],
  registry: NodeRegistry,
): {
  models: AgentConnectedModelBinding[];
  tools: AgentConnectedToolBinding[];
  memories: AgentConnectedMemoryBinding[];
} {
  const incoming = connections
    .filter((c) => c.targetId === agentNode.id && isResourceConnection(c))
    .sort((a, b) => (a.displayOrder ?? 0) - (b.displayOrder ?? 0));

  const models: AgentConnectedModelBinding[] = [];
  const tools: AgentConnectedToolBinding[] = [];
  const memories: AgentConnectedMemoryBinding[] = [];

  for (const conn of incoming) {
    const src = nodeMap.get(conn.sourceId);
    if (!src) continue;
    const enabled = (conn.enabled ?? true) && src.enabled;
    const settings = (conn.settings ?? {}) as Record<string, unknown>;
    const portType = normalizePortAlias(conn.targetInputPort);

    if (conn.connectionType === 'ai_model' || portType === 'ai_model' || src.type === 'ai_model') {
      const providerKey = String(src.config.providerKey ?? 'gemini') as AiProviderKey;
      const modelKey = String(src.config.modelKey ?? 'gemini-2.5-flash');
      const baseParams = {
        temperature: src.config.temperature,
        maxTokens: src.config.maxTokens,
        topP: src.config.topP,
        topK: src.config.topK,
        frequencyPenalty: src.config.frequencyPenalty,
        presencePenalty: src.config.presencePenalty,
        stopSequences: src.config.stopSequences,
        seed: src.config.seed,
        streaming: src.config.streaming,
        jsonMode: src.config.jsonMode,
      };
      const overrides = (settings.parameterOverrides as Record<string, unknown> | undefined) ?? {};
      const mergedParams: Record<string, unknown> = { ...baseParams };
      for (const [k, v] of Object.entries(overrides)) {
        if (v !== undefined) mergedParams[k] = v;
      }

      models.push({
        nodeId: src.id,
        connectionId: conn.id,
        label: src.label,
        displayOrder: conn.displayOrder ?? models.length,
        enabled,
        providerKey,
        modelKey,
        role: String(settings.role ?? src.config.role ?? (models.length === 0 ? 'primary' : 'fallback')),
        baseUrl: typeof src.config.baseUrl === 'string' ? src.config.baseUrl : undefined,
        credentialId: src.credentialId,
        timeoutMs: typeof settings.timeoutMs === 'number' ? settings.timeoutMs : src.executionSettings?.timeoutMs,
        parameters: mergedParams,
        capabilities: getModelCapabilities(providerKey, modelKey),
      });
    } else if (
      conn.connectionType === 'ai_memory' ||
      conn.connectionType === 'memory' ||
      conn.connectionType === 'ai_knowledge' ||
      portType === 'ai_memory' ||
      src.type === 'ai_memory'
    ) {
      memories.push({
        nodeId: src.id,
        connectionId: conn.id,
        label: src.label,
        backend: String(src.config.backend ?? 'conversation'),
        namespace: String(settings.memoryNamespace ?? src.config.namespace ?? src.id),
        mode: settings.memoryMode === 'read_write' || src.config.memoryMode === 'read_write' || src.config.mode === 'read_write' ? 'read_write' : 'read_only',
        retrievalLimit: Number(settings.retrievalLimit ?? src.config.retrievalLimit ?? 10),
        retentionDays: typeof settings.retentionDays === 'number' ? settings.retentionDays : undefined,
        enabled,
      });
    } else {
      const desc = registry.get(src.type);
      tools.push({
        nodeId: src.id,
        connectionId: conn.id,
        nodeType: src.type,
        toolName: String(src.config.toolName ?? src.label),
        description: desc?.description ?? src.label,
        enabled,
        requiresApproval: Boolean(settings.requiresApproval ?? src.config.requiresApproval ?? false),
        permissionScope: typeof settings.permissionScope === 'string' ? settings.permissionScope : undefined,
        timeoutMs: typeof settings.timeoutMs === 'number' ? settings.timeoutMs : src.executionSettings?.timeoutMs,
        inputSchema: (src.config.inputSchema as Record<string, unknown> | undefined) ?? undefined,
        config: { ...(src.config ?? {}) },
        mcpServerId: typeof src.config.mcpServerId === 'string' ? src.config.mcpServerId : undefined,
      });
    }
  }

  return { models, tools, memories };
}

export async function executeWorkflowGraph(options: GraphRunOptions): Promise<GraphRunResult> {
  const startedAt = Date.now();
  const migrated = migrateLegacyWorkflowGraph({
    nodes: options.nodes,
    connections: options.connections,
  });
  const nodes = migrated.nodes;
  const connections = migrated.connections;
  const nodeMap = new Map(nodes.map((n) => [n.id, n]));
  const ordered = topologicalSort(nodes, connections);
  const incomingByTarget = new Map<string, GraphConnection[]>();

  for (const conn of connections) {
    const arr = incomingByTarget.get(conn.targetId) ?? [];
    arr.push(conn);
    incomingByTarget.set(conn.targetId, arr);
  }

  const activeEdges = new Set<string>();
  const nodeOutputs = new Map<string, Record<string, unknown>>(
    Object.entries(options.priorStepOutputs ?? {}),
  );
  const steps: StepExecutionRecord[] = [];
  const logs: ExecutionLogRecord[] = [];
  const allSecretsUsed: string[] = [];

  if (options.resumeFromNodeKey) {
    for (const conn of connections) {
      if (conn.sourceId in (options.priorStepOutputs ?? {})) {
        activeEdges.add(conn.id);
      }
    }
  }

  let skippingUntilResume = Boolean(options.resumeFromNodeKey);
  let lastOutput: Record<string, unknown> = { ...options.initialPayload };

  for (const node of ordered) {
    if (options.isCancelled && (await options.isCancelled())) {
      return {
        status: 'CANCELLED',
        steps,
        logs: [...logs, { level: 'WARN', message: 'Execution cancelled by operator.', timestamp: new Date().toISOString() }],
        finalOutput: lastOutput,
        totalDurationMs: Math.max(1, Date.now() - startedAt),
      };
    }

    // Resource provider nodes attached directly to AI Agent ports do not run standalone
    if (isResourceOnlyNode(node, connections)) {
      continue;
    }

    if (skippingUntilResume) {
      if (node.id !== options.resumeFromNodeKey) {
        continue;
      }
      skippingUntilResume = false;
      if (node.type === 'human_approval' && options.resumeApproved !== undefined) {
        if (!options.resumeApproved) {
          return {
            status: 'FAILED',
            steps: [
              ...steps,
              {
                nodeKey: node.id,
                nodeType: node.type,
                nodeLabel: node.label,
                attempt: 1,
                status: 'failed',
                input: lastOutput,
                output: {},
                activeOutputPort: 'rejected',
                errorCategory: 'permission',
                errorMessage: 'Approval request was rejected.',
                durationMs: 1,
              },
            ],
            logs: [...logs, { level: 'WARN', nodeKey: node.id, message: 'Approval rejected; workflow halted.', timestamp: new Date().toISOString() }],
            finalOutput: lastOutput,
            errorCategory: 'permission',
            errorSummary: 'Approval request rejected by reviewer.',
            totalDurationMs: Math.max(1, Date.now() - startedAt),
          };
        }
        const out = { ...lastOutput, approved: true, resumedAt: new Date().toISOString() };
        nodeOutputs.set(node.id, out);
        lastOutput = out;
        steps.push({
          nodeKey: node.id,
          nodeType: node.type,
          nodeLabel: node.label,
          attempt: 1,
          status: 'succeeded',
          input: lastOutput,
          output: out,
          activeOutputPort: 'main',
          durationMs: 1,
        });
        for (const conn of connections) {
          if (conn.sourceId === node.id && conn.sourceOutputPort === 'main') {
            activeEdges.add(conn.id);
          }
        }
        logs.push({ level: 'INFO', nodeKey: node.id, message: `Resumed after approval on "${node.label}".`, timestamp: new Date().toISOString() });
        continue;
      }
    }

    if (!node.enabled) {
      steps.push({
        nodeKey: node.id,
        nodeType: node.type,
        nodeLabel: node.label,
        attempt: 1,
        status: 'skipped',
        input: {},
        output: {},
        activeOutputPort: 'main',
        durationMs: 0,
      });
      continue;
    }

    const incomingControlEdges = (incomingByTarget.get(node.id) ?? []).filter((e) => !isResourceConnection(e));
    if (node.id !== options.resumeFromNodeKey && !node.type.startsWith('trigger_') && incomingControlEdges.length > 0 && !incomingControlEdges.some((e) => activeEdges.has(e.id))) {
      steps.push({
        nodeKey: node.id,
        nodeType: node.type,
        nodeLabel: node.label,
        attempt: 1,
        status: 'skipped',
        input: {},
        output: {},
        activeOutputPort: 'main',
        durationMs: 0,
      });
      continue;
    }

    let nodeInput: Record<string, unknown> = { ...options.initialPayload };
    for (const edge of incomingControlEdges) {
      if (activeEdges.has(edge.id)) {
        const upstream = nodeOutputs.get(edge.sourceId);
        if (upstream) {
          nodeInput = { ...nodeInput, ...upstream };
        }
      }
    }

    let resolvedSecrets: Record<string, string> = {};
    if (node.credentialId && options.secretResolver) {
      resolvedSecrets = await options.secretResolver(node.credentialId);
      allSecretsUsed.push(...Object.values(resolvedSecrets));
    }

    if (node.type === 'human_approval' && options.approvalHook) {
      const decision = await options.approvalHook({ executionId: options.executionId, node, input: nodeInput });
      if (decision.pauseRequired) {
        steps.push({
          nodeKey: node.id,
          nodeType: node.type,
          nodeLabel: node.label,
          attempt: 1,
          status: 'waiting_approval',
          input: nodeInput,
          output: { pendingApproval: true },
          activeOutputPort: 'main',
          durationMs: 1,
        });
        logs.push({ level: 'INFO', nodeKey: node.id, message: `Execution paused awaiting approval at "${node.label}".`, timestamp: new Date().toISOString() });
        return {
          status: 'WAITING_APPROVAL',
          pausedAtNodeKey: node.id,
          steps,
          logs,
          finalOutput: nodeInput,
          totalDurationMs: Math.max(1, Date.now() - startedAt),
        };
      }
      if (!decision.approved) {
        return {
          status: 'FAILED',
          steps,
          logs,
          finalOutput: nodeInput,
          errorCategory: 'permission',
          errorSummary: decision.reason || 'Denied by approval policy.',
          totalDurationMs: Math.max(1, Date.now() - startedAt),
        };
      }
      const approvedOut = { ...nodeInput, ...(decision.editedPayload ?? {}), approved: true, autoApproved: true };
      nodeOutputs.set(node.id, approvedOut);
      lastOutput = approvedOut;
      steps.push({
        nodeKey: node.id,
        nodeType: node.type,
        nodeLabel: node.label,
        attempt: 1,
        status: 'succeeded',
        input: nodeInput,
        output: approvedOut,
        activeOutputPort: 'main',
        durationMs: 1,
      });
      for (const conn of connections) {
        if (conn.sourceId === node.id && conn.sourceOutputPort === 'main') activeEdges.add(conn.id);
      }
      continue;
    }

    const descriptor = options.registry.get(node.type);
    if (!descriptor || !descriptor.handler) {
      const msg = `Node type "${node.type}" has no verified executable handler registered.`;
      steps.push({
        nodeKey: node.id,
        nodeType: node.type,
        nodeLabel: node.label,
        attempt: 1,
        status: 'failed',
        input: nodeInput,
        output: {},
        activeOutputPort: 'error',
        errorCategory: 'logic',
        errorMessage: msg,
        durationMs: 1,
      });
      return {
        status: 'FAILED',
        steps,
        logs: [...logs, { level: 'ERROR', nodeKey: node.id, message: msg, timestamp: new Date().toISOString() }],
        finalOutput: nodeInput,
        errorCategory: 'logic',
        errorSummary: msg,
        totalDurationMs: Math.max(1, Date.now() - startedAt),
      };
    }

    const agentBindings =
      node.type === 'ai_agent'
        ? resolveAgentBindings(node, nodeMap, connections, options.registry)
        : undefined;

    if (agentBindings) {
      for (const m of agentBindings.models) {
        if (m.credentialId && options.secretResolver) {
          const s = await options.secretResolver(m.credentialId);
          allSecretsUsed.push(...Object.values(s));
        }
      }
    }

    const maxAttempts = Math.min(3, (node.executionSettings?.maxRetries ?? descriptor.defaultMaxRetries) + 1);
    let attempt = 0;
    let finalStep: StepExecutionRecord | null = null;
    const stepStartedAtIso = new Date().toISOString();

    while (attempt < maxAttempts) {
      attempt += 1;
      const outcome = await descriptor.handler({
        workspaceId: options.workspaceId,
        actorUserId: options.actorUserId,
        executionId: options.executionId,
        nodeId: node.id,
        config: node.config,
        input: nodeInput,
        resolvedSecrets,
        connectedModels: agentBindings?.models,
        connectedTools: agentBindings?.tools,
        connectedMemories: agentBindings?.memories,
        approvalGranted: options.resumeFromNodeKey === node.id ? options.resumeApproved : undefined,
        aiRunner: options.aiRunner,
        toolExecutor: options.toolExecutor,
        memoryAccessor: options.memoryAccessor,
      });

      finalStep = {
        nodeKey: node.id,
        nodeType: node.type,
        nodeLabel: node.label,
        attempt,
        status: outcome.status,
        input: nodeInput,
        output: outcome.output,
        activeOutputPort: outcome.activeOutputPort,
        errorCategory: outcome.errorCategory,
        errorMessage: outcome.errorMessage ? redactSecrets(outcome.errorMessage, allSecretsUsed) : undefined,
        durationMs: outcome.durationMs,
        startedAt: stepStartedAtIso,
        finishedAt: new Date().toISOString(),
      };

      if (outcome.status !== 'failed') break;
      if (outcome.errorCategory === 'permission' || outcome.errorCategory === 'invalid_data' || outcome.errorCategory === 'logic' || outcome.errorCategory === 'authentication') {
        break;
      }
    }

    const stepRecord = finalStep!;
    steps.push(stepRecord);

    if (stepRecord.status === 'waiting_approval') {
      if (options.approvalHook) {
        await options.approvalHook({ executionId: options.executionId, node, input: nodeInput });
      }
      logs.push({
        level: 'INFO',
        nodeKey: node.id,
        message: `Execution paused awaiting human approval at AI Agent "${node.label}".`,
        timestamp: new Date().toISOString(),
      });
      return {
        status: 'WAITING_APPROVAL',
        pausedAtNodeKey: node.id,
        steps,
        logs,
        finalOutput: nodeInput,
        totalDurationMs: Math.max(1, Date.now() - startedAt),
      };
    }

    if (stepRecord.status === 'failed') {
      logs.push({
        level: 'ERROR',
        nodeKey: node.id,
        message: redactSecrets(`Step "${node.label}" failed: ${stepRecord.errorMessage ?? 'Unknown error'}`, allSecretsUsed),
        timestamp: new Date().toISOString(),
      });
      const errorEdges = connections.filter(
        (c) => c.sourceId === node.id && (c.connectionType === 'error' || c.sourceOutputPort === 'error'),
      );
      if (errorEdges.length > 0) {
        errorEdges.forEach((e) => activeEdges.add(e.id));
        nodeOutputs.set(node.id, { ...nodeInput, error: stepRecord.errorMessage, errorCategory: stepRecord.errorCategory });
        continue;
      }
      if (!node.executionSettings?.continueOnFail) {
        return {
          status: 'FAILED',
          steps,
          logs,
          finalOutput: lastOutput,
          errorCategory: stepRecord.errorCategory ?? 'server_failure',
          errorSummary: stepRecord.errorMessage ?? `Node "${node.label}" failed.`,
          totalDurationMs: Math.max(1, Date.now() - startedAt),
        };
      }
    } else {
      nodeOutputs.set(node.id, stepRecord.output);
      lastOutput = stepRecord.output;
      logs.push({
        level: 'INFO',
        nodeKey: node.id,
        message: redactSecrets(`Step "${node.label}" succeeded via port "${stepRecord.activeOutputPort}".`, allSecretsUsed),
        timestamp: new Date().toISOString(),
      });
      for (const conn of connections) {
        if (
          conn.sourceId === node.id &&
          conn.connectionType !== 'error' &&
          !isResourceConnection(conn) &&
          (conn.sourceOutputPort === stepRecord.activeOutputPort || (conn.sourceOutputPort === 'main' && stepRecord.activeOutputPort === 'main'))
        ) {
          activeEdges.add(conn.id);
        }
      }
    }
  }

  return {
    status: 'SUCCEEDED',
    steps,
    logs,
    finalOutput: lastOutput,
    totalDurationMs: Math.max(1, Date.now() - startedAt),
  };
}
