# LWflow Dependency & Environment Compatibility Analysis (Audit)

## 1. Existing Android Dependency Baseline (`gradle/libs.versions.toml`)
- **Gradle / AGP**: AGP `9.1.1`, Gradle `9.3.1`, Kotlin `2.4.21`, KSP `2.3.5`.
- **Android SDK**: `compileSdk 36`, `targetSdk 36`, `minSdk 24`, Java `11` bytecode target.
- **Networking on Android**: `okhttp 4.10.0` (active), `retrofit 2.12.0` + `moshi 1.15.2` (currently commented in `app/build.gradle.kts`, ready to uncomment when connecting Android REST clients to `/api/v1/`).
- **Important Isolation Constraint**: `compile_applet` invokes the root Gradle build (`:app`). All new backend code MUST reside inside `lwflow-backend/` outside `app/` and `settings.gradle.kts`, ensuring zero impact on Android APK compilation.

---

## 2. Backend Runtime & Container Environment Inspection

Verified directly in `/app/applet`:

| Tool / Service | Status in Container | Version / Detail | Engineering Impact |
| --- | --- | --- | --- |
| **Node.js** | **Available** | `v22.23.4` LTS | Primary backend & worker runtime; includes native `node:crypto`, `fetch`, `node:test`, `node:vm`/worker threads |
| **npm** | **Available** | `10.9.9` (`npm ping` 392ms) | Can install TypeScript, NestJS/Fastify, Prisma, Zod, Vitest, Swagger packages |
| **TypeScript / NestJS** | **Installable via npm** | Target NestJS v10/v11 + TS 5.x | Strict-mode modular monolith + standalone worker entrypoint |
| **Prisma ORM** | **Installable via npm** | Target Prisma `^6.x` | Full PostgreSQL `schema.prisma`, generated client, SQL migrations, validation (`npx prisma validate`) |
| **PostgreSQL (`psql`)** | **NOT Installed in Container** | Daemon absent | Cannot run live `prisma migrate deploy` or live Postgres integration tests inside this container; **must be provisioned via Docker Compose / remote managed Postgres**. Schema, SQL migrations, and repository tests against in-memory/contract drivers will be verified locally, and live Postgres execution clearly flagged as container-blocked. |
| **Redis (`redis-server`)** | **NOT Installed in Container** | Daemon absent | Cannot run live Redis / BullMQ integration tests inside this container; queue adapters & worker orchestration are cleanly abstracted and configured for Docker/production Redis |
| **Temporal Server / CLI** | **NOT Installed in Container** | Daemon absent | Temporal `@temporalio/workflow` + `@temporalio/activity` + `@temporalio/worker` contracts and deterministic workflows will be implemented alongside a local deterministic execution runner for unit/E2E tests in this container; live Temporal cluster tests flagged as requiring Docker Compose |
| **Docker / Docker Compose** | **NOT Installed in Container** | Binary absent | Production `Dockerfile`s and `docker-compose.yml` (Postgres 16, Redis 7, Temporal, MinIO S3, API, Worker, Prometheus/OTel) will be authored and validated syntactically, ready to run on any Docker host |
| **External Provider Credentials** | **Absent (Zero secrets)** | `.env.example` placeholders only | Social media (`Meta`, `YouTube`, `TikTok`, `X`, `LinkedIn`, `Pinterest`, `Reddit`, `Threads`) & 3P AI keys (`OpenAI`, `Anthropic`, `Groq`) cannot execute live vendor calls without user secrets in deployment environment |

---

## 3. Selected Backend Package Strategy (Compatible with Node v22)
- **Framework**: NestJS (`@nestjs/common`, `@nestjs/core`, `@nestjs/platform-express`, `@nestjs/swagger`, `@nestjs/jwt`, `reflect-metadata`, `rxjs`) OR Fastify/Express modular DI. NestJS v10 (`^10.4.x`) is mature, works seamlessly with Node `v22.23.4` + TypeScript 5.6+, has built-in `@nestjs/swagger` OpenAPI generation, DI modules matching §4–5, and clean microservice/worker bootstrapping.
- **Validation**: `zod` (`^3.23.x`) + custom NestJS `ZodValidationPipe` so schemas are shared across `packages/shared-schemas`, API DTOs, AI structured outputs, and Temporal inputs.
- **Database**: `prisma` + `@prisma/client` (`^6.x`) targeting PostgreSQL 16.
- **Queues & Orchestration**: `@temporalio/client`, `@temporalio/worker`, `@temporalio/workflow`, `@temporalio/activity` + `bullmq` (`^5.x`) + `ioredis` (`^5.x`).
- **Observability**: `@opentelemetry/api`, `@opentelemetry/sdk-node` (with graceful no-op fallback when collector endpoint is unconfigured).
- **Security**: Node native `node:crypto` (`scryptSync`/`timingSafeEqual` for passwords, `AES-256-GCM` authenticated encryption with key versioning for Credential Vault, `HMAC-SHA256` for webhooks, `helmet`, strict CORS, token bucket rate limiter, private-IP/DNS SSRF guard).
- **Testing**: Node `vitest` or built-in `node:test` (`tsx --test` / `vitest`) + `supertest` for HTTP API & security regression tests that **actually execute** inside the container.
