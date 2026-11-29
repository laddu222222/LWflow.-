-- LWflow Initial Normalized PostgreSQL Migration (0001_init)
-- Covers Identity & RBAC, Workflow & Graph Versioning, Execution & Artifacts,
-- Integrations & AES-256-GCM Credential Vault, Human/Auto/Conditional Approvals,
-- AI Gateway & Agents, and Operations (Schedules, Webhooks, Files, Notifications, Audit).

CREATE TYPE "UserStatus" AS ENUM ('ACTIVE', 'PENDING_VERIFICATION', 'DEACTIVATED');
CREATE TYPE "VerificationTokenType" AS ENUM ('EMAIL_VERIFICATION', 'PASSWORD_RESET', 'ACCOUNT_RECOVERY', 'MFA_CHALLENGE');
CREATE TYPE "WorkspaceEnvironment" AS ENUM ('PRODUCTION', 'STAGING', 'SANDBOX');
CREATE TYPE "SystemRoleKey" AS ENUM ('OWNER', 'ADMIN', 'MANAGER', 'EDITOR', 'OPERATOR', 'VIEWER', 'CUSTOM');
CREATE TYPE "WorkflowStatus" AS ENUM ('DRAFT', 'READY_TO_TEST', 'TESTING', 'ACTIVE', 'PAUSED', 'TURNED_OFF', 'WAITING', 'FAILED', 'COMPLETED', 'ARCHIVED');
CREATE TYPE "TriggerType" AS ENUM ('MANUAL', 'SCHEDULE', 'WEBHOOK', 'APP_EVENT', 'POLLING');
CREATE TYPE "ExecutionStatus" AS ENUM ('PENDING', 'RUNNING', 'WAITING_APPROVAL', 'PAUSED', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'TIMED_OUT');
CREATE TYPE "ExecutionMode" AS ENUM ('LIVE', 'TEST_PREVIEW', 'AGENT_RUN', 'RECOVERY_RETRY');
CREATE TYPE "LogLevel" AS ENUM ('DEBUG', 'INFO', 'WARN', 'ERROR');
CREATE TYPE "IntegrationAuthMethod" AS ENUM ('NONE', 'OAUTH2', 'BEARER', 'API_KEY', 'BASIC', 'BOT_TOKEN', 'HMAC');
CREATE TYPE "CapabilityStatus" AS ENUM ('IMPLEMENTED', 'SANDBOX_VERIFIED', 'PRODUCTION_VERIFIED', 'POLICY_GATED', 'UNAVAILABLE');
CREATE TYPE "ApprovalMode" AS ENUM ('HUMAN', 'AUTO', 'CONDITIONAL');
CREATE TYPE "ApprovalStatus" AS ENUM ('PENDING', 'APPROVED', 'EDITED_AND_APPROVED', 'REJECTED', 'CHANGES_REQUESTED', 'EXPIRED', 'CANCELLED');

CREATE TABLE "User" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "email" TEXT NOT NULL UNIQUE,
  "displayName" TEXT NOT NULL,
  "passwordHash" TEXT NOT NULL,
  "avatarUrl" TEXT,
  "status" "UserStatus" NOT NULL DEFAULT 'ACTIVE',
  "emailVerifiedAt" TIMESTAMP(3),
  "mfaEnabled" BOOLEAN NOT NULL DEFAULT false,
  "mfaSecretEncrypted" TEXT,
  "activeWorkspaceId" TEXT,
  "failedLoginAttempts" INTEGER NOT NULL DEFAULT 0,
  "lockedUntil" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "deactivatedAt" TIMESTAMP(3)
);
CREATE INDEX "User_email_status_idx" ON "User"("email", "status");

