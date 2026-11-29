export interface NotificationJobPayload {
  id: string;
  workspaceId: string;
  userId: string;
  channel: 'in_app' | 'push' | 'email';
  severity: 'info' | 'warning' | 'error' | 'critical';
  title: string;
  message: string;
  dedupeKey?: string | null;
  preferences: {
    inAppEnabled: boolean;
    pushEnabled: boolean;
    emailEnabled: boolean;
    approvalsOnly: boolean;
    failuresOnly: boolean;
  };
}

export function dispatchNotificationJob(
  job: NotificationJobPayload,
  seenDedupeKeys: Set<string>,
): { delivered: boolean; reason: string } {
  if (job.dedupeKey && seenDedupeKeys.has(job.dedupeKey)) {
    return { delivered: false, reason: 'duplicate_suppressed' };
  }

  if (job.channel === 'in_app' && !job.preferences.inAppEnabled) {
    return { delivered: false, reason: 'channel_disabled_by_user' };
  }
  if (job.channel === 'push' && !job.preferences.pushEnabled) {
    return { delivered: false, reason: 'channel_disabled_by_user' };
  }
  if (job.channel === 'email' && !job.preferences.emailEnabled) {
    return { delivered: false, reason: 'channel_disabled_by_user' };
  }
  if (job.preferences.failuresOnly && job.severity !== 'error' && job.severity !== 'critical') {
    return { delivered: false, reason: 'filtered_by_failures_only_preference' };
  }

  if (job.dedupeKey) seenDedupeKeys.add(job.dedupeKey);
  return { delivered: true, reason: `dispatched_${job.channel}` };
}
