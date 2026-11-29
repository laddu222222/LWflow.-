# Module & Package Architecture

`lwflow-backend/` is structured as a modular monolith + internal workspace packages:

- `@lwflow/shared-types` — Canonical `ApiResponseEnvelope` / `ApiErrorEnvelope`, error taxonomy, 29 RBAC `PERMISSION_KEYS`, `ROLE_PERMISSION_MATRIX`, 40 `NODE_CATEGORIES`, `WORKFLOW_STATUSES`, `SOCIAL_PLATFORMS`, and `AI_PROVIDER_KEYS`.
- `@lwflow/shared-schemas` — Strict Zod DTO validation schemas used via `ZodValidationPipe`.
- `@lwflow/security` — `scrypt` password hashing, HS256 JWT signing/verification, `AES-256-GCM` versioned vault cipher, deep secret redaction, SSRF validator, Webhook HMAC-SHA256 + anti-replay, and RFC 6238 TOTP MFA.
- `@lwflow/workflow-schema` — DAG validator, Kahn topological sort, `{{ $json.* }}` template interpolation, and branch condition evaluator.
- `@lwflow/node-sdk` — Central Node Registry spanning all 40 categories, typed field schemas, permission bindings, and runtime handlers.
- `@lwflow/integration-sdk` — Integration catalog covering Slack, Telegram, GitHub, Stripe, and 9 social platforms.
- `@lwflow/provider-adapters` — AI Gateway multi-vendor invokers + cost calculation, and social publishing payload adapters.
- `@lwflow/execution-engine` — Stateful graph runner supporting conditional branches, error branches, retries, approval pause/resume, cancellation, and log scrubbing.
- `apps/api/src/modules/*` — NestJS domain controllers and services sharing `DataStoreService`, `JwtAuthGuard`, `WorkspaceRbacGuard`, and `RateLimitGuard`.
