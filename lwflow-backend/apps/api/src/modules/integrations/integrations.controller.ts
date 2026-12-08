import { Controller, Get, Post, Delete, Body, Param, Query, Req, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, Public, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { IntegrationsService } from './integrations.service';

@ApiTags('Integrations & OAuth')
@ApiBearerAuth()
@Controller('integrations')
@UseGuards(WorkspaceRbacGuard)
export class IntegrationsController {
  constructor(@Inject(IntegrationsService) private readonly service: IntegrationsService) {}

  @Public()
  @Get('providers')
  @ApiOperation({ summary: 'List integration providers and capability statuses' })
  listProviders(@Query('category') category?: string) {
    return this.service.listProviders(category);
  }

  @Public()
  @Get('providers/:providerKey')
  @ApiOperation({ summary: 'Get provider definition, schemas, and capability matrix' })
  getProvider(@Param('providerKey') providerKey: string) {
    return this.service.getProvider(providerKey);
  }

  @Get()
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'List connected accounts in active workspace' })
  listConnected(@Req() req: Request & { workspaceId: string }, @Query('category') category?: string) {
    return this.service.listConnectedAccounts(req.workspaceId, category);
  }

  @Post('connect')
  @RequirePermissions('integration:connect')
  @ApiOperation({ summary: 'Connect an integration account and encrypt its credential in vault' })
  connect(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.string().min(1),
          accountLabel: z.string().min(1).max(120),
          accountType: z.string().optional(),
          authType: z.enum(['bearer', 'api_key', 'basic', 'bot_token', 'hmac', 'oauth2']),
          rawSecret: z.string().min(1).max(8192),
          scopes: z.array(z.string()).default([]),
          externalAccountId: z.string().optional(),
        }),
      ),
    )
    body: {
      providerKey: string;
      accountLabel: string;
      accountType?: string;
      authType: 'bearer' | 'api_key' | 'basic' | 'bot_token' | 'hmac' | 'oauth2';
      rawSecret: string;
      scopes: string[];
      externalAccountId?: string;
    },
  ) {
    return this.service.connectDirectCredentialAccount({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('oauth/authorize')
  @RequirePermissions('integration:connect')
  @ApiOperation({ summary: 'Generate OAuth 2.0 authorization URL with PKCE & CSRF state' })
  startOAuth(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.string().min(1),
          redirectUri: z.string().url(),
          scopes: z.array(z.string()).optional(),
        }),
      ),
    )
    body: { providerKey: string; redirectUri: string; scopes?: string[] },
  ) {
    return this.service.startOAuthAuthorization({
      workspaceId: req.workspaceId,
      userId: user.userId,
      ...body,
    });
  }

  @Public()
  @Post('oauth/callback')
  @ApiOperation({ summary: 'Handle OAuth 2.0 callback validating single-use state' })
  oauthCallback(
    @Body(
      new ZodValidationPipe(
        z.object({
          state: z.string().min(10),
          code: z.string().min(1),
          accountLabel: z.string().optional(),
        }),
      ),
    )
    body: { state: string; code: string; accountLabel?: string },
  ) {
    return this.service.completeOAuthCallback(body);
  }

  @Post(':accountId/test')
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'Verify connected account health and vault binding' })
  testAccount(@Req() req: Request & { workspaceId: string }, @Param('accountId') accountId: string) {
    return this.service.testAccountConnection(req.workspaceId, accountId);
  }

  @Delete(':accountId')
  @RequirePermissions('integration:disconnect')
  @ApiOperation({ summary: 'Disconnect account and purge associated credential' })
  disconnect(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('accountId') accountId: string,
  ) {
    return this.service.disconnectAccount(req.workspaceId, accountId, user.userId);
  }

  @Post('mentions/resolve')
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'Parse, resolve, and validate @ plugin and @ action mentions against workspace state' })
  resolveMentions(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          text: z.string().min(1).max(24000),
        }),
      ),
    )
    body: { text: string },
  ) {
    return this.service.resolveMentions(req.workspaceId, body.text);
  }

  @Get('actions')
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'List registered plugin actions with input schemas, required scopes, and connection status' })
  listActions(@Req() req: Request & { workspaceId: string }, @Query('providerKey') providerKey?: string) {
    return this.service.listRegisteredActions(req.workspaceId, providerKey);
  }


  @Post('actions/execute-read')
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'Execute a strictly allowlisted read-only App Plugin action for AI Chat' })
  executeAiChatReadAction(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.string().min(1).max(80),
          actionKey: z.string().min(1).max(80),
          params: z.record(z.unknown()).optional(),
        }),
      ),
    )
    body: { providerKey: string; actionKey: string; params?: Record<string, unknown> },
  ) {
    return this.service.executeAiChatReadAction({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('actions/validate')
  @RequirePermissions('integration:read')
  @ApiOperation({ summary: 'Validate action configuration, connection, and required scopes prior to workflow run' })
  validateAction(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.string().min(1),
          actionKey: z.string().min(1),
          params: z.record(z.unknown()).optional(),
        }),
      ),
    )
    body: { providerKey: string; actionKey: string; params?: Record<string, unknown> },
  ) {
    return this.service.validateActionExecution(req.workspaceId, body);
  }
}
