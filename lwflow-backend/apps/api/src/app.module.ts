import { Module } from '@nestjs/common';
import { APP_FILTER, APP_GUARD, APP_INTERCEPTOR } from '@nestjs/core';
import { EnvelopeInterceptor, GlobalExceptionFilter } from './common/http.common';
import { PrismaPersistenceService } from './database/prisma-persistence.service';
import { DataStoreService } from './database/store.service';
import { JwtAuthGuard, RateLimitGuard } from './guards/security.guards';
import { HealthController } from './health/health.controller';
import { AuthController, SessionsController, UsersController } from './modules/auth/auth.controller';
import { AuthService } from './modules/auth/auth.service';
import { RolesPermissionsController, TeamsController, WorkspacesController } from './modules/workspaces/workspaces.controller';
import { WorkspacesService } from './modules/workspaces/workspaces.service';
import { CredentialsController } from './modules/credentials/credentials.controller';
import { CredentialsService } from './modules/credentials/credentials.service';
import { IntegrationsController } from './modules/integrations/integrations.controller';
import { IntegrationsService } from './modules/integrations/integrations.service';
import { SocialController } from './modules/social/social.controller';
import { SocialService } from './modules/social/social.service';
import { WorkflowsController, WorkflowTemplatesController, WorkflowVersionsController } from './modules/workflows/workflows.controller';
import { WorkflowsService } from './modules/workflows/workflows.service';
import { NodesController, NodeTestsController } from './modules/nodes/nodes.controller';
import { ApprovalsController } from './modules/approvals/approvals.controller';
import { ApprovalsService } from './modules/approvals/approvals.service';
import { AiController } from './modules/ai/ai.controller';
import { AiService } from './modules/ai/ai.service';
import { ExecutionsController } from './modules/executions/executions.controller';
import { ExecutionsService } from './modules/executions/executions.service';
import {
  BrowserController,
  FilesAnalyticsSettingsController,
  McpController,
  SchedulesController,
  WebhooksController,
} from './modules/operations/operations.controller';
import { OperationsService } from './modules/operations/operations.service';
import { TerminalController } from './modules/terminal/terminal.controller';
import { TerminalService } from './modules/terminal/terminal.service';

@Module({
  controllers: [
    HealthController,
    AuthController,
    UsersController,
    SessionsController,
    WorkspacesController,
    TeamsController,
    RolesPermissionsController,
    CredentialsController,
    IntegrationsController,
    SocialController,
    WorkflowsController,
    WorkflowVersionsController,
    WorkflowTemplatesController,
    NodesController,
    NodeTestsController,
    ApprovalsController,
    AiController,
    ExecutionsController,
    SchedulesController,
    WebhooksController,
    BrowserController,
    McpController,
    FilesAnalyticsSettingsController,
    TerminalController,
  ],
  providers: [
    PrismaPersistenceService,
    DataStoreService,
    AuthService,
    WorkspacesService,
    CredentialsService,
    IntegrationsService,
    SocialService,
    WorkflowsService,
    ApprovalsService,
    AiService,
    ExecutionsService,
    OperationsService,
    TerminalService,
    { provide: APP_GUARD, useClass: RateLimitGuard },
    { provide: APP_GUARD, useClass: JwtAuthGuard },
    { provide: APP_INTERCEPTOR, useClass: EnvelopeInterceptor },
    { provide: APP_FILTER, useClass: GlobalExceptionFilter },
  ],
})
export class AppModule {}
