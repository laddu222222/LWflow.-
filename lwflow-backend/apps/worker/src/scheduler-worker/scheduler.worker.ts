import { parseExpression } from 'cron-parser';

export type MisfirePolicy = 'skip' | 'run_once';

export interface DueScheduleInput {
  id: string;
  workspaceId: string;
  workflowId: string;
  cronExpression?: string | null;
  runAt?: Date | null;
  timezone: string;
  misfirePolicy: MisfirePolicy;
  enabled: boolean;
  nextRunAt: Date | null;
  lastRunAt: Date | null;
}

export interface ScheduleEvaluation {
  scheduleId: string;
  shouldTrigger: boolean;
  reason: 'due' | 'misfire_run_once' | 'misfire_skipped' | 'not_due' | 'disabled' | 'already_dispatched';
  dispatchKey: string | null;
  nextRunAt: Date | null;
}

export function computeNextRunAt(cronExpression: string | null | undefined, timezone: string, fromDate = new Date()): Date | null {
  if (!cronExpression) return null;
  const interval = parseExpression(cronExpression, {
    currentDate: fromDate,
    tz: timezone || 'UTC',
  });
  return interval.next().toDate();
}

export function evaluateScheduleDue(
  schedule: DueScheduleInput,
  now = new Date(),
  graceWindowMs = 60_000,
): ScheduleEvaluation {
  if (!schedule.enabled) {
    return { scheduleId: schedule.id, shouldTrigger: false, reason: 'disabled', dispatchKey: null, nextRunAt: schedule.nextRunAt };
  }

  const targetTime = schedule.nextRunAt ?? schedule.runAt;
  if (!targetTime) {
    return { scheduleId: schedule.id, shouldTrigger: false, reason: 'not_due', dispatchKey: null, nextRunAt: null };
  }

  if (targetTime.getTime() > now.getTime()) {
    return {
      scheduleId: schedule.id,
      shouldTrigger: false,
      reason: 'not_due',
      dispatchKey: null,
      nextRunAt: targetTime,
    };
  }

  // Prevent duplicate execution for same scheduled slot
  if (schedule.lastRunAt && schedule.lastRunAt.getTime() >= targetTime.getTime()) {
    const nextRunAt = computeNextRunAt(schedule.cronExpression, schedule.timezone, now);
    return {
      scheduleId: schedule.id,
      shouldTrigger: false,
      reason: 'already_dispatched',
      dispatchKey: null,
      nextRunAt,
    };
  }

  const latenessMs = now.getTime() - targetTime.getTime();
  const nextRunAt = computeNextRunAt(schedule.cronExpression, schedule.timezone, now);
  const dispatchKey = `${schedule.id}:${targetTime.toISOString()}`;

  if (latenessMs > graceWindowMs && schedule.misfirePolicy === 'skip') {
    return {
      scheduleId: schedule.id,
      shouldTrigger: false,
      reason: 'misfire_skipped',
      dispatchKey: null,
      nextRunAt,
    };
  }

  return {
    scheduleId: schedule.id,
    shouldTrigger: true,
    reason: latenessMs > graceWindowMs ? 'misfire_run_once' : 'due',
    dispatchKey,
    nextRunAt,
  };
}
