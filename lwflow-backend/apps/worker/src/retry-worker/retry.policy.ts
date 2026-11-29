import type { ErrorCategory } from '@lwflow/shared-types';

export interface RetryDecision {
  shouldRetry: boolean;
  delayMs: number;
  reason: string;
}

const NON_RETRYABLE_CATEGORIES: ReadonlySet<ErrorCategory> = new Set([
  'authentication',
  'missing_information',
  'invalid_data',
  'permission',
  'logic',
  'mapping',
]);

export function evaluateRetryPolicy(params: {
  attempt: number;
  maxRetries: number;
  baseDelayMs: number;
  maxDelayMs?: number;
  errorCategory: ErrorCategory;
  retryableHint?: boolean;
}): RetryDecision {
  if (params.retryableHint === false || NON_RETRYABLE_CATEGORIES.has(params.errorCategory)) {
    return {
      shouldRetry: false,
      delayMs: 0,
      reason: `Non-transient error category (${params.errorCategory}); stopping retries immediately.`,
    };
  }

  if (params.attempt > params.maxRetries) {
    return {
      shouldRetry: false,
      delayMs: 0,
      reason: `Max retries (${params.maxRetries}) exhausted.`,
    };
  }

  const exponential = params.baseDelayMs * Math.pow(2, Math.max(0, params.attempt - 1));
  const bounded = Math.min(params.maxDelayMs ?? 60_000, exponential);
  const jitter = Math.floor(bounded * 0.1);
  return {
    shouldRetry: true,
    delayMs: bounded + jitter,
    reason: `Scheduling retry attempt ${params.attempt} after ${bounded + jitter}ms.`,
  };
}