CREATE TABLE "Session" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "userId" TEXT NOT NULL REFERENCES "User"("id") ON DELETE CASCADE,
  "refreshTokenHash" TEXT NOT NULL UNIQUE,
  "deviceName" TEXT,
  "deviceType" TEXT,
  "ipAddress" TEXT,
  "userAgent" TEXT,
  "familyId" TEXT NOT NULL,
  "expiresAt" TIMESTAMP(3) NOT NULL,
  "revokedAt" TIMESTAMP(3),
  "replacedById" TEXT,
  "lastActiveAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX "Session_userId_revokedAt_idx" ON "Session"("userId", "revokedAt");
CREATE INDEX "Session_familyId_idx" ON "Session"("familyId");

CREATE TABLE "VerificationToken" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "userId" TEXT NOT NULL REFERENCES "User"("id") ON DELETE CASCADE,
  "tokenHash" TEXT NOT NULL UNIQUE,
  "type" "VerificationTokenType" NOT NULL,
  "expiresAt" TIMESTAMP(3) NOT NULL,
  "consumedAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX "VerificationToken_userId_type_idx" ON "VerificationToken"("userId", "type");

CREATE TABLE "Workspace" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "name" TEXT NOT NULL,
  "slug" TEXT NOT NULL UNIQUE,
  "ownerId" TEXT NOT NULL REFERENCES "User"("id") ON DELETE RESTRICT,
  "environment" "WorkspaceEnvironment" NOT NULL DEFAULT 'PRODUCTION',
  "settingsJson" JSONB NOT NULL DEFAULT '{}',
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX "Workspace_ownerId_idx" ON "Workspace"("ownerId");

CREATE TABLE "Role" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "systemKey" "SystemRoleKey" NOT NULL DEFAULT 'CUSTOM',
  "description" TEXT,
  "isSystem" BOOLEAN NOT NULL DEFAULT false,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE("workspaceId", "name")
);

CREATE TABLE "Permission" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "key" TEXT NOT NULL UNIQUE,
  "resource" TEXT NOT NULL,
  "action" TEXT NOT NULL,
  "description" TEXT
);

CREATE TABLE "RolePermission" (
  "roleId" TEXT NOT NULL REFERENCES "Role"("id") ON DELETE CASCADE,
  "permissionId" TEXT NOT NULL REFERENCES "Permission"("id") ON DELETE CASCADE,
  PRIMARY KEY ("roleId", "permissionId")
);

CREATE TABLE "WorkspaceMember" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "userId" TEXT NOT NULL REFERENCES "User"("id") ON DELETE CASCADE,
  "roleId" TEXT NOT NULL REFERENCES "Role"("id") ON DELETE RESTRICT,
  "invitedById" TEXT,
  "joinedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE("workspaceId", "userId")
);
CREATE INDEX "WorkspaceMember_userId_idx" ON "WorkspaceMember"("userId");

CREATE TABLE "WorkspaceInvitation" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "email" TEXT NOT NULL,
  "roleId" TEXT NOT NULL,
  "tokenHash" TEXT NOT NULL UNIQUE,
  "invitedById" TEXT NOT NULL,
  "expiresAt" TIMESTAMP(3) NOT NULL,
  "acceptedAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "WorkflowFolder" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "parentId" TEXT,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE("workspaceId", "name")
);

CREATE TABLE "Workflow" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "folderId" TEXT REFERENCES "WorkflowFolder"("id") ON DELETE SET NULL,
  "creatorId" TEXT NOT NULL REFERENCES "User"("id") ON DELETE RESTRICT,
  "name" TEXT NOT NULL,
  "description" TEXT,
  "status" "WorkflowStatus" NOT NULL DEFAULT 'DRAFT',
  "currentVersionNo" INTEGER NOT NULL DEFAULT 1,
  "activeVersionId" TEXT,
  "isFavorite" BOOLEAN NOT NULL DEFAULT false,
  "tags" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "archivedAt" TIMESTAMP(3)
);
CREATE INDEX "Workflow_workspaceId_status_idx" ON "Workflow"("workspaceId", "status");

