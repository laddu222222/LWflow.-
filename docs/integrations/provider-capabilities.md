# Provider Capabilities Matrix

Every integration provider registers machine-readable `ProviderCapability` records stating API version, account types, required scopes, rate limits (`rateLimitRpm`), and honest capability status:

- `implemented`: Full request builder, payload validation, and OAuth/auth scheme ready.
- `sandbox_verified` / `production_verified`: Verified against vendor sandbox or production app credentials.
- `policy_gated`: Vendor requires formal App Review / Partner Audit (e.g., Instagram Graph Publish, TikTok Direct Post, Meta Pages, Pinterest Production) before external dispatch succeeds for third-party accounts.
- `unavailable`: Disabled or deprecated upstream operation.

Capability matrices are queryable via `GET /api/v1/integrations/providers/:providerKey` and seeded into PostgreSQL via `prisma/seed/seed.ts`.
