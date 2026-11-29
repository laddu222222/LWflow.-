# Security Architecture

- **Password Storage**: `scrypt` (`N=16384, r=8, p=1`, random 16-byte per-password salt) verified with `crypto.timingSafeEqual`.
- **Session & Token Security**: HS256 JWT access tokens paired with opaque `SHA-256`-hashed refresh tokens tracked by `familyId`. Refresh reuse immediately revokes the entire session family. Optional RFC 6238 TOTP MFA supported.
- **Multi-Tenant Authorization**: Server-side `JwtAuthGuard` + `WorkspaceRbacGuard` resolve user membership and 29 granular `PERMISSION_KEYS` per target workspace (`OWNER`, `ADMIN`, `MANAGER`, `EDITOR`, `OPERATOR`, `VIEWER`, `CUSTOM`).
- **Transport & App Hardening**: `helmet()` HTTP security headers, strict allowlisted CORS (`corsOrigins`), Zod DTO schema rejection of malformed requests, per-endpoint IP rate limiting (`RateLimitGuard`), and universal secret redaction in logs, error filters, and approval previews.
- **SSRF & Unsafe Content Blocking**: `validateSafeOutboundUrl` blocks `127.0.0.0/8`, `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `169.254.0.0/16` (cloud metadata), `::1`, `.internal`/`.local`, `file://`, and `javascript:` URIs across HTTP nodes, OAuth redirects, MCP endpoints, social media URLs, and Playwright tasks.
