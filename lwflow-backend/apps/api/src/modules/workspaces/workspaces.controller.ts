import { Controller, Get, Post, Patch, Body, Param, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import { z } from 'zod';
import { WorkspaceCreateSchema, WorkspaceInviteSchema } from '@lwflow/shared-schemas';
import { PERMISSION_KEYS, type PermissionKey, type SystemRole } from '@lwflow/shared-types';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { WorkspacesService } from './workspaces.service';

@ApiTags('Workspaces, Teams & RBAC')
@ApiBearerAuth()
@Controller('workspaces')
@UseGuards(WorkspaceRbacGuard)
export class WorkspacesController {
  constructor(@Inject(WorkspacesService) private readonly service: WorkspacesService) {}

  @Get()
  @ApiOperation({ summary: 'List workspaces for current user' })
  list(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.service.listForUser(user.userId);
  }

  @Post()
  @ApiOperation({ summary: 'Create a new workspace' })
  create(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Body(new ZodValidationPipe(WorkspaceCreateSchema)) body: z.infer<typeof WorkspaceCreateSchema>,
  ) {
    return this.service.createWorkspace(user.userId, body.name, body.environment);
  }

  @Post(':workspaceId/switch')
  @RequirePermissions('workspace:read')
  @ApiOperation({ summary: 'Switch active workspace' })
  switchWs(@CurrentUser() user: AuthenticatedPrincipal, @Param('workspaceId') workspaceId: string) {
    return this.service.switchWorkspace(user.userId, workspaceId);
  }

  @Patch(':workspaceId')
  @RequirePermissions('workspace:manage')
  @ApiOperation({ summary: 'Update workspace settings' })
  update(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Param('workspaceId') workspaceId: string,
    @Body(new ZodValidationPipe(WorkspaceCreateSchema.partial())) body: { name?: string; environment?: 'production' | 'staging' | 'sandbox' },
  ) {
    return this.service.updateWorkspace(workspaceId, user.userId, body);
  }
}

@ApiTags('Workspaces, Teams & RBAC')
@ApiBearerAuth()
@Controller('teams')
@UseGuards(WorkspaceRbacGuard)
export class TeamsController {
  constructor(@Inject(WorkspacesService) private readonly service: WorkspacesService) {}

  @Get(':workspaceId/members')
  @RequirePermissions('workspace:read')
  @ApiOperation({ summary: 'List workspace members & roles' })
  members(@Param('workspaceId') workspaceId: string) {
    return this.service.listMembers(workspaceId);
  }

  @Post(':workspaceId/invitations')
  @RequirePermissions('member:invite')
  @ApiOperation({ summary: 'Invite user to workspace' })
  invite(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Param('workspaceId') workspaceId: string,
    @Body(new ZodValidationPipe(WorkspaceInviteSchema)) body: z.infer<typeof WorkspaceInviteSchema>,
  ) {
    return this.service.inviteMember(workspaceId, user.userId, body.email, body.role as SystemRole, body.customRoleId);
  }

  @Post('invitations/accept')
  @ApiOperation({ summary: 'Accept workspace invitation token' })
  accept(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Body(new ZodValidationPipe(z.object({ token: z.string().min(10) }))) body: { token: string },
  ) {
    return this.service.acceptInvitation(user.userId, body.token);
  }

  @Patch(':workspaceId/members/:memberUserId/role')
  @RequirePermissions('member:manage')
  @ApiOperation({ summary: 'Assign workspace role to member' })
  changeRole(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Param('workspaceId') workspaceId: string,
    @Param('memberUserId') memberUserId: string,
    @Body(new ZodValidationPipe(z.object({ roleId: z.string().min(1) }))) body: { roleId: string },
  ) {
    return this.service.updateMemberRole(workspaceId, user.userId, memberUserId, body.roleId);
  }
}

@ApiTags('Workspaces, Teams & RBAC')
@ApiBearerAuth()
@Controller()
@UseGuards(WorkspaceRbacGuard)
export class RolesPermissionsController {
  constructor(@Inject(WorkspacesService) private readonly service: WorkspacesService) {}

  @Get('roles/:workspaceId')
  @RequirePermissions('workspace:read')
  @ApiOperation({ summary: 'List workspace roles' })
  listRoles(@Param('workspaceId') workspaceId: string) {
    return this.service.listRoles(workspaceId);
  }

  @Post('roles/:workspaceId')
  @RequirePermissions('role:manage')
  @ApiOperation({ summary: 'Create a custom workspace role' })
  createRole(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Param('workspaceId') workspaceId: string,
    @Body(
      new ZodValidationPipe(
        z.object({
          name: z.string().min(1).max(64),
          permissions: z.array(z.string()).min(1),
        }),
      ),
    )
    body: { name: string; permissions: string[] },
  ) {
    return this.service.createCustomRole(workspaceId, user.userId, body.name, body.permissions as PermissionKey[]);
  }

  @Get('permissions')
  @ApiOperation({ summary: 'List all canonical platform permission keys' })
  listPermissions() {
    return PERMISSION_KEYS.map((key) => {
      const [resource, action] = key.split(':');
      return { key, resource, action };
    });
  }
}
