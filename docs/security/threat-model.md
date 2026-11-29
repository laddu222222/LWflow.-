# Threat Model & Controls

| Threat | Mitigation Implemented | Verification Test |
| --- | --- | --- |
| Credential leakage in API/logs | AES-256-GCM envelope storage, `maskSecret`, `redactSecrets`, `GlobalExceptionFilter` scrubbing | `security.unit.spec.ts`, `api-e2e-security.spec.ts` |
| Cross-workspace IDOR / privilege escalation | Mandatory `WorkspaceRbacGuard` membership + permission check per `workspaceId` | `api-e2e-security.spec.ts` (User B cross-ws `403`, Viewer `403`) |
| Refresh token theft & replay | One-time opaque refresh rotation; replay revokes entire `familyId` | `api-e2e-security.spec.ts` (`401` across family) |
| SSRF against internal VPC / metadata | `validateSafeOutboundUrl` IP/hostname/scheme blocklist; SSRF classified non-retryable `'permission'` | `security.unit.spec.ts`, `workflow-engine.spec.ts`, `api-e2e-security.spec.ts` |
| OAuth CSRF / code interception | PKCE S256 + single-use `OAuthState.consumedAt` | `api-e2e-security.spec.ts` (`400` on replay) |
| Webhook spoofing / replay | `hmac-sha256` signature, 300s timestamp window, `(webhookId, deliveryKey)` uniqueness | `security.unit.spec.ts`, `api-e2e-security.spec.ts` (`409` / `403`) |
| Malicious file spoofing | Extension + MIME + magic-byte validation (`PDF`, `PNG`, `JPEG`) | `api-e2e-security.spec.ts` (`400` on spoofed `.pdf`) |
| Unauthorized AI/browser consequential actions | Critical-action Human Approval override + CAPTCHA/paywall block | `approvals-and-ai.spec.ts`, `api-e2e-security.spec.ts` |
