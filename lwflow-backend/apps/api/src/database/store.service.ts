import { Injectable, OnModuleDestroy } from '@nestjs/common';
import type {
  AiProviderKey,
  PermissionKey,
  SocialPlatform,
  SystemRole,
  WorkflowLifecycleStatus,
} from '@lwflow/shared-types';
import { ROLE_PERMISSION_MATRIX } from '@lwflow/shared-types';
import type { EncryptedEnvelope } from '@lwflow/security';
import type { GraphConnection, GraphNode } from '@lwflow/workflow-schema';
import { createId, slugify } from '@lwflow/utilities';

// Normalized entities matching prisma/schema.prisma 1:1

export interface UserEntity {
  id: string;
  email: string;
  displayName: string;
  passwordHash: string;
  status: 'ACTIVE' | 'PENDING_VERIFICATION' | 'DEACTIVATED';
  emailVerifiedAt: Date | null;
  mfaEnabled: boolean;
  mfaSecretEncrypted: EncryptedEnvelope | null;
  activeWorkspaceId: string | null;
  failedLoginAttempts: number;
  lockedUntil: Date | null;
  createdAt: Date;
  updatedAt: Date;
  deactivatedAt: Date | null;
}

export interface SessionEntity {
  id: string;
  userId: string;
  refreshTokenHash: string;
  familyId: string;
  deviceName: string | null;
  deviceType: string | null;
  ipAddress: string | null;
  expiresAt: Date;
  revokedAt: Date | null;
  replacedById: string | null;
  lastActiveAt: Date;
  createdAt: Date;
}

export interface VerificationTokenEntity {
  id: string;
  userId: string;
  tokenHash: string;
  type: 'EMAIL_VERIFICATION' | 'PASSWORD_RESET' | 'ACCOUNT_RECOVERY';
  expiresAt: Date;
  consumedAt: Date | null;
  createdAt: Date;
}

export interface WorkspaceEntity {
  id: string;
  name: string;
  slug: string;
  ownerId: string;
  environment: 'production' | 'staging' | 'sandbox';
  settings: Record<string, unknown>;
  createdAt: Date;
  updatedAt: Date;
}

export interface RoleEntity {
  id: string;
  workspaceId: string;
  name: string;
  systemKey: SystemRole;
  permissions: PermissionKey[];
  isSystem: boolean;
}

export interface WorkspaceMemberEntity {
  id: string;
  workspaceId: string;
  userId: string;
  roleId: string;
  joinedAt: Date;
}

export interface WorkspaceInvitationEntity {
  id: string;
  workspaceId: string;
  email: string;
  roleId: string;
  tokenHash: string;
  invitedById: string;
  expiresAt: Date;
  acceptedAt: Date | null;
  createdAt: Date;
}

export interface WorkflowFolderEntity {
  id: string;
  workspaceId: string;
  name: string;
  createdAt: Date;
}

export interface WorkflowEntity {
  id: string;
  workspaceId: string;
  folderId: string | null;
  creatorId: string;
  name: string;
  description: string;
  status: WorkflowLifecycleStatus;
  currentVersionNo: number;
  activeVersionId: string | null;
  isFavorite: boolean;
  tags: string[];
  createdAt: Date;
  updatedAt: Date;
  archivedAt: Date | null;
}

export interface WorkflowVersionEntity {
  id: string;
  workflowId: string;
  versionNumber: number;
  changelog: string;
  nodes: GraphNode[];
  connections: GraphConnection[];
  checksum: string;
  isPublished: boolean;
  createdById: string;
  createdAt: Date;
}

export interface ExecutionEntity {
  id: string;
  workspaceId: string;
  workflowId: string;
  workflowVersionId: string;
  temporalWorkflowId: string;
  idempotencyKey: string | null;
  triggerType: string;
  mode: string;
  status: 'PENDING' | 'RUNNING' | 'WAITING_APPROVAL' | 'PAUSED' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED' | 'TIMED_OUT';
  triggerPayload: Record<string, unknown>;
  outputPayload: Record<string, unknown> | null;
  steps: Array<Record<string, unknown>>;
  logs: Array<{ level: string; nodeKey?: string; message: string; timestamp: string }>;
  errorCategory: string | null;
  errorSummary: string | null;
  durationMs: number | null;
  pausedAtNodeKey: string | null;
  startedAt: Date;
  finishedAt: Date | null;
}

