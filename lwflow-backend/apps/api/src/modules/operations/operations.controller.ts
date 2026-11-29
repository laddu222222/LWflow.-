import {
  Controller,
  Get,
  Post,
  Patch,
  Put,
  Delete,
  Body,
  Param,
  Query,
  Headers,
  Req,
  UseGuards,
  Inject,
} from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import {
  BrowserTaskSchema,
  ScheduleCreateSchema,
  WebhookCreateSchema,
} from '@lwflow/shared-schemas';
import { ZodValidationPipe } from '../../common/http.common';
import { telemetry } from '../../common/telemetry';
import { CurrentUser, Public, RateLimit, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { OperationsService } from './operations.service';

@ApiTags('Schedules & Triggers')
@ApiBearerAuth()
@Controller('schedules')
@UseGuards(WorkspaceRbacGuard)
export class SchedulesController {
  constructor(@Inject(OperationsService) private readonly service: OperationsService) {}

  @Get()
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'List workspace cron and one-time schedules' })
  list(@Req() req: Request & { workspaceId: string }) {
    return this.service.listSchedules(req.workspaceId);
  }

  @Post()
  @RequirePermissions('schedule:manage')
  @ApiOperation({ summary: 'Create timezone-aware schedule with nextRunAt computation' })
  create(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(ScheduleCreateSchema)) body: z.infer<typeof ScheduleCreateSchema>,
  ) {
    return this.service.createSchedule({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }
}

@ApiTags('Webhooks')
@Controller('webhooks')
@UseGuards(WorkspaceRbacGuard)
export class WebhooksController {
  constructor(@Inject(OperationsService) private readonly service: OperationsService) {}

  @ApiBearerAuth()
  @Get()
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'List registered workspace webhooks' })
  list(@Req() req: Request & { workspaceId: string }) {
    return this.service.listWebhooks(req.workspaceId);
  }

  @ApiBearerAuth()
  @Post()
  @RequirePermissions('webhook:manage')
  @ApiOperation({ summary: 'Create signed webhook endpoint' })
  create(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(WebhookCreateSchema)) body: z.infer<typeof WebhookCreateSchema>,
  ) {
    return this.service.createWebhook({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @ApiBearerAuth()
  @Post(':webhookId/rotate-secret')
  @RequirePermissions('webhook:manage')
  @ApiOperation({ summary: 'Rotate webhook HMAC signing secret' })
  rotate(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('webhookId') webhookId: string,
  ) {
    return this.service.rotateWebhookSecret(req.workspaceId, webhookId, user.userId);
  }

  @Public()
  @RateLimit(120, 60)
  @Post('ingest/:slug')
  @ApiOperation({ summary: 'Ingest HMAC-SHA256 verified webhook event with replay protection' })
  ingest(
    @Param('slug') slug: string,
    @Body() body: Record<string, unknown>,
    @Headers('x-lwflow-signature') signature?: string,
    @Headers('x-lwflow-timestamp') timestamp?: string,
    @Headers('x-lwflow-delivery-id') deliveryId?: string,
    @Req() req?: Request & { rawBodyText?: string },
  ) {
    const rawBody = req?.rawBodyText ?? JSON.stringify(body ?? {});
    return this.service.ingestWebhookEvent({
      slug,
      rawBody,
      payload: body ?? {},
      signatureHeader: signature,
      timestampHeader: timestamp,
      deliveryIdHeader: deliveryId,
    });
  }
}

@ApiTags('Browser Automation')
@ApiBearerAuth()
@Controller('browser')
@UseGuards(WorkspaceRbacGuard)
export class BrowserController {
  constructor(@Inject(OperationsService) private readonly service: OperationsService) {}

  @Post('tasks')
  @RequirePermissions('browser:execute')
  @ApiOperation({ summary: 'Queue SSRF-guarded Playwright browser automation task' })
  createTask(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(BrowserTaskSchema)) body: z.infer<typeof BrowserTaskSchema>,
  ) {
    return this.service.submitBrowserTask({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }
}

@ApiTags('MCP & Custom Integrations')
@ApiBearerAuth()
@Controller('mcp')
@UseGuards(WorkspaceRbacGuard)
export class McpController {
  constructor(@Inject(OperationsService) private readonly service: OperationsService) {}

  @Get('servers')
  @RequirePermissions('integration:read')
  listServers(@Req() req: Request & { workspaceId: string }) {
    return this.service.listMcpServers(req.workspaceId);
  }

  @Post('servers')
  @RequirePermissions('mcp:manage')
  registerServer(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          name: z.string().min(1).max(120),
          endpointUrl: z.string().url(),
          transport: z.enum(['streamable_http', 'sse']).default('streamable_http'),
          authMode: z.enum(['none', 'bearer', 'api_key', 'oauth']).default('bearer'),
          requiresApproval: z.boolean().default(true),
        }),
      ),
    )
    body: {
      name: string;
      endpointUrl: string;
      transport: 'streamable_http' | 'sse';
      authMode: 'none' | 'bearer' | 'api_key' | 'oauth';
      requiresApproval: boolean;
    },
  ) {
    return this.service.registerMcpServer({ workspaceId: req.workspaceId, ...body });
  }

  @Post('servers/:serverId/discover')
  @RequirePermissions('mcp:manage')
  @ApiOperation({ summary: 'Connect to MCP endpoint over HTTPS JSON-RPC and discover tools' })
  discoverServer(@Req() req: Request & { workspaceId: string }, @Param('serverId') serverId: string) {
    return this.service.discoverMcpServer(req.workspaceId, serverId);
  }

  @Delete('servers/:serverId')
  @RequirePermissions('mcp:manage')
  deleteServer(@Req() req: Request & { workspaceId: string }, @Param('serverId') serverId: string) {
    return this.service.deleteMcpServer(req.workspaceId, serverId);
  }

  @Get('custom-integrations')
  @RequirePermissions('integration:read')
  listCustom(@Req() req: Request & { workspaceId: string }) {
    return this.service.listCustomIntegrations(req.workspaceId);
  }

  @Post('custom-integrations')
  @RequirePermissions('mcp:manage')
  createCustom(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          name: z.string().min(1).max(120),
          description: z.string().max(500).default(''),
          connectorType: z.enum(['rest_api', 'graphql', 'incoming_webhook', 'outgoing_webhook', 'custom_node']).default('rest_api'),
          baseUrl: z.string().default(''),
          httpMethod: z.enum(['GET', 'POST', 'PUT', 'PATCH', 'DELETE']).default('GET'),
          authType: z.enum(['none', 'bearer', 'api_key', 'basic']).default('none'),
          headers: z.record(z.string()).default({}),
          samplePayload: z.string().default('{}'),
          published: z.boolean().default(false),
        }),
      ),
    )
    body: {
      name: string;
      description: string;
      connectorType: 'rest_api' | 'graphql' | 'incoming_webhook' | 'outgoing_webhook' | 'custom_node';
      baseUrl: string;
      httpMethod: string;
      authType: string;
      headers: Record<string, string>;
      samplePayload: string;
      published: boolean;
    },
  ) {
    return this.service.createCustomIntegration({ workspaceId: req.workspaceId, ...body });
  }

  @Post('custom-integrations/:integrationId/test')
  @RequirePermissions('mcp:manage')
  @ApiOperation({ summary: 'Execute live SSRF-guarded HTTP test for a custom integration' })
  testCustom(@Req() req: Request & { workspaceId: string }, @Param('integrationId') integrationId: string) {
    return this.service.testCustomIntegration(req.workspaceId, integrationId);
  }

  @Post('custom-integrations/:integrationId/publish')
  @RequirePermissions('mcp:manage')
  @ApiOperation({ summary: 'Publish custom integration version for workspace workflows' })
  publishCustom(@Req() req: Request & { workspaceId: string }, @Param('integrationId') integrationId: string) {
    return this.service.publishCustomIntegration(req.workspaceId, integrationId);
  }
}

