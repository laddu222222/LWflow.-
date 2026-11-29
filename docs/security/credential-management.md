# Credential Management & Vault

- **Encryption**: All credentials (`oauth2`, `bearer`, `api_key`, `basic`, `bot_token`, `hmac`) and webhook secrets are encrypted via `AES-256-GCM` with per-secret random 12-byte IVs and 16-byte authentication tags (`iv`, `authTag`, `ciphertext`, `keyVersion`).
- **Domain-Separated Key Derivation**: Vault master keys derive encryption keys per `keyVersion` (`hmac-sha256(masterSecret, "lwflow:vault:" + keyVersion)`), enabling online zero-downtime rotation (`POST /api/v1/credentials/:id/rotate`).
- **Least-Privilege Access**: REST responses return only `maskedHint` (`••••1234`), scopes, provider metadata, and rotation timestamps. Raw secrets are resolved only inside server/worker execution scope via `resolveSecretForWorker()` and scrubbed from logs via `redactSecrets()`.
