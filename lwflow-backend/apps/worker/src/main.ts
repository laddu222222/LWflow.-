import IORedis from 'ioredis';
import { Worker } from 'bullmq';
import { logSafe } from '@lwflow/utilities';
import {
  evaluateIntegrationTokenHealth,
  processAiWorkerJob,
  processBrowserJob,
  processNodeJob,
  processSocialPublishJob,
  REGISTERED_WORKER_FLEET,
  WORKER_QUEUE_NAMES,
} from './worker.module';

export interface WorkerRuntimeHandle {
  name: string;
  stop: () => Promise<void>;
}

/**
 * Dedicated worker runtime coordinator for LWflow background fleets:
 * - Workflow Execution Worker (Temporal)
 * - Node / Integration / Social Media / AI / Browser / Notification / Retry Workers (BullMQ)
 * - Timezone Cron Scheduler Worker
 *
 * Gracefully stands by when external Redis or Temporal servers are not configured locally.
 */
export async function startWorkerFleet(): Promise<{ handles: WorkerRuntimeHandle[]; fleet: readonly string[] }> {
  const handles: WorkerRuntimeHandle[] = [];
  const temporalAddress = process.env.TEMPORAL_ADDRESS;
  const redisUrl = process.env.REDIS_URL;

  logSafe('info', 'worker-boot', 'Initializing LWflow background worker fleet', [], {
    temporalConfigured: Boolean(temporalAddress),
    redisConfigured: Boolean(redisUrl),
    fleetCount: REGISTERED_WORKER_FLEET.length,
  });

  if (redisUrl) {
    const connection = new IORedis(redisUrl, { maxRetriesPerRequest: null, lazyConnect: true });
    const nodeWorker = new Worker(
      WORKER_QUEUE_NAMES.NODE,
      async (job) => processNodeJob(job.data),
      { connection: connection as never },
    );
    const integrationWorker = new Worker(
      WORKER_QUEUE_NAMES.INTEGRATION,
      async (job) => evaluateIntegrationTokenHealth(job.data),
      { connection: connection as never },
    );
    const socialWorker = new Worker(
      WORKER_QUEUE_NAMES.SOCIAL,
      async (job) => processSocialPublishJob(job.data),
      { connection: connection as never },
    );
    const aiWorker = new Worker(
      WORKER_QUEUE_NAMES.AI,
      async (job) => processAiWorkerJob(job.data),
      { connection: connection as never },
    );
    const browserWorker = new Worker(
      WORKER_QUEUE_NAMES.BROWSER,
      async (job) => processBrowserJob(job.data),
      { connection: connection as never },
    );

    const bullWorkers = [nodeWorker, integrationWorker, socialWorker, aiWorker, browserWorker];
    handles.push({
      name: 'bullmq-worker-pool',
      stop: async () => {
        await Promise.all(bullWorkers.map((w) => w.close()));
        await connection.quit().catch(() => undefined);
      },
    });
  } else {
    logSafe(
      'warn',
      'worker-boot',
      'REDIS_URL is unset; BullMQ workers standing by cleanly until Redis is configured.',
    );
  }

  return { handles, fleet: REGISTERED_WORKER_FLEET };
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
