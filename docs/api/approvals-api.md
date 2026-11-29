# Approvals Governance API

Supports **Human Approval**, **Auto-Approve**, and **Conditional Auto-Approve** modes.

- `GET /api/v1/approval-rules` — Lists workspace policies and rule priority conditions.
- `POST /api/v1/approval-rules` — Creates versioned policy (`mode: 'human' | 'auto' | 'conditional'`). Requires `approval:policy_manage`.
- `GET /api/v1/approvals` & `GET /api/v1/approvals/:requestId` — Lists approval requests with redacted payload previews and full event history.
- `POST /api/v1/approvals/:requestId/decide` — Submits `approved`, `edited_and_approved`, `rejected`, or `changes_requested` with optional `idempotencyKey`. Automatically triggers paused execution resumption when linked to a `WAITING_APPROVAL` run.
- `POST /api/v1/approvals/:requestId/delegate` — Reassigns pending review to another authorized workspace member.

Critical safeguards: Any action matching `critical` risk or financial/bulk-delete keywords (`payment`, `charge`, `refund`, `delete`, `purge`, `bulk`) is never auto-approved.
