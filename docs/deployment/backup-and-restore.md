# Backup & Restore Runbook

Scripts live in `lwflow-backend/scripts/`:

## Backup

```bash
DATABASE_URL="postgresql://user:pass@host:5432/lwflow" ./lwflow-backend/scripts/backup.sh ./backups
```
Produces a gzipped logical SQL dump plus a `.sha256` integrity checksum file.

## Verified Restore

```bash
DATABASE_URL="postgresql://user:pass@host:5432/lwflow" ./lwflow-backend/scripts/restore.sh ./backups/lwflow_<timestamp>.sql.gz
```
Verifies the SHA-256 digest before restoring cleanly with `ON_ERROR_STOP=1`. Retain `CREDENTIAL_VAULT_MASTER_KEY` versions in your KMS alongside backups so encrypted Credential Vault envelopes remain decryptable after restore.