export interface CredentialEntity {
  id: string;
  workspaceId: string;
  providerKey: string;
  name: string;
  authType: string;
  envelope: EncryptedEnvelope;
  maskedHint: string;
  scopes: string[];
  expiresAt: Date | null;
  lastRotatedAt: Date | null;
  createdById: string;
  createdAt: Date;
  updatedAt: Date;
}

export interface ConnectedAccountEntity {
  id: string;
  workspaceId: string;
  providerKey: string;
  credentialId: string | null;
  externalAccountId: string | null;
  accountLabel: string;
  accountType: string;
  status: 'connected' | 'expiring' | 'expired' | 'revoked' | 'error';
  scopes: string[];
  metadata: Record<string, unknown>;
  lastCheckedAt: Date;
  createdAt: Date;
}

export interface OAuthStateEntity {
  id: string;
  workspaceId: string;
  userId: string;
  providerKey: string;
  stateToken: string;
  codeVerifier: string;
  redirectUri: string;
  scopes: string[];
  expiresAt: Date;
  consumedAt: Date | null;
}

export interface ApprovalPolicyRuleEntity {
  id: string;
  name: string;
  priority: number;
  condition: {
    actionTypes?: string[];
    appKeys?: string[];
    accountIds?: string[];
    maxRiskLevel?: 'low' | 'medium' | 'high' | 'critical';
    allowedHoursUtc?: [number, number];
    contentMustNotMatch?: string[];
  };
  outcome: 'human' | 'auto';
  requireCriticalExplicit: boolean;
}

export interface ApprovalPolicyEntity {
  id: string;
  workspaceId: string;
  name: string;
  description: string;
  mode: 'human' | 'auto' | 'conditional';
  version: number;
  isActive: boolean;
  rules: ApprovalPolicyRuleEntity[];
  createdAt: Date;
}

export interface ApprovalRequestEntity {
  id: string;
  workspaceId: string;
  policyId: string | null;
  executionId: string | null;
  stepNodeKey: string | null;
  title: string;
  actionType: string;
  riskLevel: 'low' | 'medium' | 'high' | 'critical';
  modeEvaluated: 'human' | 'auto' | 'conditional';
  status: 'PENDING' | 'APPROVED' | 'EDITED_AND_APPROVED' | 'REJECTED' | 'CHANGES_REQUESTED' | 'EXPIRED' | 'CANCELLED';
  payload: Record<string, unknown>;
  editedPayload: Record<string, unknown> | null;
  requestedById: string | null;
  delegatedToId: string | null;
  expiresAt: Date | null;
  decisions: Array<{ id: string; decidedById: string | null; decision: string; comment?: string; idempotencyKey?: string; createdAt: Date }>;
  history: Array<{ eventType: string; actorId: string | null; detail: Record<string, unknown>; createdAt: Date }>;
  createdAt: Date;
  resolvedAt: Date | null;
}

export interface AgentEntity {
  id: string;
  workspaceId: string;
  name: string;
  description: string;
  providerKey: AiProviderKey;
  modelKey: string;
  systemPrompt: string;
  temperature: number;
  maxSteps: number;
  timeoutMs: number;
  requireApproval: boolean;
  tools: Array<{ id: string; toolType: string; toolName: string; requiresApproval: boolean; config: Record<string, unknown> }>;
  memories: Array<{ id: string; backend: string; sourceType?: string; sourceRef: string }>;
  createdAt: Date;
  updatedAt: Date;
}

export interface AiUsageRecord {
  id: string;
  workspaceId: string;
  feature: string;
  providerKey: string;
  modelKey: string;
  status: 'succeeded' | 'failed' | 'fallback';
  promptTokens: number;
  completionTokens: number;
  totalTokens: number;
  estimatedCostUsd: number | null;
  latencyMs: number;
  createdAt: Date;
}

export interface ScheduleEntity {
  id: string;
  workspaceId: string;
  workflowId: string;
  name: string;
  cronExpression: string | null;
  runAt: Date | null;
  timezone: string;
  misfirePolicy: 'skip' | 'run_once';
  enabled: boolean;
  nextRunAt: Date | null;
  lastRunAt: Date | null;
  createdAt: Date;
}

export interface WebhookEntity {
  id: string;
  workspaceId: string;
  workflowId: string | null;
  name: string;
  slug: string;
  secretHash: string;
  secretEncrypted: EncryptedEnvelope;
  rateLimitPerMin: number;
  enabled: boolean;
  lastRotatedAt: Date;
  createdAt: Date;
}

export interface WebhookDeliveryEntity {
  id: string;
  webhookId: string;
  deliveryKey: string;
  statusCode: number;
  verified: boolean;
  payload: Record<string, unknown>;
  createdAt: Date;
}

