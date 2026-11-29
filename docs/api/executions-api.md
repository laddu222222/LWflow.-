# Executions, Monitoring & Failure Recovery API

- `GET /api/v1/executions` — Lists executions filtered by `status` and `workflowId`.
- `GET /api/v1/executions/:executionId` — Full step-by-step execution trace, inputs/outputs, durations, and categorized error summaries.
- `GET /api/v1/executions/:executionId/events` — Server-Sent Events (SSE) real-time stream (`execution.update`) until terminal status.
- `GET /api/v1/execution-logs/:executionId` — Secret-redacted chronological execution logs.
- `POST /api/v1/executions/workflows/:workflowId/start` — Starts `live` or `test_preview` run against the active immutable workflow snapshot.
- `POST /api/v1/executions/:executionId/cancel` — Cancels in-flight or waiting execution.
- `GET /api/v1/executions/:executionId/diagnose` — Categorizes failures and offers `fix_automatically_with_ai` and `fix_manually` recovery paths.
- `POST /api/v1/executions/:executionId/recover` — Applies manual patch (preserving historical versions) or AI recovery plan and retries execution (`RECOVERY_RETRY`).
