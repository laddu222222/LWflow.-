-- LWflow Migration 0002: Workspace API Keys & Execution/Audit Composite Indexes

CREATE TABLE IF NOT EXISTS "WorkspaceApiKey" (
    "id" TEXT NOT NULL,
    "workspaceId" TEXT NOT NULL,
    "name" TEXT NOT NULL,
    "prefix" TEXT NOT NULL,
    "keyHash" TEXT NOT NULL,
    "scopes" TEXT[] DEFAULT ARRAY[]::TEXT[],
    "createdById" TEXT NOT NULL,
    "lastUsedAt" TIMESTAMP(3),
    "revokedAt" TIMESTAMP(3),
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "WorkspaceApiKey_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "WorkspaceApiKey_workspaceId_fkey"
      FOREIGN KEY ("workspaceId") REFERENCES "Workspace"("id") ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS "WorkspaceApiKey_keyHash_key"
  ON "WorkspaceApiKey"("keyHash");

CREATE INDEX IF NOT EXISTS "WorkspaceApiKey_workspaceId_revokedAt_idx"
  ON "WorkspaceApiKey"("workspaceId", "revokedAt");
