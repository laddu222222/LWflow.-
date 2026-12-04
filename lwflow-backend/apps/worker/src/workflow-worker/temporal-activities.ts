import { defaultNodeRegistry, type AgentConnectedMemoryBinding, type AgentConnectedModelBinding, type AgentConnectedToolBinding, type NodeRuntimeContext } from '@lwflow/node-sdk';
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
  aiRunner?: NodeRuntimeContext['aiRunner'],
  resolveAgentGraphBindings?: (input: {
    workspaceId: string;
    nodeId: string;
  }) => Promise<{
    models: AgentConnectedModelBinding[];
    tools: AgentConnectedToolBinding[];
    memories: AgentConnectedMemoryBinding[];
  }>,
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
      const bindings =
        node.type === 'ai_agent' && resolveAgentGraphBindings
          ? await resolveAgentGraphBindings({ workspaceId, nodeId: node.id })
          : undefined;
      const res = await descriptor.handler({
        workspaceId,
        executionId,
        nodeId: node.id,
        config: node.config,
        input: payload,
        resolvedSecrets: secrets,
        connectedModels: bindings?.models,
        connectedTools: bindings?.tools,
        connectedMemories: bindings?.memories,
        aiRunner,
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
