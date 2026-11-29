# Workflow Lifecycle & Versioning

Supported statuses (`WORKFLOW_STATUSES`): `draft`, `ready_to_test`, `testing`, `active`, `paused`, `turned_off`, `waiting`, `failed`, `completed`, `archived`.

- **Immutable Snapshots**: Creating or updating a workflow graph computes a deterministic SHA-256 checksum and writes a new `WorkflowVersion` row without mutating prior snapshots.
- **Safe Rollback**: `POST /api/v1/workflow-versions/:workflowId/rollback/:versionNumber` creates a fresh immutable version copying the target historical snapshot so audit history remains intact.
- **AI Generation Safety**: `POST /api/v1/ai/generate-workflow` always saves workflows in `draft` status using only registered Node Registry node types, requiring explicit operator activation.