CREATE TABLE "WorkflowVersion" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workflowId" TEXT NOT NULL REFERENCES "Workflow"("id") ON DELETE CASCADE,
  "versionNumber" INTEGER NOT NULL,
  "changelog" TEXT,
  "snapshotJson" JSONB NOT NULL,
  "checksum" TEXT NOT NULL,
  "isPublished" BOOLEAN NOT NULL DEFAULT false,
  "createdById" TEXT NOT NULL,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE("workflowId", "versionNumber")
);

CREATE TABLE "Credential" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "providerKey" TEXT NOT NULL,
  "name" TEXT NOT NULL,
  "authType" TEXT NOT NULL,
  "encryptedCiphertext" TEXT NOT NULL,
  "iv" TEXT NOT NULL,
  "authTag" TEXT NOT NULL,
  "keyVersion" TEXT NOT NULL DEFAULT 'v1',
  "maskedHint" TEXT NOT NULL,
  "scopes" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "expiresAt" TIMESTAMP(3),
  "lastRotatedAt" TIMESTAMP(3),
  "createdById" TEXT NOT NULL,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX "Credential_workspaceId_providerKey_idx" ON "Credential"("workspaceId", "providerKey");

CREATE TABLE "WorkflowNode" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workflowVersionId" TEXT NOT NULL REFERENCES "WorkflowVersion"("id") ON DELETE CASCADE,
  "nodeKey" TEXT NOT NULL,
  "nodeType" TEXT NOT NULL,
  "nodeVersion" TEXT NOT NULL DEFAULT '1.0.0',
  "category" TEXT NOT NULL,
  "label" TEXT NOT NULL,
  "configJson" JSONB NOT NULL DEFAULT '{}',
  "inputPortsJson" JSONB NOT NULL DEFAULT '[]',
  "outputPortsJson" JSONB NOT NULL DEFAULT '[]',
  "positionX" DOUBLE PRECISION NOT NULL DEFAULT 80,
  "positionY" DOUBLE PRECISION NOT NULL DEFAULT 80,
  "credentialId" TEXT REFERENCES "Credential"("id") ON DELETE SET NULL,
  "enabled" BOOLEAN NOT NULL DEFAULT true,
  "executionSettings" JSONB NOT NULL DEFAULT '{}',
  UNIQUE("workflowVersionId", "nodeKey")
);

CREATE TABLE "WorkflowConnection" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workflowVersionId" TEXT NOT NULL REFERENCES "WorkflowVersion"("id") ON DELETE CASCADE,
  "connectionKey" TEXT NOT NULL,
  "sourceNodeKey" TEXT NOT NULL,
  "targetNodeKey" TEXT NOT NULL,
  "sourceOutputPort" TEXT NOT NULL DEFAULT 'main',
  "targetInputPort" TEXT NOT NULL DEFAULT 'main',
  "connectionType" TEXT NOT NULL DEFAULT 'sequential',
  "dataMappingJson" JSONB NOT NULL DEFAULT '{}',
  UNIQUE("workflowVersionId", "connectionKey")
);

CREATE TABLE "WorkflowTrigger" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workflowId" TEXT NOT NULL REFERENCES "Workflow"("id") ON DELETE CASCADE,
  "triggerType" "TriggerType" NOT NULL,
  "configJson" JSONB NOT NULL DEFAULT '{}',
  "enabled" BOOLEAN NOT NULL DEFAULT true,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "WorkflowExecution" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "workflowId" TEXT NOT NULL REFERENCES "Workflow"("id") ON DELETE CASCADE,
  "workflowVersionId" TEXT NOT NULL REFERENCES "WorkflowVersion"("id") ON DELETE RESTRICT,
  "temporalWorkflowId" TEXT UNIQUE,
  "temporalRunId" TEXT,
  "idempotencyKey" TEXT UNIQUE,
  "triggerType" "TriggerType" NOT NULL DEFAULT 'MANUAL',
  "mode" "ExecutionMode" NOT NULL DEFAULT 'LIVE',
  "status" "ExecutionStatus" NOT NULL DEFAULT 'PENDING',
  "triggerPayloadJson" JSONB NOT NULL DEFAULT '{}',
  "outputPayloadJson" JSONB,
  "errorCategory" TEXT,
  "errorSummary" TEXT,
  "durationMs" INTEGER,
  "startedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "finishedAt" TIMESTAMP(3)
);
CREATE INDEX "WorkflowExecution_workspaceId_status_startedAt_idx" ON "WorkflowExecution"("workspaceId", "status", "startedAt");

