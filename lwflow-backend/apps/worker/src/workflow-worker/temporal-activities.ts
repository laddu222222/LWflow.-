import { defaultNodeRegistry } from '@lwflow/node-sdk';
import type { WorkflowActivitiesContract } from './temporal-workflows';

export function createWorkflowActivities(
  resolveSecrets: (workspaceId: string, credentialId: string) => Promise<Record<string, string>>,
  evaluateApprovalGate: (input: {
    executionId: string;
    workspaceId: string;
    nodeKey: string;
    title: string;
    payload: Record<string, unknown>;
  }) => Promise<{ autoApproved: boolean; approvalRequestId: string }>,
): WorkflowActivitiesContract {
  return {
    async executeWorkflowStepActivity({ executionId, workspaceId, node, payload }) {
      const descriptor = defaultNodeRegistry.get(node.type);
      if (!descriptor || !descriptor.handler) {
        return {
          status: 'failed',
          output: {},
          activeOutputPort: 'error',
          errorCategory: 'logic',
          errorMessage: `Node type "${node.type}" has no verified handler.`,
        };
      }
      const secrets = node.credentialId ? await resolveSecrets(workspaceId, node.credentialId) : {};
      const res = await descriptor.handler({
        workspaceId,
        executionId,
        nodeId: node.id,
        config: node.config,
        input: payload,
        resolvedSecrets: secrets,
      });
      return {
        status: res.status,
        output: res.output,
        activeOutputPort: res.activeOutputPort,
        errorCategory: res.errorCategory,
        errorMessage: res.errorMessage,
      };
    },
    async createApprovalGateActivity(input) {
      return evaluateApprovalGate(input);
    },
  };
}
