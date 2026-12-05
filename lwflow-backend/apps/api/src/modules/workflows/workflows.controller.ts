import { Controller, Get, Post, Patch, Delete, Body, Param, Query, Req, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import {
  WorkflowConnectionDtoSchema,
  WorkflowCreateSchema,
  WorkflowNodeDtoSchema,
  WorkflowUpdateSchema,
} from '@lwflow/shared-schemas';
import type { WorkflowLifecycleStatus } from '@lwflow/shared-types';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, Public, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { WorkflowsService } from './workflows.service';

@ApiTags('Workflows & Versioning')
@ApiBearerAuth()
@Controller('workflows')
@UseGuards(WorkspaceRbacGuard)
export class WorkflowsController {
  constructor(@Inject(WorkflowsService) private readonly service: WorkflowsService) {}

  @Get()
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'List workspace workflows with filtering, pagination & search' })
  list(
    @Req() req: Request & { workspaceId: string },
    @Query('status') status?: string,
    @Query('search') search?: string,
    @Query('favorite') favorite?: string,
    @Query('folderId') folderId?: string,
    @Query('page') page?: string,
    @Query('pageSize') pageSize?: string,
  ) {
    return this.service.listWorkflows(req.workspaceId, {
      status,
      search,
      favorite: favorite === 'true' ? true : favorite === 'false' ? false : undefined,
      folderId,
      page: page ? Number(page) : undefined,
      pageSize: pageSize ? Number(pageSize) : undefined,
    });
  }

  @Get('folders')
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'List workspace workflow folders' })
  listFolders(@Req() req: Request & { workspaceId: string }) {
    return this.service.listFolders(req.workspaceId);
  }

  @Post('folders')
  @RequirePermissions('workflow:create')
  @ApiOperation({ summary: 'Create a workflow folder' })
  createFolder(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(z.object({ name: z.string().min(1).max(80) }))) body: { name: string },
  ) {
    return this.service.createFolder(req.workspaceId, user.userId, body.name);
  }

  @Patch('folders/:folderId')
  @RequirePermissions('workflow:edit')
  @ApiOperation({ summary: 'Rename a workflow folder' })
  renameFolder(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('folderId') folderId: string,
    @Body(new ZodValidationPipe(z.object({ name: z.string().min(1).max(80) }))) body: { name: string },
  ) {
    return this.service.renameFolder(req.workspaceId, folderId, user.userId, body.name);
  }

  @Delete('folders/:folderId')
  @RequirePermissions('workflow:delete')
  @ApiOperation({ summary: 'Delete a workflow folder (unassigns contained workflows safely)' })
  deleteFolder(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('folderId') folderId: string,
  ) {
    return this.service.deleteFolder(req.workspaceId, folderId, user.userId);
  }

  @Get(':workflowId')
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'Get workflow and active immutable graph snapshot' })
  get(@Req() req: Request & { workspaceId: string }, @Param('workflowId') workflowId: string) {
    return this.service.getWorkflow(req.workspaceId, workflowId);
  }

  @Post()
  @RequirePermissions('workflow:create')
  @ApiOperation({ summary: 'Create a new workflow with initial immutable v1 snapshot' })
  create(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(WorkflowCreateSchema)) body: z.infer<typeof WorkflowCreateSchema>,
  ) {
    return this.service.createWorkflow({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Patch(':workflowId')
  @RequirePermissions('workflow:edit')
  @ApiOperation({ summary: 'Update workflow metadata, lifecycle status, or create new graph version' })
  update(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
    @Body(new ZodValidationPipe(WorkflowUpdateSchema)) body: z.infer<typeof WorkflowUpdateSchema>,
  ) {
    return this.service.updateWorkflow(req.workspaceId, workflowId, user.userId, {
      ...body,
      status: body.status as WorkflowLifecycleStatus | undefined,
    });
  }

  @Post(':workflowId/archive')
  @RequirePermissions('workflow:edit')
  @ApiOperation({ summary: 'Archive workflow safely preserving version history' })
  archive(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
  ) {
    return this.service.archiveWorkflow(req.workspaceId, workflowId, user.userId);
  }

  @Post(':workflowId/restore')
  @RequirePermissions('workflow:edit')
  @ApiOperation({ summary: 'Restore archived workflow back to draft status' })
  restore(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
  ) {
    return this.service.restoreWorkflow(req.workspaceId, workflowId, user.userId);
  }

  @Post(':workflowId/favorite')
  @RequirePermissions('workflow:edit')
  @ApiOperation({ summary: 'Toggle or set workflow favorite flag' })
  favorite(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
    @Body() body?: { isFavorite?: boolean },
  ) {
    return this.service.toggleFavorite(req.workspaceId, workflowId, user.userId, body?.isFavorite);
  }

  @Post(':workflowId/duplicate')
  @RequirePermissions('workflow:create')
  @ApiOperation({ summary: 'Duplicate workflow into a new Draft' })
  duplicate(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
  ) {
    return this.service.duplicateWorkflow(req.workspaceId, workflowId, user.userId);
  }

  @Get(':workflowId/export')
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'Export secret-stripped versioned workflow JSON document' })
  exportWorkflow(@Req() req: Request & { workspaceId: string }, @Param('workflowId') workflowId: string) {
    return this.service.exportWorkflow(req.workspaceId, workflowId);
  }

  @Post('import')
  @RequirePermissions('workflow:create')
  @ApiOperation({ summary: 'Validate, migrate, and import workflow JSON into Draft status' })
  importWorkflow(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          schemaVersion: z.number().int().min(1).max(10).optional(),
          name: z.string().min(1).max(120),
          description: z.string().max(1000).optional(),
          tags: z.array(z.string().max(40)).optional(),
          nodes: z.array(WorkflowNodeDtoSchema),
          connections: z.array(WorkflowConnectionDtoSchema),
        }),
      ),
    )
    body: {
      schemaVersion?: number;
      name: string;
      description?: string;
      tags?: string[];
      nodes: z.infer<typeof WorkflowNodeDtoSchema>[];
      connections: z.infer<typeof WorkflowConnectionDtoSchema>[];
    },
  ) {
    return this.service.importWorkflow(req.workspaceId, user.userId, body);
  }

  @Post('validate')
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'Validate workflow graph DAG, ports, credentials, and cycle rules' })
  validate(
    @Body(
      new ZodValidationPipe(
        z.object({
          nodes: z.array(WorkflowNodeDtoSchema),
          connections: z.array(WorkflowConnectionDtoSchema),
        }),
      ),
    )
    body: { nodes: z.infer<typeof WorkflowNodeDtoSchema>[]; connections: z.infer<typeof WorkflowConnectionDtoSchema>[] },
  ) {
    return this.service.validateGraph(body.nodes, body.connections);
  }

  @Delete(':workflowId')
  @RequirePermissions('workflow:delete')
  @ApiOperation({ summary: 'Delete workflow' })
  remove(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
  ) {
    return this.service.deleteWorkflow(req.workspaceId, workflowId, user.userId);
  }
}

