import { Controller, Get, Post, Body, Param, Query, Req, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import { SocialPublishSchema } from '@lwflow/shared-schemas';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { SocialService } from './social.service';

@ApiTags('Social Media Integration & Publishing')
@ApiBearerAuth()
@Controller('social')
@UseGuards(WorkspaceRbacGuard)
export class SocialController {
  constructor(@Inject(SocialService) private readonly service: SocialService) {}

  @Get('accounts')
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'List connected social accounts and supported capabilities' })
  accounts(@Req() req: Request & { workspaceId: string }) {
    return this.service.listSocialAccounts(req.workspaceId);
  }

  @Get('publishing')
  @RequirePermissions('social:insights')
  @ApiOperation({ summary: 'List scheduled/published social posts' })
  listPublishing(@Req() req: Request & { workspaceId: string }, @Query('platform') platform?: string) {
    return this.service.listPosts(req.workspaceId, platform);
  }

  @Post('publishing')
  @RequirePermissions('social:publish')
  @ApiOperation({ summary: 'Validate & queue social post with idempotency key and optional approval gate' })
  publish(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(SocialPublishSchema)) body: z.infer<typeof SocialPublishSchema>,
  ) {
    return this.service.publishPost({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('publishing/:postId/dispatch')
  @RequirePermissions('social:publish')
  @ApiOperation({ summary: 'Dispatch an approved/scheduled social post to the connected official platform API' })
  dispatch(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('postId') postId: string,
  ) {
    return this.service.dispatchPost(req.workspaceId, postId, user.userId);
  }

  @Post('publishing/:postId/cancel')
  @RequirePermissions('social:publish')
  @ApiOperation({ summary: 'Cancel a draft, scheduled, or waiting-approval social post' })
  cancelPost(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('postId') postId: string,
  ) {
    return this.service.cancelPost(req.workspaceId, postId, user.userId);
  }

  @Get('comments')
  @RequirePermissions('social:insights')
  @ApiOperation({ summary: 'Inspect comment API capabilities for connected social account' })
  comments(@Req() req: Request & { workspaceId: string }, @Query('accountId') accountId: string) {
    return this.service.getCommentsMetadata(req.workspaceId, accountId);
  }

  @Post('comments/reply')
  @RequirePermissions('social:publish')
  @ApiOperation({ summary: 'Reply to a comment on a connected social post/video via official provider endpoint' })
  replyComment(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          connectedAccountId: z.string().min(1),
          targetCommentId: z.string().min(1),
          replyText: z.string().min(1).max(2000),
          approvalPolicyId: z.string().optional(),
        }),
      ),
    )
    body: { connectedAccountId: string; targetCommentId: string; replyText: string; approvalPolicyId?: string },
  ) {
    return this.service.replyComment({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Get('insights')
  @RequirePermissions('social:insights')
  @ApiOperation({ summary: 'Get social publishing analytics across workspace platforms' })
  insights(@Req() req: Request & { workspaceId: string }) {
    return this.service.getInsightsSummary(req.workspaceId);
  }
}

