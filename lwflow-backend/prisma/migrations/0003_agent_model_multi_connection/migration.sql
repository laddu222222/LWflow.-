-- LWflow Migration 0003: Universal AI Agent & AI Model Multi-Connection Schema

ALTER TABLE "WorkflowConnection"
  ADD COLUMN IF NOT EXISTS "workflowId" TEXT,
  ADD COLUMN IF NOT EXISTS "displayOrder" INTEGER NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS "enabled" BOOLEAN NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS "settingsJson" JSONB NOT NULL DEFAULT '{}'::jsonb,
  ADD COLUMN IF NOT EXISTS "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ADD COLUMN IF NOT EXISTS "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS "WorkflowConnection_workflowId_idx"
  ON "WorkflowConnection"("workflowId");

CREATE INDEX IF NOT EXISTS "WorkflowConnection_version_endpoints_idx"
  ON "WorkflowConnection"("workflowVersionId", "sourceNodeKey", "targetNodeKey");

ALTER TABLE "AIModel"
  ADD COLUMN IF NOT EXISTS "supportsStreaming" BOOLEAN NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS "capabilitiesJson" JSONB NOT NULL DEFAULT '{}'::jsonb,
  ADD COLUMN IF NOT EXISTS "parameterSchemaJson" JSONB NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE "AgentConfiguration"
  ADD COLUMN IF NOT EXISTS "maxToolCalls" INTEGER NOT NULL DEFAULT 12,
  ADD COLUMN IF NOT EXISTS "fallbackEnabled" BOOLEAN NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS "maxFallbackAttempts" INTEGER NOT NULL DEFAULT 3,
  ADD COLUMN IF NOT EXISTS "structuredOutput" BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS "routingPolicyJson" JSONB NOT NULL DEFAULT '{}'::jsonb;
