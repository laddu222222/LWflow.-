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
      },
    };
  }
}