export interface UploadedFileEntity {
  id: string;
  workspaceId: string;
  uploadedById: string;
  filename: string;
  mimeType: string;
  sizeBytes: number;
  sha256: string;
  storageKey: string;
  bucket: string;
  contentBase64?: string; // Temporary test-harness buffer when external S3 is absent
  createdAt: Date;
}

export interface NotificationEntity {
  id: string;
  workspaceId: string;
  userId: string;
  dedupeKey: string | null;
  channel: 'in_app' | 'push' | 'email';
  severity: 'info' | 'warning' | 'error' | 'critical';
  title: string;
  message: string;
  targetRoute: string | null;
  readAt: Date | null;
  createdAt: Date;
}

export interface NotificationPreferenceEntity {
  userId: string;
  inAppEnabled: boolean;
  pushEnabled: boolean;
  emailEnabled: boolean;
  approvalsOnly: boolean;
  failuresOnly: boolean;
}

export interface AuditLogEntity {
  id: string;
  workspaceId: string | null;
  actorUserId: string | null;
  action: string;
  resourceType: string;
  resourceId: string | null;
  metadata: Record<string, unknown>;
  createdAt: Date;
}

export interface McpServerEntity {
  id: string;
  workspaceId: string;
  name: string;
  endpointUrl: string;
  transport: 'streamable_http' | 'sse';
  authMode: 'none' | 'bearer' | 'api_key' | 'oauth';
  credentialId: string | null;
  requiresApproval: boolean;
  status: 'connected' | 'error' | 'untested';
  discoveredTools: Array<{ name: string; description: string; inputSchema?: Record<string, unknown> }>;
  resourcesCount: number;
  promptsCount: number;
  lastError: string | null;
  lastSyncedAt: Date | null;
  createdAt: Date;
}

export interface CustomIntegrationEntity {
  id: string;
  workspaceId: string;
  name: string;
  description: string;
  connectorType: 'rest_api' | 'graphql' | 'incoming_webhook' | 'outgoing_webhook' | 'custom_node';
  baseUrl: string;
  httpMethod: string;
  authType: string;
  credentialId: string | null;
  headers: Record<string, string>;
  samplePayload: string;
  published: boolean;
  version: number;
  createdAt: Date;
}

export interface SocialPostEntity {
  id: string;
  workspaceId: string;
  connectedAccountId: string;
  platform: SocialPlatform;
  status: 'draft' | 'scheduled' | 'waiting_for_approval' | 'approved' | 'publishing' | 'published' | 'failed' | 'cancelled';
  contentText: string;
  mediaUrls: string[];
  scheduledFor: Date | null;
  publishedAt: Date | null;
  idempotencyKey: string;
  providerPostId: string | null;
  providerResponse: Record<string, unknown> | null;
  errorMessage: string | null;
  isPermanentError: boolean;
  retryCount: number;
  createdAt: Date;
}

export interface BrowserTaskEntity {
  id: string;
  workspaceId: string;
  url: string;
  actions: Array<Record<string, unknown>>;
  status: 'queued' | 'waiting_approval' | 'completed' | 'blocked';
  result: Record<string, unknown> | null;
  errorMessage: string | null;
  createdAt: Date;
}

export interface WorkspaceApiKeyEntity {
  id: string;
  workspaceId: string;
  name: string;
  prefix: string;
  keyHash: string;
  scopes: string[];
  createdById: string;
  lastUsedAt: Date | null;
  revokedAt: Date | null;
  createdAt: Date;
}