@ApiTags('Workflows & Versioning')
@ApiBearerAuth()
@Controller('workflow-versions')
@UseGuards(WorkspaceRbacGuard)
export class WorkflowVersionsController {
  constructor(@Inject(WorkflowsService) private readonly service: WorkflowsService) {}

  @Get(':workflowId')
  @RequirePermissions('workflow:read')
  @ApiOperation({ summary: 'List immutable version history for a workflow' })
  list(@Req() req: Request & { workspaceId: string }, @Param('workflowId') workflowId: string) {
    return this.service.listVersions(req.workspaceId, workflowId);
  }

  @Post(':workflowId/rollback/:versionNumber')
  @RequirePermissions('workflow:edit')
  @ApiOperation({ summary: 'Rollback workflow safely by creating a new version from a historical snapshot' })
  rollback(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('workflowId') workflowId: string,
    @Param('versionNumber') versionNumber: string,
  ) {
    return this.service.rollbackVersion(req.workspaceId, workflowId, Number(versionNumber), user.userId);
  }
}

@ApiTags('Workflows & Versioning')
@Controller('workflow-templates')
export class WorkflowTemplatesController {
  constructor(@Inject(WorkflowsService) private readonly service: WorkflowsService) {}

  @Public()
  @Get()
  @ApiOperation({ summary: 'List built-in verified workflow starter blueprints' })
  list() {
    return this.service.listTemplates();
  }
}
