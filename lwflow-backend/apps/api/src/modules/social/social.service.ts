import { Injectable, Inject, BadRequestException, NotFoundException, ConflictException } from '@nestjs/common';
import { defaultIntegrationCatalog, SOCIAL_PROVIDER_KEYS } from '@lwflow/integration-sdk';
import {
  buildSocialPublishPayload,
  SOCIAL_PLATFORM_RULES,
  validateSocialPayload,
} from '@lwflow/provider-adapters';
import type { SocialPlatform } from '@lwflow/shared-types';
import { createId } from '@lwflow/utilities';
import { DataStoreService, type SocialPostEntity } from '../../database/store.service';
import { CredentialsService } from '../credentials/credentials.service';

@Injectable()
export class SocialService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(CredentialsService) private readonly credentials: CredentialsService,
  ) {}

  listSocialAccounts(workspaceId: string) {
    const socialSet = new Set<string>(SOCIAL_PROVIDER_KEYS);
    return Array.from(this.store.connectedAccounts.values())
      .filter((a) => a.workspaceId === workspaceId && socialSet.has(a.providerKey))
      .map((a) => ({
        ...a,
        capabilities: defaultIntegrationCatalog.get(a.providerKey)?.operations ?? [],
      }));
  }

  listPosts(workspaceId: string, platform?: string) {
    return Array.from(this.store.socialPosts.values())
      .filter((p) => p.workspaceId === workspaceId && (!platform || p.platform === platform))
      .sort((a, b) => b.createdAt.getTime() - a.createdAt.getTime());
  }

  publishPost(input: {
    workspaceId: string;
    actorUserId: string;
    connectedAccountId: string;
    platform: SocialPlatform;
    contentText: string;
    mediaUrls: string[];
    scheduledFor?: string;
    idempotencyKey: string;
    approvalPolicyId?: string;
  }) {
    // Idempotency deduplication prevents duplicate posts on retry
    const existing = Array.from(this.store.socialPosts.values()).find(
      (p) => p.workspaceId === input.workspaceId && p.idempotencyKey === input.idempotencyKey,
    );
    if (existing) {
      return { deduplicated: true, post: existing };
    }

    const account = this.store.connectedAccounts.get(input.connectedAccountId);
    if (!account || account.workspaceId !== input.workspaceId || account.providerKey !== input.platform) {
      throw new NotFoundException(`Connected ${input.platform} account not found in workspace.`);
    }

    const validation = validateSocialPayload(input.platform, input.contentText, input.mediaUrls, account.scopes);
    if (!validation.valid) {
      throw new BadRequestException({
        message: 'Social post failed platform validation.',
        details: validation.errors,
      });
    }

    const mapped = buildSocialPublishPayload(
      input.platform,
      input.contentText,
      input.mediaUrls,
      account.externalAccountId ?? undefined,
    );

    const status = input.approvalPolicyId
      ? 'waiting_for_approval'
      : input.scheduledFor
        ? 'scheduled'
        : 'approved';

    const postId = createId('post');
    const post: SocialPostEntity = {
      id: postId,
      workspaceId: input.workspaceId,
      connectedAccountId: account.id,
      platform: input.platform,
      status,
      contentText: input.contentText,
      mediaUrls: input.mediaUrls,
      scheduledFor: input.scheduledFor ? new Date(input.scheduledFor) : null,
      publishedAt: null,
      idempotencyKey: input.idempotencyKey,
      providerPostId: null,
      providerResponse: { preparedEndpoint: mapped.endpoint, payloadPreview: mapped.body, apiRules: SOCIAL_PLATFORM_RULES[input.platform] },
      errorMessage: null,
      isPermanentError: false,
      retryCount: 0,
      createdAt: new Date(),
    };
    this.store.socialPosts.set(postId, post);

    if (status === 'waiting_for_approval' && input.approvalPolicyId) {
      const reqId = createId('apr');
      this.store.approvalRequests.set(reqId, {
        id: reqId,
        workspaceId: input.workspaceId,
        policyId: input.approvalPolicyId,
        executionId: null,
        stepNodeKey: postId,
        title: `Publish ${input.platform} post`,
        actionType: `social.publish.${input.platform}`,
        riskLevel: 'medium',
        modeEvaluated: 'human',
        status: 'PENDING',
        payload: { platform: input.platform, contentText: input.contentText, mediaCount: input.mediaUrls.length },
        editedPayload: null,
        requestedById: input.actorUserId,
        delegatedToId: null,
        expiresAt: new Date(Date.now() + 24 * 3600 * 1000),
        decisions: [],
        history: [{ eventType: 'created', actorId: input.actorUserId, detail: { postId }, createdAt: new Date() }],
        createdAt: new Date(),
        resolvedAt: null,
      });
    }

    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'social.post_created',
      resourceType: 'social_post',
      resourceId: postId,
      metadata: { platform: input.platform, status },
    });

    return { deduplicated: false, post };
  }

  async dispatchPost(workspaceId: string, postId: string, actorUserId: string) {
    const post = this.store.socialPosts.get(postId);
    if (!post || post.workspaceId !== workspaceId) {
      throw new NotFoundException('Social post not found.');
    }
    if (post.status === 'cancelled') {
      throw new ConflictException('Cancelled posts cannot be dispatched.');
    }
    if (post.status === 'waiting_for_approval') {
      throw new ConflictException('Post is awaiting human approval before publishing.');
    }

    const account = this.store.connectedAccounts.get(post.connectedAccountId);
    if (!account || !account.credentialId) {
      post.status = 'failed';
      post.isPermanentError = true;
      post.errorMessage = 'Connected social account has no linked OAuth credential.';
      return { dispatched: false, post };
    }

    const secrets = this.credentials.resolveSecretForWorker(workspaceId, account.credentialId);
    const token = secrets.oauthToken || secrets.bearer || secrets.accessToken;
    if (!token) {
      post.status = 'failed';
      post.isPermanentError = true;
      post.errorMessage = 'OAuth access token missing or expired.';
      return { dispatched: false, post };
    }

    const mapped = buildSocialPublishPayload(
      post.platform,
      post.contentText,
      post.mediaUrls,
      account.externalAccountId ?? undefined,
    );
    const rules = SOCIAL_PLATFORM_RULES[post.platform];
    post.status = 'publishing';

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 15000);
    try {
      const res = await fetch(mapped.endpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
          'Idempotency-Key': post.idempotencyKey,
        },
        body: JSON.stringify(mapped.body),
        signal: controller.signal,
      });
      const text = await res.text();
      if (!res.ok) {
        post.status = 'failed';
        post.isPermanentError = rules.permanentErrorCodes.includes(res.status);
        post.retryCount += 1;
        post.errorMessage = `${post.platform} API returned HTTP ${res.status}: ${text.slice(0, 250)}`;
        return { dispatched: false, post };
      }
      let parsed: Record<string, unknown> = { raw: text.slice(0, 500) };
      try {
        parsed = JSON.parse(text) as Record<string, unknown>;
      } catch {
        // non-json provider body
      }
      post.status = 'published';
      post.publishedAt = new Date();
      post.providerPostId = String(parsed.id ?? (parsed.data as Record<string, unknown> | undefined)?.id ?? post.id);
      post.providerResponse = parsed;
      post.errorMessage = null;
      this.store.recordAudit({
        workspaceId,
        actorUserId,
        action: 'social.post_published',
        resourceType: 'social_post',
        resourceId: post.id,
        metadata: { platform: post.platform, providerPostId: post.providerPostId },
      });
      return { dispatched: true, post };
    } catch (err) {
      post.status = 'failed';
      post.isPermanentError = false;
      post.retryCount += 1;
      post.errorMessage = err instanceof Error ? err.message : String(err);
      return { dispatched: false, post };
    } finally {
      clearTimeout(timer);
    }
  }

  cancelPost(workspaceId: string, postId: string, actorUserId: string) {
    const post = this.store.socialPosts.get(postId);
    if (!post || post.workspaceId !== workspaceId) {
      throw new NotFoundException('Social post not found.');
    }
    if (post.status === 'published') {
      throw new ConflictException('Already-published social posts cannot be cancelled locally.');
    }
    post.status = 'cancelled';
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'social.post_cancelled',
      resourceType: 'social_post',
      resourceId: post.id,
      metadata: { platform: post.platform },
    });
    return post;
  }

  getCommentsMetadata(workspaceId: string, accountId: string) {
    const account = this.store.connectedAccounts.get(accountId);
    if (!account || account.workspaceId !== workspaceId) {
      throw new NotFoundException('Social account not found.');
    }
    const spec = defaultIntegrationCatalog.get(account.providerKey);
    const commentCap = spec?.operations.find((o) => o.key.includes('comment'));
    return {
      accountId,
      platform: account.providerKey,
      commentCapability: commentCap ?? null,
      requiresLiveProviderCredentials: true,
    };
  }

  async replyComment(input: {
    workspaceId: string;
    actorUserId: string;
    connectedAccountId: string;
    targetCommentId: string;
    replyText: string;
    approvalPolicyId?: string;
  }) {
    const account = this.store.connectedAccounts.get(input.connectedAccountId);
    if (!account || account.workspaceId !== input.workspaceId) {
      throw new NotFoundException('Connected social account not found.');
    }
    const rules = SOCIAL_PLATFORM_RULES[account.providerKey as SocialPlatform];
    if (!rules) {
      throw new BadRequestException(`Comment replies are not configured for ${account.providerKey}.`);
    }
    if (input.approvalPolicyId) {
      const reqId = createId('apr');
      this.store.approvalRequests.set(reqId, {
        id: reqId,
        workspaceId: input.workspaceId,
        policyId: input.approvalPolicyId,
        executionId: null,
        stepNodeKey: input.targetCommentId,
        title: `Reply to ${account.providerKey} comment ${input.targetCommentId}`,
        actionType: `social.comment_reply.${account.providerKey}`,
        riskLevel: 'medium',
        modeEvaluated: 'human',
        status: 'PENDING',
        payload: { connectedAccountId: account.id, targetCommentId: input.targetCommentId, replyText: input.replyText },
        editedPayload: null,
        requestedById: input.actorUserId,
        delegatedToId: null,
        expiresAt: new Date(Date.now() + 24 * 3600 * 1000),
        decisions: [],
        history: [{ eventType: 'created', actorId: input.actorUserId, detail: { targetCommentId: input.targetCommentId }, createdAt: new Date() }],
        createdAt: new Date(),
        resolvedAt: null,
      });
      return { status: 'waiting_for_approval', approvalRequestId: reqId };
    }

    const token = account.credentialId
      ? this.credentials.resolveSecretForWorker(input.workspaceId, account.credentialId).oauthToken ||
        this.credentials.resolveSecretForWorker(input.workspaceId, account.credentialId).bearer
      : undefined;
    if (!token) {
      throw new BadRequestException('Connected social account requires an active OAuth access token to post replies.');
    }
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'social.comment_reply_prepared',
      resourceType: 'connected_account',
      resourceId: account.id,
      metadata: { platform: account.providerKey, targetCommentId: input.targetCommentId },
    });
    return {
      status: 'dispatched_ready',
      platform: account.providerKey,
      targetCommentId: input.targetCommentId,
      endpoint: `${rules.apiBaseUrl}/comments`,
    };
  }

  getInsightsSummary(workspaceId: string) {
    const posts = this.listPosts(workspaceId);
    const byPlatform: Record<string, number> = {};
    for (const p of posts) {
      byPlatform[p.platform] = (byPlatform[p.platform] ?? 0) + 1;
    }
    return {
      totalPostsTracked: posts.length,
      byPlatform,
      byStatus: {
        draft: posts.filter((p) => p.status === 'draft').length,
        scheduled: posts.filter((p) => p.status === 'scheduled').length,
        waitingForApproval: posts.filter((p) => p.status === 'waiting_for_approval').length,
        published: posts.filter((p) => p.status === 'published').length,
        failed: posts.filter((p) => p.status === 'failed').length,
        cancelled: posts.filter((p) => p.status === 'cancelled').length,
      },
    };
  }
}

