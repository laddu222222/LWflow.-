# System Architecture

LWflow separates the mobile Jetpack Compose frontend (`app/`) from the modular TypeScript backend (`lwflow-backend/`).

## Runtime Components

1. **NestJS REST & SSE API (`lwflow-backend/apps/api`)** — Exposes `/api/v1` endpoints for Auth/RBAC, Workspaces, Workflows & Immutable Versioning, Node Registry & Node Testing, Executions (+ SSE live stream), Human/Auto/Conditional Approvals, AI Model Gateway, Encrypted Credential Vault, Official Integrations/OAuth, Social Publishing, Schedules, Signed Webhooks, MCP & Custom Integrations, Files, Notifications, Analytics, and Audit Logs.
2. **Temporal + BullMQ Worker Fleet (`lwflow-backend/apps/worker`)** — Handles durable long-running execution workflows (including `WAITING_APPROVAL` signal pause/resume), timezone-aware cron scheduling with misfire policy enforcement, and exponential retry queues that immediately stop on non-transient validation/permission errors.
3. **PostgreSQL 16 + Prisma (`lwflow-backend/prisma`)** — Primary relational store for 7 domain entity groups (Identity/RBAC, Workflow Graphs/Versions, Executions, Integrations/Vault, Approvals, AI/Agents, Operations). An in-memory `DataStoreService` (`STORAGE_BACKEND=memory`) enables rapid isolated test execution without external daemons.
4. **Redis & S3 Object Storage (External Services)** — Configured for production rate limiting, BullMQ queues, and binary artifact storage (files/screenshots are referenced by `storageKey`, never stored as PostgreSQL BLOBs).
