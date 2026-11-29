# OAuth 2.0 & Credential Setup Guide

1. **Server Environment Configuration**:
   Populate vendor client credentials (`<PROVIDER>_CLIENT_ID`, `<PROVIDER>_CLIENT_SECRET`) in `lwflow-backend/.env` or your production secret manager.
2. **Start Authorization Flow**:
   Call `POST /api/v1/integrations/oauth/authorize` with `{ providerKey, redirectUri }`. Redirect the client to `authorizationUrl`.
3. **Complete Callback Exchange**:
   Call `POST /api/v1/integrations/oauth/callback` with `{ state, code, accountLabel }`. LWflow verifies single-use `state`, encrypts the token in the Credential Vault, and creates the `ConnectedAccount`.
4. **Connection Health Check**:
   Call `POST /api/v1/integrations/:accountId/test` to verify token integrity and rate-limit configuration.
