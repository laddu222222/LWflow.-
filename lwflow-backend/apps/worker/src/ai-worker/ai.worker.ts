import { invokeAiProvider } from '@lwflow/provider-adapters';
import type { AiProviderKey } from '@lwflow/shared-types';

export interface AiWorkerJob {
  workspaceId: string;
  feature: string;
  providerKey: AiProviderKey;
  modelKey: string;
  systemPrompt?: string;
  prompt: string;
  temperature?: number;
  apiKey?: string;
  baseUrl?: string;
}

export async function processAiWorkerJob(job: AiWorkerJob) {
  const startedAt = Date.now();
  const result = await invokeAiProvider({
    providerKey: job.providerKey,
    modelKey: job.modelKey,
    systemPrompt: job.systemPrompt,
    prompt: job.prompt,
    temperature: job.temperature,
    apiKey: job.apiKey,
    baseUrl: job.baseUrl,
  });
  return {
    ...result,
    feature: job.feature,
    workspaceId: job.workspaceId,
    latencyMs: Date.now() - startedAt,
  };
}
