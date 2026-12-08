import { Injectable, OnModuleDestroy } from '@nestjs/common';
import { PrismaClient } from '@prisma/client';
import { loadAppConfig } from '../config/env.config';
import { logSafe } from '@lwflow/utilities';

export type PrismaClientLike = Pick<
  PrismaClient,
  | '$connect'
  | '$disconnect'
  | '$queryRaw'
  | 'user'
  | 'session'
  | 'workspace'
  | 'role'
  | 'workspaceMember'
  | 'workflowFolder'
  | 'workflow'
  | 'workflowVersion'
  | 'workflowConnection'
  | 'workflowExecution'
  | 'credential'
  | 'connectedAccount'
  | 'approvalPolicy'
  | 'approvalRequest'
  | 'agentConfiguration'
  | 'schedule'
  | 'webhook'
  | 'uploadedFile'
  | 'notification'
  | 'notificationPreference'
  | 'auditLog'
  | 'mcpServer'
  | 'customIntegration'
  | 'socialPost'
  | 'browserTask'
  | 'workspaceApiKey'
  | 'aIChatSession'
  | 'aIChatMessage'
  | 'aIWorkflowHistory'
>;

export interface StorageHealthStatus {
  mode: 'memory' | 'postgres';
  connected: boolean;
  detail: string;
}

@Injectable()
export class PrismaPersistenceService implements OnModuleDestroy {
  private client: PrismaClientLike | null = null;
  private isConnected = false;

  constructor(injectedClient?: PrismaClientLike) {
    if (injectedClient) {
      this.client = injectedClient;
    }
  }

  isPostgresEnabled(): boolean {
    const cfg = loadAppConfig();
    return cfg.STORAGE_BACKEND === 'postgres' && Boolean(cfg.DATABASE_URL?.trim());
  }

  getClient(): PrismaClientLike | null {
    return this.client;
  }

  async connectIfConfigured(): Promise<StorageHealthStatus> {
    if (this.client && this.isConnected) {
      return { mode: 'postgres', connected: true, detail: 'postgresql_connected' };
    }
    const cfg = loadAppConfig();
    if (cfg.STORAGE_BACKEND !== 'postgres') {
      return { mode: 'memory', connected: true, detail: 'memory_store_active' };
    }
    if (!cfg.DATABASE_URL?.trim()) {
      return { mode: 'postgres', connected: false, detail: 'missing_database_url' };
    }
    try {
      if (!this.client) {
        this.client = new PrismaClient({
          datasources: { db: { url: cfg.DATABASE_URL } },
        });
      }
      const client = this.client;
      if (!client) throw new Error('Prisma client initialization failed');
      await client.$connect();
      this.isConnected = true;
      return { mode: 'postgres', connected: true, detail: 'postgresql_connected' };
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      logSafe('error', 'prisma-connect', `PostgreSQL connection failed: ${msg}`);
      this.isConnected = false;
      return { mode: 'postgres', connected: false, detail: `postgresql_error: ${msg}` };
    }
  }

  async checkHealth(): Promise<StorageHealthStatus> {
    const cfg = loadAppConfig();
    if (cfg.STORAGE_BACKEND !== 'postgres' && !this.client) {
      return { mode: 'memory', connected: true, detail: 'memory_store_active' };
    }
    if (!this.client) {
      return this.connectIfConfigured();
    }
    try {
      await this.client.$queryRaw`SELECT 1`;
      this.isConnected = true;
      return { mode: 'postgres', connected: true, detail: 'postgresql_connected' };
    } catch (err) {
      return {
        mode: 'postgres',
        connected: false,
        detail: `postgresql_unreachable: ${err instanceof Error ? err.message : String(err)}`,
      };
    }
  }

  async persistWorkflowRecord(input: {
    id: string;
    workspaceId: string;
    folderId: string | null;
    creatorId: string;
    name: string;
    description: string;
    status: string;
    currentVersionNo: number;
    activeVersionId: string | null;
    isFavorite: boolean;
    tags: string[];
    archivedAt: Date | null;
  }): Promise<boolean> {
    if (!this.client) return false;
    const normalizedStatus = input.status.toUpperCase() as never;
    await this.client.workflow.upsert({
      where: { id: input.id },
      create: {
        id: input.id,
        workspaceId: input.workspaceId,
        folderId: input.folderId,
        creatorId: input.creatorId,
        name: input.name,
        description: input.description,
        status: normalizedStatus,
        currentVersionNo: input.currentVersionNo,
        activeVersionId: input.activeVersionId,
        isFavorite: input.isFavorite,
        tags: input.tags,
        archivedAt: input.archivedAt,
      },
      update: {
        folderId: input.folderId,
        name: input.name,
        description: input.description,
        status: normalizedStatus,
        currentVersionNo: input.currentVersionNo,
        activeVersionId: input.activeVersionId,
        isFavorite: input.isFavorite,
        tags: input.tags,
        archivedAt: input.archivedAt,
      },
    });
    return true;
  }

