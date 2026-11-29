# Production Deployment Guide

- **Containers**: Build using `lwflow-backend/infrastructure/docker/Dockerfile.api` and `Dockerfile.worker` (non-root Alpine containers with `/api/v1/health` Docker healthchecks).
- **Required Environment Secrets**:
  - `DATABASE_URL` (PostgreSQL 16 TLS connection)
  - `REDIS_URL` (Redis 7 with auth)
  - `TEMPORAL_ADDRESS` & `TEMPORAL_NAMESPACE`
  - `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, `CREDENTIAL_VAULT_MASTER_KEY` (32+ bytes cryptographically random)
  - `S3_ENDPOINT`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`
  - Vendor OAuth & AI keys as needed
- **CI Pipeline**: `.github/workflows/backend-ci.yml` executes `prisma validate`, `prisma generate`, `tsc --noEmit`, `tsc`, and `vitest run` on every push/PR touching `lwflow-backend/**`.