CREATE TABLE "ExecutionStep" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "executionId" TEXT NOT NULL REFERENCES "WorkflowExecution"("id") ON DELETE CASCADE,
  "nodeKey" TEXT NOT NULL,
  "nodeType" TEXT NOT NULL,
  "nodeLabel" TEXT NOT NULL,
  "attempt" INTEGER NOT NULL DEFAULT 1,
  "status" "ExecutionStatus" NOT NULL DEFAULT 'PENDING',
  "inputJson" JSONB,
  "outputJson" JSONB,
  "errorCategory" TEXT,
  "errorMessage" TEXT,
  "durationMs" INTEGER,
  "startedAt" TIMESTAMP(3),
  "finishedAt" TIMESTAMP(3)
);

CREATE TABLE "ExecutionLog" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "executionId" TEXT NOT NULL REFERENCES "WorkflowExecution"("id") ON DELETE CASCADE,
  "stepId" TEXT,
  "level" "LogLevel" NOT NULL DEFAULT 'INFO',
  "message" TEXT NOT NULL,
  "contextJson" JSONB,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "UploadedFile" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "uploadedById" TEXT NOT NULL,
  "filename" TEXT NOT NULL,
  "mimeType" TEXT NOT NULL,
  "sizeBytes" INTEGER NOT NULL,
  "sha256" TEXT NOT NULL,
  "storageKey" TEXT NOT NULL UNIQUE,
  "bucket" TEXT NOT NULL,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "ExecutionArtifact" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "executionId" TEXT NOT NULL REFERENCES "WorkflowExecution"("id") ON DELETE CASCADE,
  "uploadedFileId" TEXT REFERENCES "UploadedFile"("id") ON DELETE SET NULL,
  "kind" TEXT NOT NULL,
  "label" TEXT NOT NULL,
  "metadataJson" JSONB NOT NULL DEFAULT '{}',
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "IntegrationProvider" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "providerKey" TEXT NOT NULL UNIQUE,
  "displayName" TEXT NOT NULL,
  "category" TEXT NOT NULL,
  "description" TEXT NOT NULL,
  "authMethod" "IntegrationAuthMethod" NOT NULL,
  "version" TEXT NOT NULL DEFAULT '1.0.0',
  "docsUrl" TEXT,
  "rateLimitRpm" INTEGER NOT NULL DEFAULT 60,
  "retryPolicy" JSONB NOT NULL DEFAULT '{}',
  "isEnabled" BOOLEAN NOT NULL DEFAULT true,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "IntegrationDefinition" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "providerId" TEXT NOT NULL REFERENCES "IntegrationProvider"("id") ON DELETE CASCADE,
  "kind" TEXT NOT NULL,
  "operationKey" TEXT NOT NULL,
  "displayName" TEXT NOT NULL,
  "description" TEXT NOT NULL,
  "configSchemaJson" JSONB NOT NULL DEFAULT '{}',
  "requiredScopes" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "isSupported" BOOLEAN NOT NULL DEFAULT true,
  UNIQUE("providerId", "kind", "operationKey")
);

CREATE TABLE "ProviderCapability" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "providerId" TEXT NOT NULL REFERENCES "IntegrationProvider"("id") ON DELETE CASCADE,
  "operationKey" TEXT NOT NULL,
  "apiVersion" TEXT NOT NULL,
  "accountTypes" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "requiredScopes" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "status" "CapabilityStatus" NOT NULL DEFAULT 'IMPLEMENTED',
  "limitations" TEXT,
  "supportsRateLimit" BOOLEAN NOT NULL DEFAULT true,
  UNIQUE("providerId", "operationKey")
);

