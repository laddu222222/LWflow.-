# Integration Architecture

- **Registry Catalog (`@lwflow/integration-sdk`)**: Every provider declares authentication method (`oauth2`, `bearer`, `api_key`, `basic`, `bot_token`, `hmac`), operations (`trigger` / `action`), API version, account types, required scopes, rate limits, and capability status (`implemented`, `sandbox_verified`, `production_verified`, `policy_gated`, `unavailable`).
- **OAuth 2.0 PKCE + Anti-CSRF Flow**:
  1. `POST /api/v1/integrations/oauth/authorize` creates a single-use cryptographic `stateToken` + `S256` PKCE challenge stored in `OAuthState`.
  2. `POST /api/v1/integrations/oauth/callback` atomically consumes the `stateToken` (rejecting any replay), validates server OAuth client credentials, encrypts the issued token via `AES-256-GCM`, and stores a `ConnectedAccount`.
- **Direct Secret Connections**: Bot tokens / API keys use `POST /api/v1/integrations/connect`, encrypting secrets in `Credential` before storing masked hints (`••••1234`).
- **MCP & Custom Integrations**: HTTPS endpoints and MCP servers pass mandatory SSRF validation before registration; high-risk tools default to `requiresApproval: true`.
