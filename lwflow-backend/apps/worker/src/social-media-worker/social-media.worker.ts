import {
  buildSocialPublishPayload,
  SOCIAL_PLATFORM_RULES,
  validateSocialPayload,
} from '@lwflow/provider-adapters';
import { redactSecrets } from '@lwflow/security';
import type { SocialPlatform } from '@lwflow/shared-types';
import { evaluateRetryPolicy } from '../retry-worker/retry.policy';

export interface SocialPublishJob {
  postId: string;
  workspaceId: string;
  platform: SocialPlatform;
  connectedAccountId: string;
  externalAccountId?: string;
  contentText: string;
  mediaUrls: string[];
  grantedScopes: string[];
  oauthAccessToken?: string;
  idempotencyKey: string;
  attempt: number;
}

export async function processSocialPublishJob(job: SocialPublishJob) {
  const validation = validateSocialPayload(
    job.platform,
    job.contentText,
    job.mediaUrls,
    job.grantedScopes,
  );
  if (!validation.valid) {
    return {
      status: 'failed' as const,
      isPermanentError: true,
      retryDecision: { shouldRetry: false, delayMs: 0, reason: validation.errors.join('; ') },
      errorMessage: validation.errors.join('; '),
    };
  }

  if (!job.oauthAccessToken?.trim()) {
    return {
      status: 'failed' as const,
      isPermanentError: true,
      retryDecision: evaluateRetryPolicy({
        attempt: job.attempt,
        maxRetries: 3,
        baseDelayMs: 2000,
        errorCategory: 'authentication',
      }),
      errorMessage: `Missing OAuth access token for ${job.platform}.`,
    };
  }

  const mapped = buildSocialPublishPayload(
    job.platform,
    job.contentText,
    job.mediaUrls,
    job.externalAccountId,
  );
  const rules = SOCIAL_PLATFORM_RULES[job.platform];
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 15000);

  try {
    const res = await fetch(mapped.endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${job.oauthAccessToken}`,
        'Idempotency-Key': job.idempotencyKey,
      },
      body: JSON.stringify(mapped.body),
      signal: controller.signal,
    });
    const text = redactSecrets((await res.text()).slice(0, 500), [job.oauthAccessToken]);
    if (!res.ok) {
      const permanent = rules.permanentErrorCodes.includes(res.status);
      const retryDecision = evaluateRetryPolicy({
        attempt: job.attempt,
        maxRetries: 3,
        baseDelayMs: 3000,
        errorCategory: res.status === 429 ? 'rate_limit' : permanent ? 'permission' : 'api_failure',
        retryableHint: !permanent,
      });
      return {
        status: 'failed' as const,
        httpStatus: res.status,
        isPermanentError: permanent,
        retryDecision,
        errorMessage: `${job.platform} HTTP ${res.status}: ${text}`,
      };
    }

    return {
      status: 'published' as const,
      httpStatus: res.status,
      endpoint: mapped.endpoint,
      responsePreview: text,
    };
  } catch (err) {
    const retryDecision = evaluateRetryPolicy({
      attempt: job.attempt,
      maxRetries: 3,
      baseDelayMs: 3000,
      errorCategory: 'api_failure',
    });
    return {
      status: 'failed' as const,
      isPermanentError: false,
      retryDecision,
      errorMessage: redactSecrets(err instanceof Error ? err.message : String(err), [job.oauthAccessToken]),
    };
  } finally {
    clearTimeout(timer);
  }
}