CREATE TABLE "ConnectedAccount" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "providerId" TEXT NOT NULL REFERENCES "IntegrationProvider"("id") ON DELETE RESTRICT,
  "credentialId" TEXT REFERENCES "Credential"("id") ON DELETE SET NULL,
  "externalAccountId" TEXT,
  "accountLabel" TEXT NOT NULL,
  "accountType" TEXT,
  "status" TEXT NOT NULL DEFAULT 'connected',
  "scopes" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "metadataJson" JSONB NOT NULL DEFAULT '{}',
  "lastCheckedAt" TIMESTAMP(3),
  "tokenExpiresAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "OAuthState" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "userId" TEXT NOT NULL,
  "providerKey" TEXT NOT NULL,
  "stateToken" TEXT NOT NULL UNIQUE,
  "codeVerifier" TEXT NOT NULL,
  "redirectUri" TEXT NOT NULL,
  "scopes" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "expiresAt" TIMESTAMP(3) NOT NULL,
  "consumedAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "ApprovalPolicy" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "description" TEXT,
  "mode" "ApprovalMode" NOT NULL DEFAULT 'HUMAN',
  "version" INTEGER NOT NULL DEFAULT 1,
  "isActive" BOOLEAN NOT NULL DEFAULT true,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE("workspaceId", "name", "version")
);

CREATE TABLE "ApprovalRule" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "policyId" TEXT NOT NULL REFERENCES "ApprovalPolicy"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "priority" INTEGER NOT NULL DEFAULT 100,
  "conditionJson" JSONB NOT NULL,
  "outcome" "ApprovalMode" NOT NULL,
  "requireCriticalExplicit" BOOLEAN NOT NULL DEFAULT true,
  "isEnabled" BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE "ApprovalRequest" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "policyId" TEXT REFERENCES "ApprovalPolicy"("id") ON DELETE SET NULL,
  "executionId" TEXT REFERENCES "WorkflowExecution"("id") ON DELETE SET NULL,
  "stepNodeKey" TEXT,
  "title" TEXT NOT NULL,
  "actionType" TEXT NOT NULL,
  "riskLevel" TEXT NOT NULL DEFAULT 'medium',
  "modeEvaluated" "ApprovalMode" NOT NULL,
  "status" "ApprovalStatus" NOT NULL DEFAULT 'PENDING',
  "payloadJson" JSONB NOT NULL DEFAULT '{}',
  "editedPayloadJson" JSONB,
  "requestedById" TEXT,
  "delegatedToId" TEXT,
  "expiresAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "resolvedAt" TIMESTAMP(3)
);

CREATE TABLE "ApprovalDecision" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "requestId" TEXT NOT NULL REFERENCES "ApprovalRequest"("id") ON DELETE CASCADE,
  "decidedById" TEXT REFERENCES "User"("id") ON DELETE SET NULL,
  "decision" "ApprovalStatus" NOT NULL,
  "comment" TEXT,
  "idempotencyKey" TEXT UNIQUE,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "ApprovalHistory" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "requestId" TEXT NOT NULL REFERENCES "ApprovalRequest"("id") ON DELETE CASCADE,
  "eventType" TEXT NOT NULL,
  "actorId" TEXT,
  "detailJson" JSONB NOT NULL DEFAULT '{}',
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "AIProvider" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "providerKey" TEXT NOT NULL,
  "displayName" TEXT NOT NULL,
  "baseUrl" TEXT,
  "credentialId" TEXT,
  "isEnabled" BOOLEAN NOT NULL DEFAULT true,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "AIModel" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "providerId" TEXT NOT NULL REFERENCES "AIProvider"("id") ON DELETE CASCADE,
  "modelKey" TEXT NOT NULL,
  "displayName" TEXT NOT NULL,
  "supportsTools" BOOLEAN NOT NULL DEFAULT true,
  "supportsJson" BOOLEAN NOT NULL DEFAULT true,
  "supportsVision" BOOLEAN NOT NULL DEFAULT false,
  "contextWindow" INTEGER NOT NULL DEFAULT 128000,
  "inputCostPer1M" DOUBLE PRECISION,
  "outputCostPer1M" DOUBLE PRECISION,
  "isAvailable" BOOLEAN NOT NULL DEFAULT true,
  UNIQUE("providerId", "modelKey")
);

