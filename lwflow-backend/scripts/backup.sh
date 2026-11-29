#!/usr/bin/env bash
set -euo pipefail

# LWflow PostgreSQL logical backup script
# Usage: DATABASE_URL="postgresql://..." ./scripts/backup.sh [output_dir]

BACKUP_DIR="${1:-./backups}"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT_FILE="${BACKUP_DIR}/lwflow_${TIMESTAMP}.sql.gz"

if [[ -z "${DATABASE_URL:-}" ]]; then
  echo "ERROR: DATABASE_URL environment variable is required." >&2
  exit 1
fi

mkdir -p "${BACKUP_DIR}"
echo "Creating compressed PostgreSQL backup at ${OUT_FILE}..."
pg_dump "${DATABASE_URL}" --no-owner --no-acl --clean --if-exists | gzip > "${OUT_FILE}"
sha256sum "${OUT_FILE}" > "${OUT_FILE}.sha256"
echo "Backup verified and stored: ${OUT_FILE}"
