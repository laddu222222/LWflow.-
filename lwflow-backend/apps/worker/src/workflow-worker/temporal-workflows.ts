import { defineSignal, condition, proxyActivities, setHandler } from '@temporalio/workflow';
import type { GraphConnection, GraphNode } from '@lwflow/workflow-schema';

export interface ApprovalSignalPayload {
  approved: boolean;
  editedPayload?: Record<string, unknown>;
  reviewerId?: string;
}

export const approvalDecisionSignal = defineSignal<[ApprovalSignalPayload]>('approvalDecision');
export const cancelWorkflowSignal = defineSignal('cancelWorkflow');

export interface WorkflowActivitiesContract {
  executeWorkflowStepActivity(input: {
    executionId: string;
    workspaceId: string;
    node: GraphNode;
    payload: Record<string, unknown>;
  }): Promise<{
    status: 'succeeded' | 'failed' | 'waiting_approval';
    output: Record<string, unknown>;
    activeOutputPort: string;
    errorCategory?: string;
    errorMessage?: string;
  }>;
  createApprovalGateActivity(input: {
    executionId: string;
    workspaceId: string;
    nodeKey: string;
    title: string;
    payload: Record<string, unknown>;
  }): Promise<{ autoApproved: boolean; approvalRequestId: string }>;
}

const activities = proxyActivities<WorkflowActivitiesContract>({
  startToCloseTimeout: '2 minutes',
  retry: {
    initialInterval: '2 seconds',
    backoffCoefficient: 2,
    maximumAttempts: 3,
    nonRetryableErrorTypes: ['ValidationError', 'PermissionError', 'PermanentProviderError'],
  },
});

/**
 * Deterministic Temporal Workflow Orchestration definition.
 * Non-deterministic HTTP/DB/AI I/O is strictly isolated inside retry-safe activities.
 */
export async function lwflowWorkflowExecution(input: {
  executionId: string;
  workspaceId: string;
  orderedNodes: GraphNode[];
  connections: GraphConnection[];
  initialPayload: Record<string, unknown>;
}): Promise<{ status: string; finalOutput: Record<string, unknown> }> {
  let pendingApproval = null as ApprovalSignalPayload | null;
  let cancelled = false;

  setHandler(approvalDecisionSignal, (sig) => {
    pendingApproval = sig;
  });
  setHandler(cancelWorkflowSignal, () => {
    cancelled = true;
  });

  let currentPayload = { ...input.initialPayload };

  for (const node of input.orderedNodes) {
    if (cancelled) {
      return { status: 'CANCELLED', finalOutput: currentPayload };
    }
    if (!node.enabled) continue;

    if (node.type === 'human_approval') {
      pendingApproval = null;
      const gate = await activities.createApprovalGateActivity({
        executionId: input.executionId,
        workspaceId: input.workspaceId,
        nodeKey: node.id,
        title: node.label,
        payload: currentPayload,
      });
      if (!gate.autoApproved) {
        await condition(() => pendingApproval !== null || cancelled, '48 hours');
        if (cancelled) return { status: 'CANCELLED', finalOutput: currentPayload };
        const resolution = pendingApproval as ApprovalSignalPayload | null;
        if (!resolution || !resolution.approved) {
          return { status: 'FAILED', finalOutput: currentPayload };
        }
        currentPayload = { ...currentPayload, ...(resolution.editedPayload ?? {}), approved: true };
      }
      continue;
    }

    const res = await activities.executeWorkflowStepActivity({
      executionId: input.executionId,
      workspaceId: input.workspaceId,
      node,
      payload: currentPayload,
    });
    if (res.status === 'failed') {
      return { status: 'FAILED', finalOutput: currentPayload };
    }
    currentPayload = { ...currentPayload, ...res.output };
  }

  return { status: 'SUCCEEDED', finalOutput: currentPayload };
}