CREATE TABLE "AIRequest" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "feature" TEXT NOT NULL,
  "providerKey" TEXT NOT NULL,
  "modelKey" TEXT NOT NULL,
  "status" TEXT NOT NULL,
  "latencyMs" INTEGER NOT NULL,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "AIUsage" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "aiRequestId" TEXT NOT NULL UNIQUE REFERENCES "AIRequest"("id") ON DELETE CASCADE,
  "promptTokens" INTEGER NOT NULL DEFAULT 0,
  "completionTokens" INTEGER NOT NULL DEFAULT 0,
  "totalTokens" INTEGER NOT NULL DEFAULT 0,
  "estimatedCostUsd" DOUBLE PRECISION,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "AgentConfiguration" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "description" TEXT,
  "providerKey" TEXT NOT NULL,
  "modelKey" TEXT NOT NULL,
  "systemPrompt" TEXT NOT NULL,
  "temperature" DOUBLE PRECISION NOT NULL DEFAULT 0.3,
  "maxSteps" INTEGER NOT NULL DEFAULT 8,
  "timeoutMs" INTEGER NOT NULL DEFAULT 60000,
  "requireApproval" BOOLEAN NOT NULL DEFAULT true,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "AgentToolConnection" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "agentId" TEXT NOT NULL REFERENCES "AgentConfiguration"("id") ON DELETE CASCADE,
  "toolType" TEXT NOT NULL,
  "toolName" TEXT NOT NULL,
  "configJson" JSONB NOT NULL DEFAULT '{}',
  "requiresApproval" BOOLEAN NOT NULL DEFAULT true,
  "enabled" BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE "AgentMemoryReference" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "agentId" TEXT NOT NULL REFERENCES "AgentConfiguration"("id") ON DELETE CASCADE,
  "backend" TEXT NOT NULL,
  "sourceType" TEXT,
  "sourceRef" TEXT NOT NULL,
  "configJson" JSONB NOT NULL DEFAULT '{}',
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "Schedule" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "workflowId" TEXT NOT NULL REFERENCES "Workflow"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "cronExpression" TEXT,
  "runAt" TIMESTAMP(3),
  "timezone" TEXT NOT NULL DEFAULT 'UTC',
  "misfirePolicy" TEXT NOT NULL DEFAULT 'skip',
  "enabled" BOOLEAN NOT NULL DEFAULT true,
  "nextRunAt" TIMESTAMP(3),
  "lastRunAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "Webhook" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "workflowId" TEXT REFERENCES "Workflow"("id") ON DELETE SET NULL,
  "name" TEXT NOT NULL,
  "slug" TEXT NOT NULL UNIQUE,
  "secretHash" TEXT NOT NULL,
  "signingAlgorithm" TEXT NOT NULL DEFAULT 'hmac-sha256',
  "rateLimitPerMin" INTEGER NOT NULL DEFAULT 120,
  "enabled" BOOLEAN NOT NULL DEFAULT true,
  "lastRotatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "WebhookDelivery" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "webhookId" TEXT NOT NULL REFERENCES "Webhook"("id") ON DELETE CASCADE,
  "deliveryKey" TEXT NOT NULL,
  "statusCode" INTEGER NOT NULL,
  "verified" BOOLEAN NOT NULL,
  "payloadJson" JSONB NOT NULL,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE("webhookId", "deliveryKey")
);

