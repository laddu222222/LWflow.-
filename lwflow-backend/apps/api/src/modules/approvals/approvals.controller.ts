import { Controller, Get, Post, Body, Param, Query, Req, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import { ApprovalDecisionSchema, ApprovalPolicyCreateSchema } from '@lwflow/shared-schemas';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { ApprovalsService } from './approvals.service';

@ApiTags('Approvals & Governance')
@ApiBearerAuth()
@Controller()
@UseGuards(WorkspaceRbacGuard)
export class ApprovalsController {
  constructor(@Inject(ApprovalsService) private readonly service: ApprovalsService) {}

  @Get('approval-rules')
  @RequirePermissions('approval:read')
  @ApiOperation({ summary: 'List workspace approval policies & rules (Human, Auto, Conditional)' })
  listPolicies(@Req() req: Request & { workspaceId: string }) {
    return this.service.listPolicies(req.workspaceId);
  }

  @Post('approval-rules')
  @RequirePermissions('approval:policy_manage')
  @ApiOperation({ summary: 'Create a versioned approval policy (human, auto, or conditional)' })
  createPolicy(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(ApprovalPolicyCreateSchema)) body: z.infer<typeof ApprovalPolicyCreateSchema>,
  ) {
    return this.service.createPolicy({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Get('approvals')
  @RequirePermissions('approval:read')
  @ApiOperation({ summary: 'List workspace approval requests' })
  listRequests(@Req() req: Request & { workspaceId: string }, @Query('status') status?: string) {
    return this.service.listRequests(req.workspaceId, status);
  }

  @Get('approvals/:requestId')
  @RequirePermissions('approval:read')
  @ApiOperation({ summary: 'Get approval request details, decisions, and full history' })
  getRequest(@Req() req: Request & { workspaceId: string }, @Param('requestId') requestId: string) {
    return this.service.getRequest(req.workspaceId, requestId);
  }

  @Post('approvals/:requestId/decide')
  @RequirePermissions('approval:decide')
  @ApiOperation({ summary: 'Approve, edit-and-approve, reject, or request changes on an approval request' })
  decide(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('requestId') requestId: string,
    @Body(new ZodValidationPipe(ApprovalDecisionSchema)) body: z.infer<typeof ApprovalDecisionSchema>,
  ) {
    return this.service.decideRequest({
      workspaceId: req.workspaceId,
      requestId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('approvals/:requestId/delegate')
  @RequirePermissions('approval:decide')
  @ApiOperation({ summary: 'Delegate approval request to another authorized workspace member' })
  delegate(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('requestId') requestId: string,
    @Body(new ZodValidationPipe(z.object({ delegateUserId: z.string().min(1) }))) body: { delegateUserId: string },
  ) {
    return this.service.delegateRequest(req.workspaceId, requestId, user.userId, body.delegateUserId);
  }
}
