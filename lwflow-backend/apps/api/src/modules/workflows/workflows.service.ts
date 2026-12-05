import { Injectable, Inject, NotFoundException, BadRequestException, Optional } from '@nestjs/common';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import {
  migrateLegacyWorkflowGraph,
  normalizeConnection,
  stripSecretsFromWorkflowGraph,
  validateWorkflowGraph,
  type GraphConnection,
  type GraphNode,
} from '@lwflow/workflow-schema';
import type { WorkflowLifecycleStatus } from '@lwflow/shared-types';
import { createId, sha256Hex } from '@lwflow/utilities';
import { DataStoreService, type WorkflowEntity, type WorkflowFolderEntity, type WorkflowVersionEntity } from '../../database/store.service';
import { PrismaPersistenceService } from '../../database/prisma-persistence.service';

export interface WorkflowTemplateSummary {
  id: string;
  name: string;
  description: string;
  category: string;
  difficulty: 'beginner' | 'intermediate' | 'advanced';
  nodes: GraphNode[];
  connections: GraphConnection[];
}

const BUILTIN_TEMPLATES: WorkflowTemplateSummary[] = [
  {
    id: 'tpl_http_if_alert',
    name: 'Monitor API Health & Route Alert',
    description: 'Scheduled trigger checks an HTTPS endpoint and branches on response status.',
    category: 'monitoring',
    difficulty: 'beginner',
    nodes: [
      { id: 'n1', type: 'trigger_schedule', category: 'trigger_nodes', label: 'Every 15 Minutes', config: { cronExpression: '*/15 * * * *', timezone: 'UTC' }, inputPorts: [], outputPorts: ['main'], posX: 60, posY: 120, enabled: true },
      { id: 'n2', type: 'data_transform', category: 'data_transformation_nodes', label: 'Format Probe Context', config: { mapping: { service: 'api-gateway' } }, inputPorts: ['main'], outputPorts: ['main'], posX: 280, posY: 120, enabled: true },
      { id: 'n3', type: 'logic_if', category: 'logic_nodes', label: 'Check Healthy', config: { expression: '{{ $json.service }} == api-gateway' }, inputPorts: ['main'], outputPorts: ['true', 'false'], posX: 500, posY: 120, enabled: true },
    ],
    connections: [
      { id: 'e1', sourceId: 'n1', targetId: 'n2', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e2', sourceId: 'n2', targetId: 'n3', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
    ],
  },
  {
    id: 'tpl_social_approval',
    name: 'AI Draft -> Human Approval -> Social Publish',
    description: 'Generates campaign copy with AI, pauses for Human Approval, and validates social payload.',
    category: 'social_media',
    difficulty: 'intermediate',
    nodes: [
      { id: 'n1', type: 'trigger_manual', category: 'trigger_nodes', label: 'Manual Launch', config: {}, inputPorts: [], outputPorts: ['main'], posX: 60, posY: 120, enabled: true },
      { id: 'n2', type: 'human_approval', category: 'human_approval_nodes', label: 'Human Content Approval', config: { actionType: 'social.publish', riskLevel: 'medium' }, inputPorts: ['main'], outputPorts: ['main', 'rejected'], posX: 300, posY: 120, enabled: true },
      { id: 'n3', type: 'data_transform', category: 'data_transformation_nodes', label: 'Prepare Final Copy', config: { mapping: { approvedByHuman: true } }, inputPorts: ['main'], outputPorts: ['main'], posX: 540, posY: 120, enabled: true },
    ],
    connections: [
      { id: 'e1', sourceId: 'n1', targetId: 'n2', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e2', sourceId: 'n2', targetId: 'n3', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
    ],
  },
];

@Injectable()
export class WorkflowsService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Optional() @Inject(PrismaPersistenceService) private readonly prisma?: PrismaPersistenceService,
  ) {}

  listWorkflows(
    workspaceId: string,
    filters?: { status?: string; search?: string; favorite?: boolean; folderId?: string; page?: number; pageSize?: number },
  ) {
    const items = Array.from(this.store.workflows.values())
      .filter((w) => w.workspaceId === workspaceId)
      .filter((w) => !filters?.status || w.status === filters.status)
      .filter((w) => filters?.favorite === undefined || w.isFavorite === filters.favorite)
      .filter((w) => !filters?.folderId || w.folderId === filters.folderId)
      .filter((w) => {
        if (!filters?.search) return true;
        const q = filters.search.toLowerCase();
        return w.name.toLowerCase().includes(q) || w.description.toLowerCase().includes(q);
      })
      .sort((a, b) => b.updatedAt.getTime() - a.updatedAt.getTime())
      .map((w) => this.hydrateWorkflow(w));

    if (filters?.page && filters?.pageSize) {
      const start = Math.max(0, (filters.page - 1) * filters.pageSize);
      return items.slice(start, start + filters.pageSize);
    }
    return items;
  }

  // ==================== FOLDERS CRUD ====================
  listFolders(workspaceId: string) {
    return Array.from(this.store.folders.values())
      .filter((f) => f.workspaceId === workspaceId)
      .sort((a, b) => a.name.localeCompare(b.name));
  }

  createFolder(workspaceId: string, actorUserId: string, name: string) {
    const clean = name.trim();
    if (!clean) throw new BadRequestException('Folder name cannot be empty.');
    const duplicate = Array.from(this.store.folders.values()).find(
      (f) => f.workspaceId === workspaceId && f.name.toLowerCase() === clean.toLowerCase(),
    );
    if (duplicate) throw new BadRequestException(`Folder "${clean}" already exists.`);
    const id = createId('fld');
    const folder: WorkflowFolderEntity = {
      id,
      workspaceId,
      name: clean,
      createdAt: new Date(),
    };
    this.store.folders.set(id, folder);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'workflow_folder.created',
      resourceType: 'workflow_folder',
      resourceId: id,
      metadata: { name: clean },
    });
    return folder;
  }

  renameFolder(workspaceId: string, folderId: string, actorUserId: string, name: string) {
    const folder = this.store.folders.get(folderId);
    if (!folder || folder.workspaceId !== workspaceId) throw new NotFoundException('Folder not found.');
    folder.name = name.trim();
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'workflow_folder.renamed',
      resourceType: 'workflow_folder',
      resourceId: folderId,
      metadata: { name: folder.name },
    });
    return folder;
  }

  deleteFolder(workspaceId: string, folderId: string, actorUserId: string) {
    const folder = this.store.folders.get(folderId);
    if (!folder || folder.workspaceId !== workspaceId) throw new NotFoundException('Folder not found.');
    for (const wf of this.store.workflows.values()) {
      if (wf.workspaceId === workspaceId && wf.folderId === folderId) {
        wf.folderId = null;
      }
    }
    this.store.folders.delete(folderId);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'workflow_folder.deleted',
      resourceType: 'workflow_folder',
      resourceId: folderId,
      metadata: { name: folder.name },
    });
    return { deleted: true, folderId };
  }

  getWorkflow(workspaceId: string, workflowId: string) {
    const wf = this.store.workflows.get(workflowId);
    if (!wf || wf.workspaceId !== workspaceId) {
      throw new NotFoundException('Workflow not found in workspace.');
    }
    return this.hydrateWorkflow(wf);
  }

  createWorkflow(input: {
    workspaceId: string;
    actorUserId: string;
    name: string;
    description?: string;
    folderId?: string | null;
    status?: WorkflowLifecycleStatus;
    tags?: string[];
    nodes: GraphNode[];
    connections: GraphConnection[];
  }) {
    const wfId = createId('wf');
    const verId = createId('wfv');
    const now = new Date();
    const migrated = migrateLegacyWorkflowGraph({
      workflowId: wfId,
      nodes: input.nodes,
      connections: input.connections,
    });
    const sanitized = stripSecretsFromWorkflowGraph({
      nodes: migrated.nodes,
      connections: migrated.connections.map((c, idx) => normalizeConnection(c, wfId, idx)),
    });

    const version: WorkflowVersionEntity = {
      id: verId,
      workflowId: wfId,
      versionNumber: 1,
      changelog: 'Initial version',
      nodes: sanitized.nodes,
      connections: sanitized.connections,
      checksum: sha256Hex({ nodes: sanitized.nodes, connections: sanitized.connections }),
      isPublished: input.status === 'active',
      createdById: input.actorUserId,
      createdAt: now,
    };

    const wf: WorkflowEntity = {
      id: wfId,
      workspaceId: input.workspaceId,
      folderId: input.folderId ?? null,
      creatorId: input.actorUserId,
      name: input.name.trim(),
      description: input.description?.trim() ?? '',
      status: input.status ?? 'draft',
      currentVersionNo: 1,
      activeVersionId: verId,
      isFavorite: false,
      tags: input.tags ?? [],
      createdAt: now,
      updatedAt: now,
      archivedAt: null,
    };

    this.store.workflowVersions.set(verId, version);
    this.store.workflows.set(wfId, wf);
    void this.prisma?.persistWorkflowRecord(wf);
    void this.prisma?.persistWorkflowVersionRecord({
      id: version.id,
      workflowId: version.workflowId,
      versionNumber: version.versionNumber,
      changelog: version.changelog,
      graphJson: { nodes: version.nodes, connections: version.connections },
      checksum: version.checksum,
      isPublished: version.isPublished,
      createdById: version.createdById,
    });
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'workflow.created',
      resourceType: 'workflow',
      resourceId: wfId,
      metadata: { name: wf.name, connectionCount: version.connections.length },
    });

    return this.hydrateWorkflow(wf);
  }

  updateWorkflow(
    workspaceId: string,
    workflowId: string,
    actorUserId: string,
    patch: {
      name?: string;
      description?: string;
      folderId?: string | null;
      status?: WorkflowLifecycleStatus;
      isFavorite?: boolean;
      tags?: string[];
      nodes?: GraphNode[];
      connections?: GraphConnection[];
      changelog?: string;
    },
  ) {
    const wf = this.store.workflows.get(workflowId);
    if (!wf || wf.workspaceId !== workspaceId) {
      throw new NotFoundException('Workflow not found.');
    }

    const activeVer = wf.activeVersionId ? this.store.workflowVersions.get(wf.activeVersionId) : undefined;
    const rawNodes = patch.nodes ?? activeVer?.nodes ?? [];
    const rawConnections = patch.connections ?? activeVer?.connections ?? [];
    const sanitized = stripSecretsFromWorkflowGraph(
      migrateLegacyWorkflowGraph({
        workflowId: wf.id,
        nodes: rawNodes,
        connections: rawConnections.map((c, idx) => normalizeConnection(c, wf.id, idx)),
      }),
    );
    const nextNodes = sanitized.nodes;
    const nextConnections = sanitized.connections;

    if (patch.name !== undefined) wf.name = patch.name.trim();
    if (patch.description !== undefined) wf.description = patch.description.trim();
    if (patch.folderId !== undefined) wf.folderId = patch.folderId;
    if (patch.isFavorite !== undefined) wf.isFavorite = patch.isFavorite;
    if (patch.tags !== undefined) wf.tags = patch.tags;

    if (patch.status === 'active') {
      const validation = validateWorkflowGraph(
        nextNodes,
        nextConnections,
        defaultNodeRegistry.getKnownTypes(),
        defaultNodeRegistry.getCredentialRequiredTypes(),
      );
      if (!validation.valid) {
        throw new BadRequestException({
          message: 'Workflow graph failed validation and cannot be activated.',
          details: validation.issues,
        });
      }
    }
    if (patch.status !== undefined) {
      wf.status = patch.status;
      wf.archivedAt = patch.status === 'archived' ? new Date() : null;
    }

    // Create immutable version whenever graph changes or explicitly requested
    if (patch.nodes || patch.connections) {
      const nextVersionNo = wf.currentVersionNo + 1;
      const newVerId = createId('wfv');
      const ver: WorkflowVersionEntity = {
        id: newVerId,
        workflowId: wf.id,
        versionNumber: nextVersionNo,
        changelog: patch.changelog ?? `Updated to v${nextVersionNo}`,
        nodes: nextNodes,
        connections: nextConnections,
        checksum: sha256Hex({ nodes: nextNodes, connections: nextConnections }),
        isPublished: wf.status === 'active',
        createdById: actorUserId,
        createdAt: new Date(),
      };
      this.store.workflowVersions.set(newVerId, ver);
      wf.currentVersionNo = nextVersionNo;
      wf.activeVersionId = newVerId;
      void this.prisma?.persistWorkflowVersionRecord({
        id: ver.id,
        workflowId: ver.workflowId,
        versionNumber: ver.versionNumber,
        changelog: ver.changelog,
        graphJson: { nodes: ver.nodes, connections: ver.connections },
        checksum: ver.checksum,
        isPublished: ver.isPublished,
        createdById: ver.createdById,
      });
    }

    wf.updatedAt = new Date();
    void this.prisma?.persistWorkflowRecord(wf);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'workflow.updated',
      resourceType: 'workflow',
      resourceId: workflowId,
      metadata: { version: wf.currentVersionNo, status: wf.status },
    });

    return this.hydrateWorkflow(wf);
  }

  archiveWorkflow(workspaceId: string, workflowId: string, actorUserId: string) {
    return this.updateWorkflow(workspaceId, workflowId, actorUserId, { status: 'archived' });
  }

  restoreWorkflow(workspaceId: string, workflowId: string, actorUserId: string) {
    return this.updateWorkflow(workspaceId, workflowId, actorUserId, { status: 'draft' });
  }

  toggleFavorite(workspaceId: string, workflowId: string, actorUserId: string, isFavorite?: boolean) {
    const wf = this.getWorkflow(workspaceId, workflowId);
    return this.updateWorkflow(workspaceId, workflowId, actorUserId, {
      isFavorite: isFavorite ?? !wf.isFavorite,
    });
  }

  duplicateWorkflow(workspaceId: string, workflowId: string, actorUserId: string) {
    const existing = this.getWorkflow(workspaceId, workflowId);
    return this.createWorkflow({
      workspaceId,
      actorUserId,
      name: `${existing.name} (Copy)`,
      description: existing.description,
      folderId: existing.folderId,
      status: 'draft',
      tags: [...existing.tags],
      nodes: existing.activeVersion?.nodes ?? [],
      connections: existing.activeVersion?.connections ?? [],
    });
  }

  deleteWorkflow(workspaceId: string, workflowId: string, actorUserId: string) {
    const wf = this.store.workflows.get(workflowId);
    if (!wf || wf.workspaceId !== workspaceId) {
      throw new NotFoundException('Workflow not found.');
    }
    this.store.workflows.delete(workflowId);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'workflow.deleted',
      resourceType: 'workflow',
      resourceId: workflowId,
      metadata: { name: wf.name },
    });
    return { deleted: true, workflowId };
  }

  listVersions(workspaceId: string, workflowId: string) {
    const wf = this.store.workflows.get(workflowId);
    if (!wf || wf.workspaceId !== workspaceId) throw new NotFoundException('Workflow not found.');
    return Array.from(this.store.workflowVersions.values())
      .filter((v) => v.workflowId === workflowId)
      .sort((a, b) => b.versionNumber - a.versionNumber);
  }

  rollbackVersion(workspaceId: string, workflowId: string, versionNumber: number, actorUserId: string) {
    const wf = this.store.workflows.get(workflowId);
    if (!wf || wf.workspaceId !== workspaceId) throw new NotFoundException('Workflow not found.');
    const target = Array.from(this.store.workflowVersions.values()).find(
      (v) => v.workflowId === workflowId && v.versionNumber === versionNumber,
    );
    if (!target) throw new NotFoundException(`Version v${versionNumber} not found.`);

    const newVerNo = wf.currentVersionNo + 1;
    const newVerId = createId('wfv');
    const cloned: WorkflowVersionEntity = {
      id: newVerId,
      workflowId,
      versionNumber: newVerNo,
      changelog: `Rollback to v${versionNumber}`,
      nodes: target.nodes,
      connections: target.connections,
      checksum: target.checksum,
      isPublished: false,
      createdById: actorUserId,
      createdAt: new Date(),
    };
    this.store.workflowVersions.set(newVerId, cloned);
    wf.currentVersionNo = newVerNo;
    wf.activeVersionId = newVerId;
    wf.updatedAt = new Date();
    void this.prisma?.persistWorkflowRecord(wf);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'workflow.rolled_back',
      resourceType: 'workflow',
      resourceId: workflowId,
      metadata: { rolledBackFrom: versionNumber, newVersion: newVerNo },
    });
    return this.hydrateWorkflow(wf);
  }

  validateGraph(nodes: GraphNode[], connections: GraphConnection[]) {
    return validateWorkflowGraph(
      nodes,
      connections,
      defaultNodeRegistry.getKnownTypes(),
      defaultNodeRegistry.getCredentialRequiredTypes(),
    );
  }

  exportWorkflow(workspaceId: string, workflowId: string) {
    const wf = this.getWorkflow(workspaceId, workflowId);
    const activeVersion = wf.activeVersion;
    const sanitized = stripSecretsFromWorkflowGraph({
      nodes: activeVersion?.nodes ?? [],
      connections: activeVersion?.connections ?? [],
    });
    return {
      schemaVersion: 2,
      exportedAt: new Date().toISOString(),
      workflow: {
        name: wf.name,
        description: wf.description,
        status: 'draft' as WorkflowLifecycleStatus,
        tags: [...wf.tags],
        nodes: sanitized.nodes,
        connections: sanitized.connections,
      },
    };
  }

  importWorkflow(
    workspaceId: string,
    actorUserId: string,
    payload: {
      schemaVersion?: number;
      name: string;
      description?: string;
      tags?: string[];
      nodes: GraphNode[];
      connections: GraphConnection[];
    },
  ) {
    const migrated = migrateLegacyWorkflowGraph({
      nodes: payload.nodes,
      connections: payload.connections,
    });
    const validation = this.validateGraph(migrated.nodes, migrated.connections);
    const created = this.createWorkflow({
      workspaceId,
      actorUserId,
      name: payload.name.trim() || 'Imported Workflow',
      description: payload.description ?? '',
      status: 'draft',
      tags: payload.tags ?? [],
      nodes: migrated.nodes,
      connections: migrated.connections,
    });
    return {
      schemaVersion: payload.schemaVersion ?? 2,
      migratedCount: migrated.migratedCount,
      validation,
      workflow: created,
    };
  }

  listTemplates() {
    return BUILTIN_TEMPLATES;
  }

  private hydrateWorkflow(wf: WorkflowEntity) {
    const activeVersion = wf.activeVersionId
      ? this.store.workflowVersions.get(wf.activeVersionId) ?? null
      : null;
    return {
      ...wf,
      schemaVersion: 2,
      activeVersion,
    };
  }
}