  async persistWorkflowVersionRecord(input: {
    id: string;
    workflowId: string;
    versionNumber: number;
    changelog: string;
    graphJson: Record<string, unknown>;
    checksum: string;
    isPublished: boolean;
    createdById: string;
  }): Promise<boolean> {
    if (!this.client) return false;
    await this.client.workflowVersion.upsert({
      where: { id: input.id },
      create: {
        id: input.id,
        workflowId: input.workflowId,
        versionNumber: input.versionNumber,
        changelog: input.changelog,
        snapshotJson: input.graphJson as never,
        checksum: input.checksum,
        isPublished: input.isPublished,
        createdById: input.createdById,
      },
      update: {
        isPublished: input.isPublished,
      },
    });
    const rawConns = Array.isArray(input.graphJson.connections)
      ? (input.graphJson.connections as Array<Record<string, unknown>>)
      : [];
    const connDelegate = (this.client as unknown as {
      workflowConnection?: {
        upsert: (args: Record<string, unknown>) => Promise<unknown>;
      };
    }).workflowConnection;
    if (connDelegate && typeof connDelegate.upsert === 'function') {
      for (let i = 0; i < rawConns.length; i += 1) {
        const c = rawConns[i];
        const connectionKey = String(c.id ?? `edge_${i}`);
        await connDelegate.upsert({
          where: {
            workflowVersionId_connectionKey: {
              workflowVersionId: input.id,
              connectionKey,
            },
          },
          create: {
            workflowId: String(c.workflowId ?? input.workflowId),
            workflowVersionId: input.id,
            connectionKey,
            sourceNodeKey: String(c.sourceId ?? ''),
            targetNodeKey: String(c.targetId ?? ''),
            sourceOutputPort: String(c.sourceOutputPort ?? 'main'),
            targetInputPort: String(c.targetInputPort ?? 'main'),
            connectionType: String(c.connectionType ?? 'sequential'),
            displayOrder: typeof c.displayOrder === 'number' ? c.displayOrder : i,
            enabled: typeof c.enabled === 'boolean' ? c.enabled : true,
            settingsJson: (c.settings ?? {}) as never,
            dataMappingJson: (c.dataMapping ?? {}) as never,
          },
          update: {
            sourceOutputPort: String(c.sourceOutputPort ?? 'main'),
            targetInputPort: String(c.targetInputPort ?? 'main'),
            connectionType: String(c.connectionType ?? 'sequential'),
            displayOrder: typeof c.displayOrder === 'number' ? c.displayOrder : i,
            enabled: typeof c.enabled === 'boolean' ? c.enabled : true,
            settingsJson: (c.settings ?? {}) as never,
            dataMappingJson: (c.dataMapping ?? {}) as never,
          },
        });
      }
    }
    return true;
  }

  async persistExecutionRecord(input: {
    id: string;
    workspaceId: string;
    workflowId: string;
    workflowVersionId: string;
    temporalWorkflowId: string;
    idempotencyKey: string | null;
    triggerType: string;
    mode: string;
    status: string;
    triggerPayload: Record<string, unknown>;
    outputPayload: Record<string, unknown> | null;
    errorCategory: string | null;
    errorSummary: string | null;
    durationMs: number | null;
    pausedAtNodeKey: string | null;
    startedAt: Date;
    finishedAt: Date | null;
  }): Promise<boolean> {
    if (!this.client) return false;
    const normalizedTrigger = input.triggerType.toUpperCase() as never;
    const normalizedMode = input.mode.toUpperCase() as never;
    const normalizedStatus = input.status.toUpperCase() as never;
    await this.client.workflowExecution.upsert({
      where: { id: input.id },
      create: {
        id: input.id,
        workspaceId: input.workspaceId,
        workflowId: input.workflowId,
        workflowVersionId: input.workflowVersionId,
        temporalWorkflowId: input.temporalWorkflowId,
        idempotencyKey: input.idempotencyKey,
        triggerType: normalizedTrigger,
        mode: normalizedMode,
        status: normalizedStatus,
        triggerPayloadJson: input.triggerPayload as never,
        outputPayloadJson: (input.outputPayload ?? undefined) as never,
        errorCategory: input.errorCategory,
        errorSummary: input.errorSummary,
        durationMs: input.durationMs,
        startedAt: input.startedAt,
        finishedAt: input.finishedAt,
      },
      update: {
        status: normalizedStatus,
        outputPayloadJson: (input.outputPayload ?? undefined) as never,
        errorCategory: input.errorCategory,
        errorSummary: input.errorSummary,
        durationMs: input.durationMs,
        finishedAt: input.finishedAt,
      },
    });
    return true;
  }

  async persistApiKeyRecord(input: {
    id: string;
    workspaceId: string;
    name: string;
    prefix: string;
    keyHash: string;
    scopes: string[];
    createdById: string;
    revokedAt: Date | null;
  }): Promise<boolean> {
    if (!this.client) return false;
    await this.client.workspaceApiKey.upsert({
      where: { id: input.id },
      create: input,
      update: { revokedAt: input.revokedAt },
    });
    return true;
  }

  async persistAuditRecord(input: {
    id: string;
    workspaceId: string | null;
    actorUserId: string | null;
    action: string;
    resourceType: string;
    resourceId: string | null;
    metadataJson: Record<string, unknown>;
  }): Promise<boolean> {
    if (!this.client) return false;
    await this.client.auditLog.create({
      data: {
        id: input.id,
        workspaceId: input.workspaceId,
        actorUserId: input.actorUserId,
        action: input.action,
        resourceType: input.resourceType,
        resourceId: input.resourceId,
        metadataJson: input.metadataJson as never,
      },
    });
    return true;
  }

  async onModuleDestroy(): Promise<void> {
    if (this.client && this.isConnected) {
      await this.client.$disconnect();
      this.isConnected = false;
    }
  }
}
