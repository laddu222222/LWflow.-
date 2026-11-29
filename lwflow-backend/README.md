# LWflow Backend Platform

Modular TypeScript / NestJS automation backend + durable worker runtime powering LWflow workflows, encrypted credential vault, Human/Auto/Conditional approvals, AI Gateway, and 9 official social media integrations.

## Architecture Overview

- `apps/api`: NestJS REST API (`http://localhost:3000/api/v1`), Swagger docs (`/api/docs`), SSE execution event streams, JWT + Workspace RBAC guards, Helmet + CORS, global envelope interceptor, and secret-redacted exception filter.
- `apps/worker`: Temporal workflow orchestration + BullMQ job fleet (`workflow-worker`, `scheduler-worker`, `retry-worker`).
- `packages/`:
  - `@lwflow/shared-types`: Canonical envelopes, error taxonomy, 29 RBAC permission keys, 40 node categories.
  - `@lwflow/shared-schemas`: Zod request/DTO validation schemas.
  - `@lwflow/security`: `scrypt` password hashing, HS256 JWT, `AES-256-GCM` versioned Credential Vault, secret masking & deep redaction, SSRF validator, Webhook HMAC-SHA256 + anti-replay, RFC 6238 TOTP MFA.
  - `@lwflow/workflow-schema`: DAG cycle/port/orphan validator, Kahn topological sort, `{{ $json.* }}` expression resolver.
  - `@lwflow/node-sdk`: Central Node Registry covering all 40 categories.
  - `@lwflow/integration-sdk`: Provider catalog (Slack, Telegram, GitHub, Stripe, Instagram, Facebook, YouTube, TikTok, X, LinkedIn, Pinterest, Reddit, Threads).
  - `@lwflow/provider-adapters`: AI Gateway (OpenAI, Gemini, Anthropic, Groq, DeepSeek, Ollama, Custom OpenAI) & Social payload adapters.
  - `@lwflow/execution-engine`: Graph executor with branching, non-transient retry halting, error branch routing, Human Approval pause/resume, and secret scrubbing.
- `prisma/`: PostgreSQL 16 schema, initial SQL migration (`0001_init`), and idempotent catalog seed (`prisma/seed/seed.ts`).

## Local Setup & Verification

```bash
cd lwflow-backend
cp .env.example .env
npm install
npx prisma generate --schema prisma/schema.prisma
npm run typecheck
npm test
```

### Full Infrastructure Stack (PostgreSQL, Redis, Temporal, MinIO)

```bash
docker compose up -d
npx prisma migrate deploy --schema prisma/schema.prisma
npx tsx prisma/seed/seed.ts
```

> **Note on Environment**: Unit, workflow engine, AI/approval service, and Supertest HTTP API/security E2E tests execute in-process against the built-in `STORAGE_BACKEND=memory` store when PostgreSQL, Redis, or Temporal daemons are not running locally. Set real vendor keys and OAuth client credentials in `.env` before calling live external third-party APIs.
