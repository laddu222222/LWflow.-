import {
  Injectable,
  NestInterceptor,
  ExecutionContext,
  CallHandler,
  ExceptionFilter,
  Catch,
  ArgumentsHost,
  HttpException,
  PipeTransform,
  BadRequestException,
} from '@nestjs/common';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import type { Request, Response } from 'express';
import type { ZodSchema } from 'zod';
import { classifyErrorCategory, createId } from '@lwflow/utilities';
import { redactSecrets } from '@lwflow/security';
import { telemetry } from './telemetry';

@Injectable()
export class EnvelopeInterceptor implements NestInterceptor {
  intercept(context: ExecutionContext, next: CallHandler): Observable<unknown> {
    const req = context.switchToHttp().getRequest<Request>();
    const requestId = (req.headers['x-request-id'] as string) || createId('req');
    return telemetry.startSpan(
      `http.${req.method}.${req.route?.path ?? req.path}`,
      { 'http.method': req.method, 'http.route': String(req.path ?? ''), 'lwflow.request_id': requestId },
      () =>
        next.handle().pipe(
          map((data) => {
            telemetry.recordHttpRequest(200);
            if (data && typeof data === 'object' && 'success' in (data as Record<string, unknown>)) {
              return data;
            }
            return {
              success: true,
              data,
              meta: {
                requestId,
                timestamp: new Date().toISOString(),
              },
            };
          }),
        ),
    );
  }
}

@Catch()
export class GlobalExceptionFilter implements ExceptionFilter {
  catch(exception: unknown, host: ArgumentsHost): void {
    const ctx = host.switchToHttp();
    const res = ctx.getResponse<Response>();
    const req = ctx.getRequest<Request>();
    const requestId = (req.headers['x-request-id'] as string) || createId('req');

    if (exception instanceof HttpException) {
      const status = exception.getStatus();
      telemetry.recordHttpRequest(status);
      const resp = exception.getResponse();
      const rawMsg =
        typeof resp === 'string'
          ? resp
          : typeof resp === 'object' && resp && 'message' in resp
            ? String((resp as { message: unknown }).message)
            : exception.message;
      const details = typeof resp === 'object' && resp && 'details' in resp ? (resp as { details: unknown }).details : undefined;
      res.status(status).json({
        success: false,
        error: {
          code: status === 401 ? 'UNAUTHORIZED' : status === 403 ? 'FORBIDDEN' : status === 404 ? 'NOT_FOUND' : status === 429 ? 'RATE_LIMITED' : 'VALIDATION_ERROR',
          message: redactSecrets(rawMsg),
          category: status === 401 ? 'authentication' : status === 403 ? 'permission' : status === 429 ? 'rate_limit' : 'invalid_data',
          ...(details ? { details } : {}),
          requestId,
        },
      });
      return;
    }

    const mapped = classifyErrorCategory(exception);
    telemetry.recordHttpRequest(mapped.statusCode);
    res.status(mapped.statusCode).json({
      success: false,
      error: {
        code: mapped.code,
        message: redactSecrets(mapped.message),
        category: mapped.category,
        requestId,
      },
    });
  }
}

export class ZodValidationPipe<T> implements PipeTransform {
  constructor(private readonly schema: ZodSchema<T>) {}

  transform(value: unknown): T {
    const result = this.schema.safeParse(value);
    if (!result.success) {
      throw new BadRequestException({
        message: 'Request validation failed.',
        details: result.error.issues.map((i) => ({ path: i.path.join('.'), message: i.message })),
      });
    }
    return result.data;
  }
}
