# Node Registry & Development Guide

The Central Node Registry (`lwflow-backend/packages/node-sdk/src/index.ts`) indexes all **40 node categories** (`NODE_CATEGORIES`), exposing metadata via `GET /api/v1/nodes`, `GET /api/v1/nodes/categories`, and single-node execution testing via `POST /api/v1/node-tests`.

## Adding a Verified Node Handler

1. Define a `NodeDescriptor` with unique `type`, semantic `version`, `category` (from `NODE_CATEGORIES`), `inputPorts`, `outputPorts`, `requiresCredential`, `requiredPermissions`, and typed `fields`.
2. Implement an async `handler(ctx)` using `resolveTemplateString`, `validateSafeOutboundUrl` for any external network call, and `redactSecrets` prior to logging or throwing errors.
3. Mark `isTestableHandler: true` only when a verified runtime handler is implemented. Unconnected external categories explicitly declare `isTestableHandler: false` until backed by verified SDK adapters.
