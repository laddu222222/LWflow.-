import { describe, it, expect, beforeEach } from 'vitest';
import { NotFoundException } from '@nestjs/common';
import { DataStoreService } from '../apps/api/src/database/store.service';
import { PrismaPersistenceService, type PrismaClientLike } from '../apps/api/src/database/prisma-persistence.service';
import { CredentialsService } from '../apps/api/src/modules/credentials/credentials.service';
import { WorkflowsService } from '../apps/api/src/modules/workflows/workflows.service';
import { AiService } from '../apps/api/src/modules/ai/ai.service';

interface MockChatSession {
  id: string;
  workspaceId: string;
  userId: string;
  title: string;
  isPinned: boolean;
  isArchived: boolean;
  createdAt: Date;
  updatedAt: Date;
}

interface MockChatMessage {
  id: string;
  sessionId: string;
  role: string;
  content: string;
  metadataJson: unknown;
  createdAt: Date;
}

interface MockWorkflowHistory {
  id: string;
  workspaceId: string;
  userId: string;
  title: string;
  prompt: string;
  workflowSnapshotJson: unknown;
  versionNumber: number;
  isArchived: boolean;
  createdAt: Date;
  updatedAt: Date;
}

function createInMemoryPrismaMock(): PrismaClientLike {
  const sessions = new Map<string, MockChatSession>();
  const messages: MockChatMessage[] = [];
  const workflowHistories = new Map<string, MockWorkflowHistory>();
  let seq = 1;

  const mock = {
    aiChatSession: {
      findMany: async ({ where }: any) => {
        const q = where?.title?.contains?.toLowerCase?.();
        return Array.from(sessions.values())
          .filter((s) => s.workspaceId === where.workspaceId && s.userId === where.userId)
          .filter((s) => (where.isPinned !== undefined ? s.isPinned === where.isPinned : true))
          .filter((s) => (where.isArchived !== undefined ? s.isArchived === where.isArchived : true))
          .filter((s) => (!q ? true : s.title.toLowerCase().includes(q)))
          .map((s) => ({
            ...s,
            messages: messages.filter((m) => m.sessionId === s.id),
          }));
      },
      create: async ({ data }: any) => {
        const id = `chat_${seq++}`;
        const now = new Date();
        const session: MockChatSession = {
          id,
          workspaceId: data.workspaceId,
          userId: data.userId,
          title: data.title,
          isPinned: false,
          isArchived: false,
          createdAt: now,
          updatedAt: now,
        };
        sessions.set(id, session);
        if (data.messages?.create) {
          messages.push({
            id: `msg_${seq++}`,
            sessionId: id,
            role: data.messages.create.role,
            content: data.messages.create.content,
            metadataJson: {},
            createdAt: now,
          });
        }
        return { ...session, messages: messages.filter((m) => m.sessionId === id) };
      },
      findFirst: async ({ where }: any) => {
        const s = sessions.get(where.id);
        if (!s || s.workspaceId !== where.workspaceId || (where.userId && s.userId !== where.userId)) {
          return null;
        }
        return { ...s, messages: messages.filter((m) => m.sessionId === s.id) };
      },
      update: async ({ where, data }: any) => {
        const s = sessions.get(where.id)!;
        const updated: MockChatSession = {
          ...s,
          ...(data.title !== undefined ? { title: data.title } : {}),
          ...(data.isPinned !== undefined ? { isPinned: data.isPinned } : {}),
          ...(data.isArchived !== undefined ? { isArchived: data.isArchived } : {}),
          updatedAt: data.updatedAt ?? new Date(),
        };
        sessions.set(s.id, updated);
        return { ...updated, messages: messages.filter((m) => m.sessionId === s.id) };
      },
      delete: async ({ where }: any) => {
        sessions.delete(where.id);
        return { id: where.id };
      },
    },
    aiChatMessage: {
      create: async ({ data }: any) => {
        const msg: MockChatMessage = {
          id: `msg_${seq++}`,
          sessionId: data.sessionId,
          role: data.role,
          content: data.content,
          metadataJson: data.metadataJson ?? {},
          createdAt: new Date(),
        };
        messages.push(msg);
        return msg;
      },
      deleteMany: async ({ where }: any) => {
        for (let i = messages.length - 1; i >= 0; i--) {
          if (messages[i].sessionId === where.sessionId) messages.splice(i, 1);
        }
        return { count: 1 };
      },
    },
    aiWorkflowHistory: {
      findMany: async ({ where }: any) => {
        const q = where?.OR?.[0]?.title?.contains?.toLowerCase?.();
        return Array.from(workflowHistories.values())
          .filter((h) => h.workspaceId === where.workspaceId && h.userId === where.userId)
          .filter((h) => (where.isArchived !== undefined ? h.isArchived === where.isArchived : true))
          .filter((h) =>
            !q ? true : h.title.toLowerCase().includes(q) || h.prompt.toLowerCase().includes(q),
          );
      },
      create: async ({ data }: any) => {
        const id = `wfhist_${seq++}`;
        const now = new Date();
        const entry: MockWorkflowHistory = {
          id,
          workspaceId: data.workspaceId,
          userId: data.userId,
          title: data.title,
          prompt: data.prompt,
          workflowSnapshotJson: data.workflowSnapshotJson,
          versionNumber: data.versionNumber ?? 1,
          isArchived: false,
          createdAt: now,
          updatedAt: now,
        };
        workflowHistories.set(id, entry);
        return entry;
      },
      findFirst: async ({ where }: any) => {
        const h = workflowHistories.get(where.id);
        if (!h || h.workspaceId !== where.workspaceId || (where.userId && h.userId !== where.userId)) {
          return null;
        }
        return h;
      },
      update: async ({ where, data }: any) => {
        const h = workflowHistories.get(where.id)!;
        const updated: MockWorkflowHistory = {
          ...h,
          ...(data.title !== undefined ? { title: data.title } : {}),
          ...(data.isArchived !== undefined ? { isArchived: data.isArchived } : {}),
          updatedAt: new Date(),
        };
        workflowHistories.set(h.id, updated);
        return updated;
      },
      delete: async ({ where }: any) => {
        workflowHistories.delete(where.id);
        return { id: where.id };
      },
    },
  };

  return mock as unknown as PrismaClientLike;
}

