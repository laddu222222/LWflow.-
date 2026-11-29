# Integrations, Credential Vault & Social Publishing API

- `GET /api/v1/integrations/providers` & `GET /api/v1/integrations/providers/:providerKey` — Provider catalog & capability statuses.
- `GET /api/v1/integrations` — Workspace connected accounts (`integration:read`).
- `POST /api/v1/integrations/connect` — Direct token/API key connection encrypted in vault (`integration:connect`).
- `POST /api/v1/integrations/oauth/authorize` & `POST /api/v1/integrations/oauth/callback` — PKCE S256 OAuth 2.0 flow with single-use anti-CSRF `state` consumption.
- `POST /api/v1/integrations/:accountId/test` & `DELETE /api/v1/integrations/:accountId`.
- `GET /api/v1/credentials`, `POST /api/v1/credentials`, `POST /api/v1/credentials/:credentialId/rotate`, `DELETE /api/v1/credentials/:credentialId` — AES-256-GCM encrypted vault (raw secrets are never returned over REST).
- `GET /api/v1/social/accounts`, `GET /api/v1/social/publishing`, `POST /api/v1/social/publishing` — Idempotent, approval-gated social publishing for 9 platforms.
