export interface IntegrationHealthJob {
  workspaceId: string;
  connectedAccountId: string;
  providerKey: string;
  expiresAtIso?: string | null;
  hasCredential: boolean;
}

export interface IntegrationHealthResult {
  connectedAccountId: string;
  providerKey: string;
  status: 'connected' | 'expiring' | 'expired' | 'error';
  refreshRecommended: boolean;
  checkedAt: string;
}

export function evaluateIntegrationTokenHealth(
  job: IntegrationHealthJob,
  now = new Date(),
): IntegrationHealthResult {
  const checkedAt = now.toISOString();
  if (!job.hasCredential) {
    return {
      connectedAccountId: job.connectedAccountId,
      providerKey: job.providerKey,
      status: 'error',
      refreshRecommended: false,
      checkedAt,
    };
  }

  if (job.expiresAtIso) {
    const exp = new Date(job.expiresAtIso).getTime();
    if (Number.isFinite(exp)) {
      if (exp <= now.getTime()) {
        return {
          connectedAccountId: job.connectedAccountId,
          providerKey: job.providerKey,
          status: 'expired',
          refreshRecommended: true,
          checkedAt,
        };
      }
      if (exp - now.getTime() < 24 * 3600 * 1000) {
        return {
          connectedAccountId: job.connectedAccountId,
          providerKey: job.providerKey,
          status: 'expiring',
          refreshRecommended: true,
          checkedAt,
        };
      }
    }
  }

  return {
    connectedAccountId: job.connectedAccountId,
    providerKey: job.providerKey,
    status: 'connected',
    refreshRecommended: false,
    checkedAt,
  };
}
