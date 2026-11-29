# Database Design (PostgreSQL 16 + Prisma)

Schema location: `lwflow-backend/prisma/schema.prisma`.

## Domain Model Groups

1. **Identity & Tenancy**: `User`, `Session` (token family tracking + revocation), `VerificationToken`, `Workspace`, `Role`, `Permission`, `RolePermission`, `WorkspaceMember`, `WorkspaceInvitation`.
2. **Workflows & Graphs**: `WorkflowFolder`, `Workflow`, `WorkflowVersion` (immutable `snapshotJson` + SHA-256 `checksum`), `WorkflowNode`, `WorkflowConnection`, `WorkflowTrigger`.
3. **Executions & Telemetry**: `WorkflowExecution`, `ExecutionStep`, `ExecutionLog` (secret-scrubbed prior to write), `ExecutionArtifact` (linked to S3 metadata).
4. **Integrations & Vault**: `IntegrationProvider`, `IntegrationDefinition`, `ProviderCapability`, `Credential` (`encryptedCiphertext`, `iv`, `authTag`, `keyVersion`, `maskedHint`), `ConnectedAccount`, `OAuthState`.
5. **Approval System**: `ApprovalPolicy`, `ApprovalRule`, `ApprovalRequest`, `ApprovalDecision` (`idempotencyKey` unique), `ApprovalHistory`.
6. **AI Gateway & Agents**: `AIProvider`, `AIModel`, `AIRequest`, `AIUsage`, `AgentConfiguration`, `AgentToolConnection`, `AgentMemoryReference`.
7. **Operations**: `Schedule`, `Webhook`, `WebhookDelivery` (unique `(webhookId, deliveryKey)` anti-replay), `UploadedFile`, `Notification` (`dedupeKey` unique), `NotificationPreference`, `AuditLog`, `McpServer`, `CustomIntegration`, `SocialPost`, `BrowserTask`.
