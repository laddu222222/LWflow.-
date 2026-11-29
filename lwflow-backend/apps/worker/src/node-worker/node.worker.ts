import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { redactSecrets } from '@lwflow/security';

export interface NodeJobPayload {
  workspaceId: string;
  executionId: string;
  nodeId: string;
  nodeType: string;
  config: Record<string, unknown>;
  input: Record<string, unknown>;
  resolvedSecrets?: Record<string, string>;
}

export async function processNodeJob(job: NodeJobPayload) {
  const desc = defaultNodeRegistry.get(job.nodeType);
  if (!desc) {
    return {
      status: 'failed' as const,
      errorCategory: 'invalid_data',
      errorMessage: `Unknown node type "${job.nodeType}"`,
    };
  }
  if (!desc.handler) {
    return {
      status: 'failed' as const,
      errorCategory: 'configuration',
      errorMessage: `Node "${job.nodeType}" requires provider handler binding before background execution.`,
    };
  }

  const secretValues = Object.values(job.resolvedSecrets ?? {});
  const outcome = await desc.handler({
    workspaceId: job.workspaceId,
    executionId: job.executionId,
    nodeId: job.nodeId,
    config: job.config,
    input: job.input,
    resolvedSecrets: job.resolvedSecrets ?? {},
  });

  if (outcome.errorMessage) {
    outcome.errorMessage = redactSecrets(outcome.errorMessage, secretValues);
  }
  return outcome;
}
