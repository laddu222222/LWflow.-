# Execution Architecture

1. **Snapshot Pinning**: Starting a workflow resolves its active immutable `WorkflowVersion` snapshot (`nodes` + `connections`), preventing mid-flight edits from mutating running instances.
2. **DAG Validation**: Prior to execution, `validateWorkflowGraph` verifies an enabled Trigger node exists, ports exist on connected nodes, no broken edges or non-loop cycles exist, and node types exist in `NodeRegistry`.
3. **Topological Execution & Branching**: Nodes execute in Kahn topological order. Downstream nodes only run when at least one incoming edge is activated (`main`, `true`, `false`, `case_*`, or `error`).
4. **Error Routing & Retry Separation**: Transient failures retry up to configured limits (`retry.policy.ts`). Non-transient failures (`permission`, `invalid_data`, `logic`, `authentication`, `missing_information`, `mapping` — including SSRF blocks) halt retries immediately and route to `error` edges if present, or fail cleanly.
5. **Durable Pause / Resume**: `human_approval` nodes pause execution at `WAITING_APPROVAL`. Submitting `approved` or `edited_and_approved` on `/api/v1/approvals/:id/decide` resumes the execution cleanly from `pausedAtNodeKey`.
6. **Live Updates & Recovery**: Clients poll `/api/v1/executions/:id` or subscribe to SSE `GET /api/v1/executions/:id/events`. Failed executions expose `/diagnose` and `/recover` (`fix_automatically_with_ai` / `fix_manually`).
