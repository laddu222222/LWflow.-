import { Injectable, Inject, NotFoundException, BadRequestException } from '@nestjs/common';
import { PERMISSION_KEYS, type PermissionKey, type SystemRole } from '@lwflow/shared-types';
import { generateOpaqueToken, hashOpaqueToken } from '@lwflow/security';
import { createId } from '@lwflow/utilities';
import { DataStoreService } from '../../database/store.service';

@Injectable()
export class WorkspacesService {
  constructor(@Inject(DataStoreService) private readonly store: DataStoreService) {}

  listForUser(userId: string) {
    const memberEntries = Array.from(this.store.memberships.values()).filter((m) => m.userId === userId);
    return memberEntries.map((m) => {
      const ws = this.store.workspaces.get(m.workspaceId);
      const role = this.store.roles.get(m.roleId);
      return {
        ...ws,
        role: role ? { id: role.id, name: role.name, systemKey: role.systemKey, permissions: role.permissions } : null,
      };
    });
  }

  createWorkspace(userId: string, name: string, environment: 'production' | 'staging' | 'sandbox') {
    const { workspace, ownerRole } = this.store.createWorkspaceWithDefaultRoles(userId, name, environment);
    const user = this.store.users.get(userId);
    if (user) user.activeWorkspaceId = workspace.id;
    this.store.recordAudit({
      workspaceId: workspace.id,
      actorUserId: userId,
      action: 'workspace.created',
      resourceType: 'workspace',
      resourceId: workspace.id,
      metadata: { environment },
    });
    return { workspace, role: ownerRole };
  }

  switchWorkspace(userId: string, workspaceId: string) {
    if (!this.store.getMembership(userId, workspaceId)) {
      throw new NotFoundException('Workspace membership not found.');
    }
    const user = this.store.users.get(userId);
    if (user) user.activeWorkspaceId = workspaceId;
    return { activeWorkspaceId: workspaceId };
  }

  updateWorkspace(workspaceId: string, actorId: string, patch: { name?: string; environment?: 'production' | 'staging' | 'sandbox' }) {
    const ws = this.store.workspaces.get(workspaceId);
    if (!ws) throw new NotFoundException('Workspace not found.');
    if (patch.name) ws.name = patch.name.trim();
    if (patch.environment) ws.environment = patch.environment;
    ws.updatedAt = new Date();
    this.store.recordAudit({
      workspaceId,
      actorUserId: actorId,
      action: 'workspace.updated',
      resourceType: 'workspace',
      resourceId: workspaceId,
      metadata: patch,
    });
    return ws;
  }

  listMembers(workspaceId: string) {
    return Array.from(this.store.memberships.values())
      .filter((m) => m.workspaceId === workspaceId)
      .map((m) => {
        const user = this.store.users.get(m.userId);
        const role = this.store.roles.get(m.roleId);
        return {
          membershipId: m.id,
          userId: m.userId,
          email: user?.email,
          displayName: user?.displayName,
          roleId: m.roleId,
          roleName: role?.name,
          systemKey: role?.systemKey,
          joinedAt: m.joinedAt,
        };
      });
  }

  inviteMember(workspaceId: string, actorId: string, email: string, systemRole: SystemRole, customRoleId?: string) {
    const targetRole = customRoleId
      ? this.store.roles.get(customRoleId)
      : Array.from(this.store.roles.values()).find((r) => r.workspaceId === workspaceId && r.systemKey === systemRole);

    if (!targetRole || targetRole.workspaceId !== workspaceId) {
      throw new BadRequestException('Invalid workspace role specified.');
    }

    const token = generateOpaqueToken(24);
    const id = createId('inv');
    const invite = {
      id,
      workspaceId,
      email: email.trim().toLowerCase(),
      roleId: targetRole.id,
      tokenHash: hashOpaqueToken(token),
      invitedById: actorId,
      expiresAt: new Date(Date.now() + 7 * 24 * 3600 * 1000),
      acceptedAt: null,
      createdAt: new Date(),
    };
    this.store.invitations.set(id, invite);
    this.store.recordAudit({
      workspaceId,
      actorUserId: actorId,
      action: 'team.member_invited',
      resourceType: 'invitation',
      resourceId: id,
      metadata: { email: invite.email, role: targetRole.name },
    });
    return { invitationId: id, inviteToken: token, roleName: targetRole.name, expiresAt: invite.expiresAt };
  }

  acceptInvitation(userId: string, inviteToken: string) {
    const hash = hashOpaqueToken(inviteToken);
    const invite = Array.from(this.store.invitations.values()).find((i) => i.tokenHash === hash);
    if (!invite || invite.acceptedAt || invite.expiresAt.getTime() <= Date.now()) {
      throw new BadRequestException('Invalid or expired workspace invitation.');
    }
    const key = `${invite.workspaceId}:${userId}`;
    if (!this.store.memberships.has(key)) {
      this.store.memberships.set(key, {
        id: createId('mem'),
        workspaceId: invite.workspaceId,
        userId,
        roleId: invite.roleId,
        joinedAt: new Date(),
      });
    }
    invite.acceptedAt = new Date();
    return { workspaceId: invite.workspaceId, roleId: invite.roleId };
  }

  updateMemberRole(workspaceId: string, actorId: string, targetUserId: string, roleId: string) {
    const member = this.store.getMembership(targetUserId, workspaceId);
    const role = this.store.roles.get(roleId);
    if (!member || !role || role.workspaceId !== workspaceId) {
      throw new NotFoundException('Member or role not found in workspace.');
    }
    member.roleId = role.id;
    this.store.recordAudit({
      workspaceId,
      actorUserId: actorId,
      action: 'team.role_changed',
      resourceType: 'member',
      resourceId: targetUserId,
      metadata: { roleId: role.id, roleName: role.name },
    });
    return member;
  }

  listRoles(workspaceId: string) {
    return Array.from(this.store.roles.values()).filter((r) => r.workspaceId === workspaceId);
  }

  createCustomRole(workspaceId: string, actorId: string, name: string, permissions: PermissionKey[]) {
    const valid = permissions.filter((p) => (PERMISSION_KEYS as readonly string[]).includes(p));
    const roleId = createId('role');
    const role = {
      id: roleId,
      workspaceId,
      name: name.trim(),
      systemKey: 'CUSTOM' as const,
      permissions: valid,
      isSystem: false,
    };
    this.store.roles.set(roleId, role);
    this.store.recordAudit({
      workspaceId,
      actorUserId: actorId,
      action: 'role.custom_created',
      resourceType: 'role',
      resourceId: roleId,
      metadata: { name: role.name, permissionCount: valid.length },
    });
    return role;
  }
}