describe('Separate AI Chat & AI Workflow History Persistence + User/Workspace Isolation', () => {
  let ai: AiService;

  beforeEach(() => {
    const store = new DataStoreService();
    const credentials = new CredentialsService(store);
    const workflows = new WorkflowsService(store);
    const prisma = new PrismaPersistenceService(createInMemoryPrismaMock());
    ai = new AiService(store, credentials, workflows, prisma);
  });

  it('keeps AI Chat sessions and AI Workflow history isolated and supports rename, pin, archive, search, and delete', async () => {
    const session = await ai.createChatSession('ws_1', 'user_1', {
      title: 'Retry Architecture',
      initialMessage: 'How should I configure retry backoff?',
    });
    await ai.addChatMessage('ws_1', 'user_1', session.id, {
      role: 'assistant',
      content: 'Use exponential backoff with jitter.',
    });

    const wfEntry = await ai.saveWorkflowHistory('ws_1', 'user_1', {
      title: 'Email to Slack Flow',
      prompt: 'Forward urgent emails to Slack',
      workflowSnapshotJson: { nodes: [{ id: 'n1', type: 'trigger_app_event' }] },
      versionNumber: 1,
    });

    const user1Chats = await ai.listChatSessions('ws_1', 'user_1', {});
    const user1Workflows = await ai.listWorkflowHistory('ws_1', 'user_1', {});
    expect(user1Chats).toHaveLength(1);
    expect(user1Chats[0].messages).toHaveLength(2);
    expect(user1Workflows).toHaveLength(1);
    expect(user1Workflows[0].id).toBe(wfEntry.id);

    // Cross-user and cross-workspace isolation
    expect(await ai.listChatSessions('ws_1', 'user_2', {})).toHaveLength(0);
    expect(await ai.listChatSessions('ws_2', 'user_1', {})).toHaveLength(0);
    await expect(ai.getChatSession('ws_1', 'user_2', session.id)).rejects.toThrow(NotFoundException);
    await expect(ai.updateWorkflowHistory('ws_1', 'user_2', wfEntry.id, { title: 'Hijack' })).rejects.toThrow(
      NotFoundException,
    );

    // Pin, rename, archive, and search
    await ai.updateChatSession('ws_1', 'user_1', session.id, { isPinned: true, title: 'Retry Guide', isArchived: true });
    expect(await ai.listChatSessions('ws_1', 'user_1', { isArchived: false })).toHaveLength(0);
    expect(await ai.listChatSessions('ws_1', 'user_1', { isArchived: true, q: 'Retry' })).toHaveLength(1);

    await ai.updateWorkflowHistory('ws_1', 'user_1', wfEntry.id, { title: 'Slack Urgent Relay', isArchived: true });
    expect(await ai.listWorkflowHistory('ws_1', 'user_1', { isArchived: true, q: 'Urgent' })).toHaveLength(1);

    await ai.deleteChatSession('ws_1', 'user_1', session.id);
    expect(await ai.listChatSessions('ws_1', 'user_1', { isArchived: true })).toHaveLength(0);
    // Deleting chat does not delete workflow history
    expect(await ai.listWorkflowHistory('ws_1', 'user_1', { isArchived: true })).toHaveLength(1);
  });
});
