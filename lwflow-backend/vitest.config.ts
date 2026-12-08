import { defineConfig } from 'vitest/config';
import path from 'node:path';

export default defineConfig({
  test: {
    globals: true,
    environment: 'node',
    include: ['test/**/*.spec.ts', 'test/**/*.test.ts'],
    testTimeout: 15000,
  },
  resolve: {
    alias: {
      '@lwflow/agent-skills': path.resolve(__dirname, 'packages/agent-skills/src/index.ts'),
      '@lwflow/shared-types': path.resolve(__dirname, 'packages/shared-types/src/index.ts'),
      '@lwflow/shared-schemas': path.resolve(__dirname, 'packages/shared-schemas/src/index.ts'),
      '@lwflow/workflow-schema': path.resolve(__dirname, 'packages/workflow-schema/src/index.ts'),
      '@lwflow/node-sdk': path.resolve(__dirname, 'packages/node-sdk/src/index.ts'),
      '@lwflow/integration-sdk': path.resolve(__dirname, 'packages/integration-sdk/src/index.ts'),
      '@lwflow/execution-engine': path.resolve(__dirname, 'packages/execution-engine/src/index.ts'),
      '@lwflow/provider-adapters': path.resolve(__dirname, 'packages/provider-adapters/src/index.ts'),
      '@lwflow/security': path.resolve(__dirname, 'packages/security/src/index.ts'),
      '@lwflow/utilities': path.resolve(__dirname, 'packages/utilities/src/index.ts'),
    },
  },
});