@ApiTags('Files, Notifications, Analytics, Developer Keys & Settings')
@ApiBearerAuth()
@Controller()
@UseGuards(WorkspaceRbacGuard)
export class FilesAnalyticsSettingsController {
  constructor(@Inject(OperationsService) private readonly service: OperationsService) {}

  @Get('files')
  @RequirePermissions('file:read')
  listFiles(@Req() req: Request & { workspaceId: string }) {
    return this.service.listFiles(req.workspaceId);
  }

  @Post('files')
  @RequirePermissions('file:upload')
  uploadFile(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          filename: z.string().min(1).max(120),
          mimeType: z.string().min(3).max(80),
          contentBase64: z.string().min(1),
        }),
      ),
    )
    body: { filename: string; mimeType: string; contentBase64: string },
  ) {
    return this.service.uploadFile({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Public()
  @Get('files/download/:fileId')
  @ApiOperation({ summary: 'Retrieve uploaded file via HMAC-signed download grant' })
  downloadSigned(
    @Param('fileId') fileId: string,
    @Query('exp') exp?: string,
    @Query('sig') sig?: string,
  ) {
    return this.service.resolveFileBySignedToken(fileId, exp, sig);
  }

  @Get('files/:fileId/download')
  @RequirePermissions('file:read')
  @ApiOperation({ summary: 'Generate expiring HMAC-signed download URL for file artifact' })
  getDownloadGrant(@Req() req: Request & { workspaceId: string }, @Param('fileId') fileId: string) {
    return this.service.getFileDownloadGrant(req.workspaceId, fileId);
  }

  @Delete('files/:fileId')
  @RequirePermissions('file:delete')
  deleteFile(@Req() req: Request & { workspaceId: string }, @Param('fileId') fileId: string) {
    return this.service.deleteFile(req.workspaceId, fileId);
  }

  @Get('notifications')
  @RequirePermissions('workspace:read')
  listNotifications(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Query('unreadOnly') unreadOnly?: string,
    @Query('page') page?: string,
    @Query('pageSize') pageSize?: string,
  ) {
    return this.service.listNotifications(
      req.workspaceId,
      user.userId,
      unreadOnly === 'true',
      page ? Number(page) : undefined,
      pageSize ? Number(pageSize) : undefined,
    );
  }

  @Patch('notifications/:notificationId/read')
  @RequirePermissions('workspace:read')
  markOneRead(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('notificationId') notificationId: string,
  ) {
    return this.service.markNotificationRead(req.workspaceId, user.userId, notificationId);
  }

  @Post('notifications/read-all')
  @RequirePermissions('workspace:read')
  readAll(@CurrentUser() user: AuthenticatedPrincipal, @Req() req: Request & { workspaceId: string }) {
    return this.service.markNotificationsRead(req.workspaceId, user.userId);
  }

  @Get('notifications/preferences')
  @RequirePermissions('workspace:read')
  getPrefs(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.service.getNotificationPreferences(user.userId);
  }

  @Put('notifications/preferences')
  @RequirePermissions('workspace:read')
  putPrefs(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Body(
      new ZodValidationPipe(
        z.object({
          inAppEnabled: z.boolean().optional(),
          pushEnabled: z.boolean().optional(),
          emailEnabled: z.boolean().optional(),
          approvalsOnly: z.boolean().optional(),
          failuresOnly: z.boolean().optional(),
        }),
      ),
    )
    body: Partial<{ inAppEnabled: boolean; pushEnabled: boolean; emailEnabled: boolean; approvalsOnly: boolean; failuresOnly: boolean }>,
  ) {
    return this.service.updateNotificationPreferences(user.userId, body);
  }

  @Get('analytics')
  @RequirePermissions('analytics:read')
  analytics(@Req() req: Request & { workspaceId: string }) {
    return this.service.getAnalyticsOverview(req.workspaceId);
  }

  @Get('analytics/metrics')
  @RequirePermissions('analytics:read')
  @ApiOperation({ summary: 'Expose live OpenTelemetry counters and Prometheus text scrape payload' })
  metrics(@Query('format') format?: string) {
    if (format === 'prometheus') {
      return { contentType: 'text/plain; version=0.0.4', text: telemetry.toPrometheusText() };
    }
    return telemetry.getSnapshot();
  }

  @Get('developer/api-keys')
  @RequirePermissions('workspace:manage')
  listApiKeys(@Req() req: Request & { workspaceId: string }) {
    return this.service.listApiKeys(req.workspaceId);
  }

  @Post('developer/api-keys')
  @RequirePermissions('workspace:manage')
  @ApiOperation({ summary: 'Create scoped workspace API key (returns plaintext secret once)' })
  createApiKey(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          name: z.string().min(1).max(80),
          scopes: z.array(z.string()).min(1).max(20),
        }),
      ),
    )
    body: { name: string; scopes: string[] },
  ) {
    return this.service.createApiKey({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Delete('developer/api-keys/:keyId')
  @RequirePermissions('workspace:manage')
  revokeApiKey(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('keyId') keyId: string,
  ) {
    return this.service.revokeApiKey(req.workspaceId, user.userId, keyId);
  }

  @Get('settings/workspace')
  @RequirePermissions('workspace:read')
  getWorkspaceSettings(@Req() req: Request & { workspaceId: string }) {
    return this.service.getWorkspaceSettings(req.workspaceId);
  }

  @Patch('settings/workspace')
  @RequirePermissions('workspace:manage')
  updateWorkspaceSettings(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body() body: Record<string, unknown>,
  ) {
    return this.service.updateWorkspaceSettings(req.workspaceId, user.userId, body ?? {});
  }

  @Get('settings/audit-logs')
  @RequirePermissions('audit:read')
  auditLogs(
    @Req() req: Request & { workspaceId: string },
    @Query('page') page?: string,
    @Query('pageSize') pageSize?: string,
  ) {
    return this.service.getAuditLogs(
      req.workspaceId,
      page ? Number(page) : undefined,
      pageSize ? Number(pageSize) : undefined,
    );
  }
}

