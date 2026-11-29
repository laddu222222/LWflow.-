import { Controller, Get, Post, Body, Param, Query, Req, UseGuards, Sse, Inject, type MessageEvent } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { interval, map, startWith, takeWhile, type Observable } from 'rxjs';
import { z } from 'zod';
import { ExecuteWorkflowSchema } from '@lwflow/shared-schemas';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { ExecutionsService } from './executions.service';

@ApiTags('Executions, Monitoring & Recovery')
@ApiBearerAuth()
@Controller()
@UseGuards(WorkspaceRbacGuard)
export class ExecutionsController {
  constructor(@Inject(ExecutionsService) private readonly service: ExecutionsService) {}

  @Get('executions')
  @RequirePermissions('execution:read')
  @ApiOperation({ summary: 'List workflow executions' })
  list(
    @Req() req: Request & { workspaceId: string },
    @Query('status') status?: string,
    @Query('workflowId') workflowId?: string,
    @Query('page') page?: string,
    @Query('pageSize') pageSize?: string,
  ) {
    return this.service.listExecutions(
      req.workspaceId,
      status,
      workflowId,
      page ? Number(page) : undefined,
      pageSize ? Number(pageSize) : undefined,
    );
  }

  @Get('executions/:executionId')
  @RequirePermissions('execution:read')
  @ApiOperation({ summary: 'Get execution step trace, outputs, and errors' })
  get(@Req() req: Request & { workspaceId: string }, @Param('executionId') executionId: string) {
    return this.service.getExecution(req.workspaceId, executionId);
  }

  @Sse('executions/:executionId/events')
  @RequirePermissions('execution:read')
  @ApiOperation({ summary: 'Stream real-time execution state updates via Server-Sent Events (SSE)' })
  streamEvents(
    @Req() req: Request & { workspaceId: string },
    @Param('executionId') executionId: string,
  ): Observable<MessageEvent> {
    return interval(1000).pipe(
      startWith(0),
      map(() => {
        const snapshot = this.service.getExecution(req.workspaceId, executionId);
        return {
          type: 'execution.update',
          data: {
            executionId: snapshot.id,
            status: snapshot.status,
            stepCount: snapshot.steps.length,
            pausedAtNodeKey: snapshot.pausedAtNodeKey,
            durationMs: snapshot.durationMs,
          },
        } satisfies MessageEvent;
      }),
      takeWhile(
        (evt) => {
          const st = (evt.data as { status: string }).status;
          return st === 'PENDING' || st === 'RUNNING' || st === 'WAITING_APPROVAL' || st === 'RETRYING';
        },
        true,
      ),
    );
  }

  @Get('execution-logs/:executionId')
  @RequirePermissions('execution:read')
  @ApiOperation({ summary: 'Get secret-redacted logs for an execution' })
  logs(@Req() req: Request & { workspaceId: string }, @Param('executionId') executionId: string) {
    return this.service.getExecutionLogs(req.workspaceId, executionId);
  }

  @Post('executions/workflows/:workflowId/start')
  @RequirePermissions('workflow:execute')
  @ApiOperation({ summary: 'Start workflow execution (uses immutable active workflow snapshot)' })
  start(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
    @Body(new ZodValidationPipe(ExecuteWorkflowSchema)) body: z.infer<typeof ExecuteWorkflowSchema>,
  ) {
    return this.service.startExecution({
      workspaceId: req.workspaceId,
      workflowId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('executions/:executionId/cancel')
  @RequirePermissions('execution:cancel')
  @ApiOperation({ summary: 'Cancel a running or waiting execution' })
  cancel(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('executionId') executionId: string,
  ) {
    return this.service.cancelExecution(req.workspaceId, executionId, user.userId);
  }

  @Get('executions/:executionId/diagnose')
  @RequirePermissions('execution:read')
  @ApiOperation({ summary: 'Diagnose execution failure and recommend AI/manual fix options' })
  diagnose(@Req() req: Request & { workspaceId: string }, @Param('executionId') executionId: string) {
    return this.service.diagnoseFailure(req.workspaceId, executionId);
  }

  @Post('executions/:executionId/recover')
  @RequirePermissions('execution:recover')
  @ApiOperation({ summary: 'Recover failed execution via Fix Automatically with AI or Fix Manually' })
  recover(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('executionId') executionId: string,
    @Body(
      new ZodValidationPipe(
        z.object({
          mode: z.enum(['fix_automatically_with_ai', 'fix_manually']),
          manualPatch: z.record(z.unknown()).optional(),
        }),
      ),
    )
    body: { mode: 'fix_automatically_with_ai' | 'fix_manually'; manualPatch?: Record<string, unknown> },
  ) {
    return this.service.recoverExecution(req.workspaceId, executionId, user.userId, body.mode, body.manualPatch);
  }
}
