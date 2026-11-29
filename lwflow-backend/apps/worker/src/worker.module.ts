export const WORKER_QUEUE_NAMES = {
  NODE: 'lwflow-node-jobs',
  INTEGRATION: 'lwflow-integration-jobs',
  SOCIAL: 'lwflow-social-jobs',
  AI: 'lwflow-ai-jobs',
  BROWSER: 'lwflow-browser-jobs',
  NOTIFICATION: 'lwflow-notification-jobs',
  RETRY: 'lwflow-retry-jobs',
} as const;

export const REGISTERED_WORKER_FLEET = [
  'workflow-worker',
  'node-worker',
  'integration-worker',
  'social-media-worker',
  'ai-worker',
  'browser-worker',
  'scheduler-worker',
  'retry-worker',
  'notification-worker',
] as const;

export * from './node-worker/node.worker';
export * from './integration-worker/integration.worker';
export * from './social-media-worker/social-media.worker';
export * from './ai-worker/ai.worker';
export * from './browser-worker/browser.worker';
export * from './notification-worker/notification.worker';
export * from './scheduler-worker/scheduler.worker';
export * from './retry-worker/retry.policy';
export * from './workflow-worker/temporal-activities';
export * from './workflow-worker/temporal-workflows';
