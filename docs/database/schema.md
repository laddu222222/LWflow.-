# LWflow Database & Security Schema

## Cloud Firestore Collections (Named Database)

All user-owned automation data is scoped under `/users/{userId}` and enforced by `firestore.rules`:

1. `/users/{userId}` (`UserProfile`): Operator identity (`userId`, `displayName`, `email`, `photoUrl`, `role`, `activeWorkspaceId`).
2. `/users/{userId}/workspaces/{workspaceId}` (`Workspace`): `workspaceId`, `name`, `slug`, `role`, `environmentLabel` (`production` | `staging` | `sandbox`).
3. `/users/{userId}/workflows/{workflowId}` (`WorkflowDocument`): `workflowId`, `workspaceId`, `name`, `description`, `status`, `version`, `triggerType`, `nodeCount`, `nodes` (<= 50), `connections` (<= 100).
4. `/users/{userId}/connections/{connectionId}` (`ConnectedAccount`): `connectionId`, `workspaceId`, `integrationId`, `integrationName`, `authType`, `accountLabel`, `status`, `scopes` (<= 20), `maskedSecretHint`, `hasLocalSecret`. **No raw secrets stored.**
5. `/users/{userId}/mcpServers/{serverId}` (`McpServerConnection`): `serverId`, `workspaceId`, `name`, `endpointUrl`, `transport`, `authMode`, `requiresApproval`, `status`, `discoveredTools` (<= 50), `resourcesCount`, `promptsCount`, `lastError`.
6. `/users/{userId}/customIntegrations/{customId}` (`CustomIntegration`): `customId`, `workspaceId`, `name`, `description`, `connectorType`, `baseUrl`, `httpMethod`, `authType`, `headersSummary`, `samplePayload`, `published`, `version`.
7. `/users/{userId}/aiAgents/{agentId}` (`AiAgentConfig`): `agentId`, `workspaceId`, `name`, `provider`, `modelId`, `systemPrompt`, `allowedTools` (<= 20), `requireApproval`, `temperature`.
8. `/users/{userId}/executions/{executionId}` (`WorkflowExecution`): `executionId`, `workspaceId`, `workflowId`, `workflowName`, `triggerType`, `status`, `mode` (`live` | `test_preview` | `agent_run`), `durationMs`, `errorSummary`, `nodeResults` (<= 50), `startedAt`, `finishedAt`.

## Local Room Database (`lwflow_local.db` v2)

- `cached_workflows`: Offline workflow index.
- `recent_searches`: Last 8 search queries.
- `workspace_notifications`: Local failure/system alerts.
