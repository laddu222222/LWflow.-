import { topologicalSort, type GraphConnection, type GraphNode } from '@lwflow/workflow-schema';
import { NodeRegistry, type NodeRuntimeContext } from '@lwflow/node-sdk';
import { redactSecrets } from '@lwflow/security';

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
  isCancelled?: () => Promise<boolean>;
}

export async function executeWorkflowGraph(options: GraphRunOptions): Promise<GraphRunResult> {
  const startedAt = Date.now();
  const ordered = topologicalSort(options.nodes, options.connections);
  const incomingByTarget = new Map<string, GraphConnection[]>();

  for (const conn of options.connections) {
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

  // Re-activate edges for already-completed upstream nodes on resume
  if (options.resumeFromNodeKey) {
    for (const conn of options.connections) {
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
        for (const conn of options.connections) {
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

    const incoming = incomingByTarget.get(node.id) ?? [];
    if (!node.type.startsWith('trigger_') && incoming.length > 0 && !incoming.some((e) => activeEdges.has(e.id))) {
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

    // Merge inputs from activated upstream edges
    let nodeInput: Record<string, unknown> = { ...options.initialPayload };
    for (const edge of incoming) {
      if (activeEdges.has(edge.id)) {
        const upstream = nodeOutputs.get(edge.sourceId);
        if (upstream) {
          nodeInput = { ...nodeInput, ...upstream };
        }
      }
    }

    // Resolve credentials securely on worker
    let resolvedSecrets: Record<string, string> = {};
    if (node.credentialId && options.secretResolver) {
      resolvedSecrets = await options.secretResolver(node.credentialId);
      allSecretsUsed.push(...Object.values(resolvedSecrets));
    }

    // Approval check for approval nodes or high-risk nodes when hook provided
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
      for (const conn of options.connections) {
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

    const maxAttempts = Math.min(3, (node.executionSettings?.maxRetries ?? descriptor.defaultMaxRetries) + 1);
    let attempt = 0;
    let finalStep: StepExecutionRecord | null = null;

    while (attempt < maxAttempts) {
      attempt += 1;
      const outcome = await descriptor.handler({
        workspaceId: options.workspaceId,
        executionId: options.executionId,
        nodeId: node.id,
        config: node.config,
        input: nodeInput,
        resolvedSecrets,
        aiRunner: options.aiRunner,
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
      };

      if (outcome.status !== 'failed') break;
      // Do not retry non-transient validation/permission errors
      if (outcome.errorCategory === 'permission' || outcome.errorCategory === 'invalid_data' || outcome.errorCategory === 'logic') {
        break;
      }
    }

    const stepRecord = finalStep!;
    steps.push(stepRecord);

    if (stepRecord.status === 'failed') {
      logs.push({
        level: 'ERROR',
        nodeKey: node.id,
        message: redactSecrets(`Step "${node.label}" failed: ${stepRecord.errorMessage ?? 'Unknown error'}`, allSecretsUsed),
        timestamp: new Date().toISOString(),
      });
      const errorEdges = options.connections.filter(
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
      for (const conn of options.connections) {
        if (
          conn.sourceId === node.id &&
          conn.connectionType !== 'error' &&
          (conn.sourceOutputPort === stepRecord.activeOutputPort || conn.sourceOutputPort === 'main' && stepRecord.activeOutputPort === 'main')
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
