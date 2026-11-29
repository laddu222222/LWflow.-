import crypto from 'node:crypto';
import type { ErrorCategory, ErrorCode } from '@lwflow/shared-types';
import { redactSecrets } from '@lwflow/security';

export function createId(prefix: string): string {
  return `${prefix}_${crypto.randomUUID().replace(/-/g, '').slice(0, 16)}`;
}

export function sha256Hex(value: unknown): string {
  const raw = typeof value === 'string' ? value : JSON.stringify(value);
  return crypto.createHash('sha256').update(raw, 'utf8').digest('hex');
}

export function slugify(input: string, fallback = 'workspace'): string {
  const base = input
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 48);
  return `${base || fallback}-${crypto.randomBytes(3).toString('hex')}`;
}

export class AppError extends Error {
  constructor(
    public readonly statusCode: number,
    public readonly code: ErrorCode,
    public readonly category: ErrorCategory,
    message: string,
    public readonly details?: unknown,
  ) {
    super(message);
    this.name = 'AppError';
  }
}

export function classifyErrorCategory(err: unknown): {
  code: ErrorCode;
  category: ErrorCategory;
  statusCode: number;
  message: string;
} {
  if (err instanceof AppError) {
    return {
      code: err.code,
      category: err.category,
      statusCode: err.statusCode,
      message: err.message,
    };
  }
  const msg = err instanceof Error ? err.message : String(err);
  const lower = msg.toLowerCase();
  if (lower.includes('timeout') || lower.includes('timed out') || lower.includes('aborted')) {
    return { code: 'TIMEOUT_ERROR', category: 'timeout', statusCode: 504, message: msg };
  }
  if (lower.includes('rate limit') || lower.includes('429')) {
    return { code: 'RATE_LIMITED', category: 'rate_limit', statusCode: 429, message: msg };
  }
  if (lower.includes('ssrf') || lower.includes('blocked')) {
    return { code: 'SSRF_BLOCKED', category: 'connections', statusCode: 403, message: msg };
  }
  if (lower.includes('unauthorized') || lower.includes('token')) {
    return { code: 'UNAUTHORIZED', category: 'authentication', statusCode: 401, message: msg };
  }
  if (lower.includes('permission') || lower.includes('forbidden')) {
    return { code: 'FORBIDDEN', category: 'permission', statusCode: 403, message: msg };
  }
  return { code: 'INTERNAL_ERROR', category: 'server_failure', statusCode: 500, message: msg };
}

export function logSafe(
  level: 'info' | 'warn' | 'error',
  scope: string,
  message: string,
  knownSecrets: string[] = [],
  meta?: Record<string, unknown>,
): void {
  const line = JSON.stringify({
    ts: new Date().toISOString(),
    level,
    scope,
    message: redactSecrets(message, knownSecrets),
    ...(meta ? { meta: JSON.parse(redactSecrets(JSON.stringify(meta), knownSecrets)) } : {}),
  });
  if (level === 'error') {
    console.error(line);
  } else {
    console.log(line);
  }
}
