# Changelog

## [1.0.0] - 2026-11-29

### Added
- Complete modular TypeScript backend under `lwflow-backend/` (`apps/api`, `apps/worker`, 9 internal `@lwflow/*` workspace packages).
- PostgreSQL 16 Prisma schema covering Identity/RBAC, Workflow Versioning, Executions, Integrations, AES-256-GCM Vault, Human/Auto/Conditional Approvals, AI Gateway & Agents, Webhooks, Schedules, Files, Audit Logs, Social Media, and Browser Automation.
- Restored security primitives (`scrypt`, HS256 JWT rotation + reuse detection, TOTP MFA, SSRF blocklist, Webhook HMAC + anti-replay, log secret redaction).
- Added real-time SSE execution stream (`GET /api/v1/executions/:executionId/events`), failure diagnosis, and manual/AI recovery with version preservation.
- Added 18 automated unit, DAG, approval/AI, security regression, and 12-step End-to-End API tests via Vitest & Supertest.
- Added multi-stage Dockerfiles, `docker-compose.yml`, PostgreSQL backup/restore scripts, and GitHub Actions CI pipeline.
