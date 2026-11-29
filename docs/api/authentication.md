# Authentication & Sessions API

- `POST /api/v1/auth/register` — Registers a user with `scrypt` hashed password, creates initial workspace with default RBAC roles, and issues access + refresh tokens.
- `POST /api/v1/auth/login` — Authenticates email + password (+ optional TOTP `mfaCode`); locks account for 15 minutes after 5 consecutive failures.
- `POST /api/v1/auth/refresh` — Rotates opaque refresh token (`SHA-256` stored hash). Reusing a rotated token revokes the entire `familyId` session chain immediately (`401`).
- `POST /api/v1/auth/logout` — Revokes active session.
- `POST /api/v1/auth/mfa/setup` & `POST /api/v1/auth/mfa/enable` — Sets up and verifies RFC 6238 TOTP secrets (encrypted in vault key ring).
- `POST /api/v1/auth/password-reset/request` & `POST /api/v1/auth/password-reset/confirm` — Single-use verification tokens for password resets.
- `GET /api/v1/users/me`, `POST /api/v1/users/me/deactivate`, `GET /api/v1/sessions`, `DELETE /api/v1/sessions/:sessionId` — Profile & multi-device session revocation.