CREATE TABLE "Notification" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "userId" TEXT NOT NULL REFERENCES "User"("id") ON DELETE CASCADE,
  "dedupeKey" TEXT UNIQUE,
  "channel" TEXT NOT NULL DEFAULT 'in_app',
  "severity" TEXT NOT NULL DEFAULT 'info',
  "title" TEXT NOT NULL,
  "message" TEXT NOT NULL,
  "targetRoute" TEXT,
  "readAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "NotificationPreference" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "userId" TEXT NOT NULL UNIQUE REFERENCES "User"("id") ON DELETE CASCADE,
  "inAppEnabled" BOOLEAN NOT NULL DEFAULT true,
  "pushEnabled" BOOLEAN NOT NULL DEFAULT true,
  "emailEnabled" BOOLEAN NOT NULL DEFAULT false,
  "approvalsOnly" BOOLEAN NOT NULL DEFAULT false,
  "failuresOnly" BOOLEAN NOT NULL DEFAULT false
);

CREATE TABLE "AuditLog" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT REFERENCES "Workspace"("id") ON DELETE SET NULL,
  "actorUserId" TEXT REFERENCES "User"("id") ON DELETE SET NULL,
  "action" TEXT NOT NULL,
  "resourceType" TEXT NOT NULL,
  "resourceId" TEXT,
  "ipAddress" TEXT,
  "metadataJson" JSONB NOT NULL DEFAULT '{}',
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "McpServer" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "endpointUrl" TEXT NOT NULL,
  "transport" TEXT NOT NULL DEFAULT 'streamable_http',
  "authMode" TEXT NOT NULL DEFAULT 'bearer',
  "credentialId" TEXT,
  "requiresApproval" BOOLEAN NOT NULL DEFAULT true,
  "status" TEXT NOT NULL DEFAULT 'untested',
  "discoveredTools" JSONB NOT NULL DEFAULT '[]',
  "resourcesCount" INTEGER NOT NULL DEFAULT 0,
  "promptsCount" INTEGER NOT NULL DEFAULT 0,
  "lastError" TEXT,
  "lastSyncedAt" TIMESTAMP(3),
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "CustomIntegration" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "name" TEXT NOT NULL,
  "description" TEXT NOT NULL,
  "connectorType" TEXT NOT NULL DEFAULT 'rest_api',
  "baseUrl" TEXT NOT NULL,
  "httpMethod" TEXT NOT NULL DEFAULT 'GET',
  "authType" TEXT NOT NULL DEFAULT 'none',
  "credentialId" TEXT,
  "headersJson" JSONB NOT NULL DEFAULT '{}',
  "schemaJson" JSONB NOT NULL DEFAULT '{}',
  "samplePayload" TEXT NOT NULL DEFAULT '{}',
  "published" BOOLEAN NOT NULL DEFAULT false,
  "version" INTEGER NOT NULL DEFAULT 1,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "SocialPost" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "connectedAccountId" TEXT NOT NULL REFERENCES "ConnectedAccount"("id") ON DELETE CASCADE,
  "platform" TEXT NOT NULL,
  "status" TEXT NOT NULL DEFAULT 'draft',
  "contentText" TEXT NOT NULL,
  "mediaUrls" TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  "scheduledFor" TIMESTAMP(3),
  "publishedAt" TIMESTAMP(3),
  "idempotencyKey" TEXT NOT NULL UNIQUE,
  "providerPostId" TEXT,
  "providerResponse" JSONB,
  "errorMessage" TEXT,
  "isPermanentError" BOOLEAN NOT NULL DEFAULT false,
  "retryCount" INTEGER NOT NULL DEFAULT 0,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE "BrowserTask" (
  "id" TEXT NOT NULL PRIMARY KEY,
  "workspaceId" TEXT NOT NULL REFERENCES "Workspace"("id") ON DELETE CASCADE,
  "url" TEXT NOT NULL,
  "actionsJson" JSONB NOT NULL,
  "status" TEXT NOT NULL DEFAULT 'queued',
  "resultJson" JSONB,
  "errorMessage" TEXT,
  "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "finishedAt" TIMESTAMP(3)
);
