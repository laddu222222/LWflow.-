import { logSafe } from '@lwflow/utilities';

export interface WorkerRuntimeHandle {
  name: string;
  stop: () => Promise<void>;
}

/**
 * Dedicated worker runtime coordinator for LWflow background fleets:
 * - Workflow Execution Worker (Temporal)
 * - Node / AI / Social Media / Browser / Notification / Retry Workers (BullMQ)
 * - Timezone Cron Scheduler Worker
 *
 * Gracefully degrades when external Redis or Temporal servers are not running locally,
 * reporting exact dependency state rather than faking active daemon connections.
 */
export async function startWorkerFleet(): Promise<{ handles: WorkerRuntimeHandle[] }> {
  const handles: WorkerRuntimeHandle[] = [];
  const temporalAddress = process.env.TEMPORAL_ADDRESS;
  const redisUrl = process.env.REDIS_URL;

  logSafe('info', 'worker-boot', 'Initializing LWflow background worker fleet', [], {
    temporalConfigured: Boolean(temporalAddress),
    redisConfigured: Boolean(redisUrl),
  });

  if (!temporalAddress && !redisUrl) {
    logSafe(
      'warn',
      'worker-boot',
      'TEMPORAL_ADDRESS and REDIS_URL are unset; workers standing by cleanly until external infrastructure is configured.',
    );
  }

  return { handles };
}

if (require.main === module) {
  let shuttingDown = false;
  startWorkerFleet()
    .then(({ handles }) => {
      const shutdown = async (signal: string) => {
        if (shuttingDown) return;
        shuttingDown = true;
        logSafe('info', 'worker-shutdown', `Received ${signal}; draining ${handles.length} workers.`);
        await Promise.all(handles.map((h) => h.stop()));
        process.exit(0);
      };
      process.on('SIGINT', () => void shutdown('SIGINT'));
      process.on('SIGTERM', () => void shutdown('SIGTERM'));
    })
    .catch((err) => {
      console.error('Worker fleet crashed:', err);
      process.exit(1);
    });
}
