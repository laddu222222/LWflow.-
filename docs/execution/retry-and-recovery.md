# Retry & Failure Recovery

- **Retry Classification (`apps/worker/src/retry-worker/retry.policy.ts` & `packages/execution-engine`)**:
  - Transient errors (`timeout`, `rate_limit`, `api_failure`, `server_failure`) retry with exponential backoff + jitter up to the node's `maxRetries`.
  - Non-transient errors (`permission` including SSRF blocks, `invalid_data`, `authentication`, `missing_information`, `logic`, `mapping`) halt retries immediately on attempt 1.
- **Error Edge Routing**: If a failing node defines an outgoing `error` connection, the workflow transitions to the fallback recovery branch cleanly.
- **Diagnosis & Recovery**: Operators inspect `GET /api/v1/executions/:id/diagnose` and trigger `POST /api/v1/executions/:id/recover` with either:
  - `fix_automatically_with_ai`
  - `fix_manually` + `manualPatch` (clones a new immutable version with patched node config before re-running `RECOVERY_RETRY`, keeping prior snapshots untouched).
