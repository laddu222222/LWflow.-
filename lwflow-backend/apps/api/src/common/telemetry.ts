import { trace, SpanStatusCode, type Span } from '@opentelemetry/api';

export interface TelemetryCounters {
  httpRequestsTotal: number;
  httpErrorsTotal: number;
  executionsStartedTotal: number;
  executionsSucceededTotal: number;
  executionsFailedTotal: number;
  approvalsCreatedTotal: number;
  aiRequestsTotal: number;
  lastUpdatedAt: string;
}

class LwflowTelemetryService {
  private readonly tracer = trace.getTracer('lwflow-backend', '1.0.0');
  private readonly counters: TelemetryCounters = {
    httpRequestsTotal: 0,
    httpErrorsTotal: 0,
    executionsStartedTotal: 0,
    executionsSucceededTotal: 0,
    executionsFailedTotal: 0,
    approvalsCreatedTotal: 0,
    aiRequestsTotal: 0,
    lastUpdatedAt: new Date().toISOString(),
  };

  startSpan<T>(name: string, attributes: Record<string, string | number | boolean>, fn: (span: Span) => T): T {
    return this.tracer.startActiveSpan(name, { attributes }, (span) => {
      try {
        const result = fn(span);
        if (result instanceof Promise) {
          return result
            .then((val) => {
              span.setStatus({ code: SpanStatusCode.OK });
              span.end();
              return val;
            })
            .catch((err) => {
              span.recordException(err instanceof Error ? err : new Error(String(err)));
              span.setStatus({ code: SpanStatusCode.ERROR });
              span.end();
              throw err;
            }) as T;
        }
        span.setStatus({ code: SpanStatusCode.OK });
        span.end();
        return result;
      } catch (err) {
        span.recordException(err instanceof Error ? err : new Error(String(err)));
        span.setStatus({ code: SpanStatusCode.ERROR });
        span.end();
        throw err;
      }
    });
  }

  recordHttpRequest(statusCode: number) {
    this.counters.httpRequestsTotal += 1;
    if (statusCode >= 400) this.counters.httpErrorsTotal += 1;
    this.counters.lastUpdatedAt = new Date().toISOString();
  }

  recordExecutionOutcome(status: string) {
    this.counters.executionsStartedTotal += 1;
    if (status === 'SUCCEEDED') this.counters.executionsSucceededTotal += 1;
    if (status === 'FAILED') this.counters.executionsFailedTotal += 1;
    this.counters.lastUpdatedAt = new Date().toISOString();
  }

  recordApprovalCreated() {
    this.counters.approvalsCreatedTotal += 1;
    this.counters.lastUpdatedAt = new Date().toISOString();
  }

  recordAiRequest() {
    this.counters.aiRequestsTotal += 1;
    this.counters.lastUpdatedAt = new Date().toISOString();
  }

  getSnapshot(): TelemetryCounters {
    return { ...this.counters };
  }

  toPrometheusText(): string {
    const c = this.counters;
    return [
      '# HELP lwflow_http_requests_total Total HTTP requests handled by LWflow API',
      '# TYPE lwflow_http_requests_total counter',
      `lwflow_http_requests_total ${c.httpRequestsTotal}`,
      '# HELP lwflow_http_errors_total Total HTTP 4xx/5xx responses',
      '# TYPE lwflow_http_errors_total counter',
      `lwflow_http_errors_total ${c.httpErrorsTotal}`,
      '# HELP lwflow_executions_started_total Total workflow executions started',
      '# TYPE lwflow_executions_started_total counter',
      `lwflow_executions_started_total ${c.executionsStartedTotal}`,
      '# HELP lwflow_executions_succeeded_total Total workflow executions succeeded',
      '# TYPE lwflow_executions_succeeded_total counter',
      `lwflow_executions_succeeded_total ${c.executionsSucceededTotal}`,
      '# HELP lwflow_executions_failed_total Total workflow executions failed',
      '# TYPE lwflow_executions_failed_total counter',
      `lwflow_executions_failed_total ${c.executionsFailedTotal}`,
      '# HELP lwflow_approvals_created_total Total approval requests created',
      '# TYPE lwflow_approvals_created_total counter',
      `lwflow_approvals_created_total ${c.approvalsCreatedTotal}`,
      '# HELP lwflow_ai_requests_total Total AI gateway requests',
      '# TYPE lwflow_ai_requests_total counter',
      `lwflow_ai_requests_total ${c.aiRequestsTotal}`,
    ].join('\n');
  }
}

export const telemetry = new LwflowTelemetryService();