@Injectable()
export class DataStoreService implements OnModuleDestroy {
  readonly users = new Map<string, UserEntity>();
  readonly usersByEmail = new Map<string, string>();
  readonly sessions = new Map<string, SessionEntity>();
  readonly verificationTokens = new Map<string, VerificationTokenEntity>();
  readonly workspaces = new Map<string, WorkspaceEntity>();
  readonly roles = new Map<string, RoleEntity>();
  readonly memberships = new Map<string, WorkspaceMemberEntity>();
  readonly invitations = new Map<string, WorkspaceInvitationEntity>();
  readonly folders = new Map<string, WorkflowFolderEntity>();
  readonly workflows = new Map<string, WorkflowEntity>();
  readonly workflowVersions = new Map<string, WorkflowVersionEntity>();
  readonly executions = new Map<string, ExecutionEntity>();
  readonly credentials = new Map<string, CredentialEntity>();
  readonly connectedAccounts = new Map<string, ConnectedAccountEntity>();
  readonly oauthStates = new Map<string, OAuthStateEntity>();
  readonly approvalPolicies = new Map<string, ApprovalPolicyEntity>();
  readonly approvalRequests = new Map<string, ApprovalRequestEntity>();
  readonly agents = new Map<string, AgentEntity>();
  readonly aiUsage: AiUsageRecord[] = [];
  readonly schedules = new Map<string, ScheduleEntity>();
  readonly webhooks = new Map<string, WebhookEntity>();
  readonly webhookDeliveries = new Map<string, WebhookDeliveryEntity>();
  readonly uploadedFiles = new Map<string, UploadedFileEntity>();
  readonly notifications = new Map<string, NotificationEntity>();
  readonly notificationPrefs = new Map<string, NotificationPreferenceEntity>();
  readonly auditLogs: AuditLogEntity[] = [];
  readonly mcpServers = new Map<string, McpServerEntity>();
  readonly customIntegrations = new Map<string, CustomIntegrationEntity>();
  readonly socialPosts = new Map<string, SocialPostEntity>();
  readonly browserTasks = new Map<string, BrowserTaskEntity>();
  readonly apiKeys = new Map<string, WorkspaceApiKeyEntity>();
  readonly customAiConfigs = new Map<string, { providerKey: AiProviderKey; baseUrl?: string; credentialId?: string }>();
  readonly aiMediaJobs = new Map<
    string,
    {
      id: string;
      workspaceId: string;
      kind: 'image' | 'video';
      providerKey: AiProviderKey;
      modelKey: string;
      operationName?: string;
      status: 'queued' | 'running' | 'succeeded' | 'failed';
      mimeType?: string;
      mediaUrl?: string;
      mediaBase64?: string;
      errorMessage?: string;
      createdAt: Date;
    }
  >();

  createWorkspaceWithDefaultRoles(
    ownerId: string,
    name: string,
    environment: 'production' | 'staging' | 'sandbox' = 'production',
  ): { workspace: WorkspaceEntity; ownerRole: RoleEntity } {
    const wsId = createId('ws');
    const now = new Date();
    const workspace: WorkspaceEntity = {
      id: wsId,
      name: name.trim(),
      slug: slugify(name),
      ownerId,
      environment,
      settings: { timezone: 'UTC', retentionDays: 90 },
      createdAt: now,
      updatedAt: now,
    };
    this.workspaces.set(wsId, workspace);

    let ownerRole!: RoleEntity;
    (Object.keys(ROLE_PERMISSION_MATRIX) as Array<Exclude<SystemRole, 'CUSTOM'>>).forEach((sysKey) => {
      const role: RoleEntity = {
        id: createId('role'),
        workspaceId: wsId,
        name: sysKey.charAt(0) + sysKey.slice(1).toLowerCase(),
        systemKey: sysKey,
        permissions: [...ROLE_PERMISSION_MATRIX[sysKey]],
        isSystem: true,
      };
      this.roles.set(role.id, role);
      if (sysKey === 'OWNER') ownerRole = role;
    });

    const member: WorkspaceMemberEntity = {
      id: createId('mem'),
      workspaceId: wsId,
      userId: ownerId,
      roleId: ownerRole.id,
      joinedAt: now,
    };
    this.memberships.set(`${wsId}:${ownerId}`, member);
    return { workspace, ownerRole };
  }

  getMembership(userId: string, workspaceId: string): WorkspaceMemberEntity | undefined {
    return this.memberships.get(`${workspaceId}:${userId}`);
  }

  getUserPermissions(userId: string, workspaceId: string): Set<PermissionKey> {
    const member = this.getMembership(userId, workspaceId);
    if (!member) return new Set();
    const role = this.roles.get(member.roleId);
    return new Set(role?.permissions ?? []);
  }

  userHasPermissions(userId: string, workspaceId: string, required: PermissionKey[]): boolean {
    const perms = this.getUserPermissions(userId, workspaceId);
    if (perms.size === 0) return false;
    return required.every((p) => perms.has(p));
  }

  recordAudit(entry: Omit<AuditLogEntity, 'id' | 'createdAt'>): void {
    this.auditLogs.unshift({
      ...entry,
      id: createId('audit'),
      createdAt: new Date(),
    });
    if (this.auditLogs.length > 5000) {
      this.auditLogs.length = 5000;
    }
  }

  async onModuleDestroy(): Promise<void> {
    // Clean shutdown hook for database pools
  }
}
