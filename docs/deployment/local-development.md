# Local Development Setup

## Backend (`lwflow-backend/`)

```bash
cd lwflow-backend
cp .env.example .env
npm install
DATABASE_URL="postgresql://lwflow:lwflow@localhost:5432/lwflow" npm run prisma:validate
DATABASE_URL="postgresql://lwflow:lwflow@localhost:5432/lwflow" npm run prisma:generate
npm run typecheck
npm run test
```

Running the API & worker locally in in-memory mode (`STORAGE_BACKEND=memory`):
```bash
npm run start:dev
npm run start:worker
```

Running full external dependencies via Docker Compose:
```bash
docker compose up -d
npx prisma migrate deploy --schema prisma/schema.prisma
npx tsx prisma/seed/seed.ts
```
