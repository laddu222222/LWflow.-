# Database Migrations & Seeding

- **Initial Migration**: `lwflow-backend/prisma/migrations/0001_init/migration.sql` paired with `migration_lock.toml` (`postgresql`).
- **Schema Validation**:
  ```bash
  DATABASE_URL="postgresql://lwflow:lwflow@localhost:5432/lwflow" npm run prisma:validate
  ```
- **Applying Migrations**:
  ```bash
  npx prisma migrate deploy --schema prisma/schema.prisma
  ```
- **Idempotent Seed (`lwflow-backend/prisma/seed/seed.ts`)**:
  Populates all 29 system `Permission` rows, `IntegrationProvider` + `IntegrationDefinition` + `ProviderCapability` catalog entries, and global `AIProvider` + `AIModel` catalog defaults using upserts (`npx tsx prisma/seed/seed.ts`).
