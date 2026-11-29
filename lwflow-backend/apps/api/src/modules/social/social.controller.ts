import { Controller, Get, Post, Body, Query, Req, UseGuards, Inject } from '@nestjs/common';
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

  @Get('comments')
  @RequirePermissions('social:insights')
  @ApiOperation({ summary: 'Inspect comment API capabilities for connected social account' })
  comments(@Req() req: Request & { workspaceId: string }, @Query('accountId') accountId: string) {
    return this.service.getCommentsMetadata(req.workspaceId, accountId);
  }

  @Get('insights')
  @RequirePermissions('social:insights')
  @ApiOperation({ summary: 'Get social publishing analytics across workspace platforms' })
  insights(@Req() req: Request & { workspaceId: string }) {
    return this.service.getInsightsSummary(req.workspaceId);
  }
}
