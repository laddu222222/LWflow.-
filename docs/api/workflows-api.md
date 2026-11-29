# Workflows, Versions, Templates & Nodes API

- `GET /api/v1/workflows` — Filter by `status`, `search`, `favorite`, `folderId`. Requires `workflow:read`.
- `GET /api/v1/workflows/:workflowId` — Returns workflow metadata + active immutable version snapshot.
- `POST /api/v1/workflows` — Creates workflow + initial immutable `v1` snapshot. Requires `workflow:create`.
- `PATCH /api/v1/workflows/:workflowId` — Updates metadata/status or appends a new immutable version (`versionNumber + 1`). Requires `workflow:edit`.
- `POST /api/v1/workflows/:workflowId/duplicate` — Clones workflow as a new `draft`.
- `POST /api/v1/workflows/validate` — Runs DAG validator (triggers, cycles, broken connections, port checks, orphans).
- `DELETE /api/v1/workflows/:workflowId` — Requires `workflow:delete`.
- `GET /api/v1/workflow-versions/:workflowId` & `POST /api/v1/workflow-versions/:workflowId/rollback/:versionNumber` — Non-destructive rollback creating a new immutable version.
- `GET /api/v1/workflow-templates` — Starter workflow blueprints.
- `GET /api/v1/nodes`, `GET /api/v1/nodes/categories` (40 categories), `POST /api/v1/node-tests` — Central Node Registry & single-node isolated test execution.
