# API Overview

Base URL: `/api/v1` · Swagger UI: `/api/docs`.

## Standard Response Envelope

All successful responses wrap payloads via `EnvelopeInterceptor`:
```json
{
  "success": true,
  "data": {},
  "meta": { "requestId": "req_...", "timestamp": "2026-11-29T00:00:00.000Z" }
}
```

All errors normalize through `GlobalExceptionFilter` with automatic secret scrubbing:
```json
{
  "success": false,
  "error": {
    "code": "FORBIDDEN",
    "message": "Redacted plain error message",
    "category": "permission",
    "requestId": "req_..."
  }
}
```

## Authentication & Tenancy Headers
- `Authorization: Bearer <accessToken>` on all protected routes.
- `x-workspace-id: <workspaceId>` (optional when targeting `activeWorkspaceId`; enforced via `WorkspaceRbacGuard`).
