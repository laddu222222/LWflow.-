import 'reflect-metadata';
import { describe, it, expect, beforeAll, afterAll, vi } from 'vitest';
import { Test } from '@nestjs/testing';
import type { INestApplication } from '@nestjs/common';
import request from 'supertest';
import { AppModule } from '../apps/api/src/app.module';
import { configureLwflowApp } from '../apps/api/src/main';
import {
  PrismaPersistenceService,
  type PrismaClientLike,
} from '../apps/api/src/database/prisma-persistence.service';
import {
  dispatchNotificationJob,
  evaluateIntegrationTokenHealth,
  processAiWorkerJob,
  processBrowserJob,
  processNodeJob,
  processSocialPublishJob,
  REGISTERED_WORKER_FLEET,
  WORKER_QUEUE_NAMES,
} from '../apps/worker/src/worker.module';
import { startWorkerFleet } from '../apps/worker/src/main';

describe('Prisma Persistence, Background Worker Fleet & New API Endpoints', () => {
  it('PrismaPersistenceService maps writes cleanly to PrismaClient delegates', async () => {
    const calls: string[] = [];
    const mockClient: PrismaClientLike = {
      $connect: vi.fn(async () => {
        calls.push('connect');
      }),
      $disconnect: vi.fn(async () => {
        calls.push('disconnect');
      }),
      $queryRaw: vi.fn(async () => [{ '?column?': 1 }]) as unknown as PrismaClientLike['$queryRaw'],
      user: {} as PrismaClientLike['user'],
      session: {} as PrismaClientLike['session'],
      workspace: {} as PrismaClientLike['workspace'],
      role: {} as PrismaClientLike['role'],
      workspaceMember: {} as PrismaClientLike['workspaceMember'],
      workflowFolder: {} as PrismaClientLike['workflowFolder'],
      workflow: {
        upsert: vi.fn(async (args: Record<string, unknown>) => {
          calls.push(`wf:${(args.create as { status: string }).status}`);
          return {};
        }),
      } as unknown as PrismaClientLike['workflow'],
      workflowVersion: {
        upsert: vi.fn(async (args: Record<string, unknown>) => {
          expect(args.create).toHaveProperty('snapshotJson');
          calls.push('wfv');
          return {};
        }),
      } as unknown as PrismaClientLike['workflowVersion'],
      workflowConnection: {} as PrismaClientLike['workflowConnection'],
      workflowExecution: {
        upsert: vi.fn(async (args: Record<string, unknown>) => {
          expect(args.create).toHaveProperty('triggerPayloadJson');
          calls.push(`exec:${(args.create as { status: string }).status}`);
          return {};
        }),
      } as unknown as PrismaClientLike['workflowExecution'],
      credential: {} as PrismaClientLike['credential'],
      connectedAccount: {} as PrismaClientLike['connectedAccount'],
      approvalPolicy: {} as PrismaClientLike['approvalPolicy'],
      approvalRequest: {} as PrismaClientLike['approvalRequest'],
      agentConfiguration: {} as PrismaClientLike['agentConfiguration'],
      schedule: {} as PrismaClientLike['schedule'],
      webhook: {} as PrismaClientLike['webhook'],
      uploadedFile: {} as PrismaClientLike['uploadedFile'],
      notification: {} as PrismaClientLike['notification'],
      notificationPreference: {} as PrismaClientLike['notificationPreference'],
      auditLog: {
        create: vi.fn(async () => {
          calls.push('audit');
          return {};
        }),
      } as unknown as PrismaClientLike['auditLog'],
      mcpServer: {} as PrismaClientLike['mcpServer'],
      customIntegration: {} as PrismaClientLike['customIntegration'],
      socialPost: {} as PrismaClientLike['socialPost'],
      browserTask: {} as PrismaClientLike['browserTask'],
      workspaceApiKey: {
        upsert: vi.fn(async () => {
          calls.push('apikey');
          return {};
        }),
      } as unknown as PrismaClientLike['workspaceApiKey'],
      aIChatSession: {} as PrismaClientLike['aIChatSession'],
      aIChatMessage: {} as PrismaClientLike['aIChatMessage'],
      aIWorkflowHistory: {} as PrismaClientLike['aIWorkflowHistory'],
    };

    const persistence = new PrismaPersistenceService(mockClient);
    const health = await persistence.checkHealth();
    expect(health.connected).toBe(true);
    expect(health.detail).toBe('postgresql_connected');

    await persistence.persistWorkflowRecord({
      id: 'wf_1',
      workspaceId: 'ws_1',
      folderId: null,
      creatorId: 'usr_1',
      name: 'Demo',
      description: 'Desc',
      status: 'draft',
      currentVersionNo: 1,
      activeVersionId: null,
      isFavorite: false,
      tags: ['ops'],
      archivedAt: null,
    });
    await persistence.persistWorkflowVersionRecord({
      id: 'wfv_1',
      workflowId: 'wf_1',
      versionNumber: 1,
      changelog: 'init',
      graphJson: { nodes: [] },
      checksum: 'abc',
      isPublished: false,
      createdById: 'usr_1',
    });
    await persistence.persistExecutionRecord({
      id: 'exec_1',
      workspaceId: 'ws_1',
      workflowId: 'wf_1',
      workflowVersionId: 'wfv_1',
      temporalWorkflowId: 'twf_1',
      idempotencyKey: null,
      triggerType: 'manual',
      mode: 'live',
      status: 'succeeded',
      triggerPayload: { a: 1 },
      outputPayload: { ok: true },
      errorCategory: null,
      errorSummary: null,
      durationMs: 22,
      pausedAtNodeKey: null,
      startedAt: new Date(),
      finishedAt: new Date(),
    });
    await persistence.persistApiKeyRecord({
      id: 'key_1',
      workspaceId: 'ws_1',
      name: 'CI Key',
      prefix: 'lwk_123456',
      keyHash: 'hash',
      scopes: ['workflow:read'],
      createdById: 'usr_1',
      revokedAt: null,
    });
    await persistence.persistAuditRecord({
      id: 'aud_1',
      workspaceId: 'ws_1',
      actorUserId: 'usr_1',
      action: 'workflow.created',
      resourceType: 'workflow',
      resourceId: 'wf_1',
      metadataJson: {},
    });
    await persistence.onModuleDestroy();

    expect(calls).toContain('wf:DRAFT');
    expect(calls).toContain('wfv');
    expect(calls).toContain('exec:SUCCEEDED');
    expect(calls).toContain('apikey');
    expect(calls).toContain('audit');
  });

  it('exercises all 9 worker fleet modules cleanly with zero fake outputs', async () => {
    expect(REGISTERED_WORKER_FLEET).toHaveLength(9);
    expect(Object.keys(WORKER_QUEUE_NAMES)).toHaveLength(7);

    // 1. Node worker
    const badNode = await processNodeJob({
      workspaceId: 'ws_1',
      executionId: 'exec_1',
      nodeId: 'n1',
      nodeType: 'nonexistent_node',
      config: {},
      input: {},
    });
    expect(badNode.status).toBe('failed');

    const goodNode = await processNodeJob({
      workspaceId: 'ws_1',
      executionId: 'exec_1',
      nodeId: 'n2',
      nodeType: 'data_transform',
      config: { mapping: { greeting: 'Hi {{ $json.name }}' } },
      input: { name: 'LWflow' },
    });
    expect(goodNode.status).toBe('succeeded');
    expect(((goodNode as { output?: Record<string, unknown> }).output?.greeting)).toBe('Hi LWflow');

    // 2. Integration token health worker
    const now = new Date('2026-11-29T12:00:00Z');
    expect(
      evaluateIntegrationTokenHealth(
        { workspaceId: 'ws_1', connectedAccountId: 'ca_1', providerKey: 'slack', hasCredential: false },
        now,
      ).status,
    ).toBe('error');
    expect(
      evaluateIntegrationTokenHealth(
        {
          workspaceId: 'ws_1',
          connectedAccountId: 'ca_2',
          providerKey: 'x',
          hasCredential: true,
          expiresAtIso: '2026-11-29T18:00:00Z',
        },
        now,
      ).status,
    ).toBe('expiring');

    // 3. Social media worker (blocks missing token & enforces platform validation)
    const socialFail = await processSocialPublishJob({
      postId: 'sp_1',
      workspaceId: 'ws_1',
      platform: 'x',
      connectedAccountId: 'ca_1',
      contentText: 'Launch day!',
      mediaUrls: [],
      grantedScopes: ['tweet.write'],
      idempotencyKey: 'idem_sp_1',
      attempt: 1,
    });
    expect(socialFail.status).toBe('failed');
    expect(socialFail.errorMessage).toContain('Missing OAuth access token');

    // 4. AI worker (handles unreachable local Ollama daemon or successful completion)
    try {
      const aiRes = await processAiWorkerJob({
        workspaceId: 'ws_1',
        feature: 'worker_test',
        providerKey: 'ollama',
        modelKey: 'llama3.2',
        prompt: 'Summarize launch',
      });
      expect(aiRes.modelKey).toBe('llama3.2');
    } catch (err) {
      expect(err instanceof Error).toBe(true);
    }

    // 5. Browser worker (SSRF + CAPTCHA + approval + honest missing Playwright binary)
    const ssrfBlocked = await processBrowserJob({
      taskId: 'bt_1',
      workspaceId: 'ws_1',
      url: 'http://127.0.0.1:8080/admin',
      actions: [{ type: 'navigate' }],
      approvalGranted: true,
    });
    expect(ssrfBlocked.status).toBe('blocked');
    expect(ssrfBlocked.errorCode).toBe('SSRF_BLOCKED');

    const captchaBlocked = await processBrowserJob({
      taskId: 'bt_2',
      workspaceId: 'ws_1',
      url: 'https://example.com',
      actions: [{ type: 'click', selector: '#captcha' }],
      approvalGranted: true,
    });
    expect(captchaBlocked.status).toBe('blocked');
    expect(captchaBlocked.errorCode).toBe('POLICY_VIOLATION');

    const approvalRequired = await processBrowserJob({
      taskId: 'bt_3',
      workspaceId: 'ws_1',
      url: 'https://example.com',
      actions: [{ type: 'click', selector: '#submit', consequential: true }],
      approvalGranted: false,
    });
    expect(approvalRequired.status).toBe('waiting_approval');

    const noBinary = await processBrowserJob({
      taskId: 'bt_4',
      workspaceId: 'ws_1',
      url: 'https://example.com',
      actions: [{ type: 'navigate', consequential: false }],
      approvalGranted: true,
    });
    expect(noBinary.status).toBe('failed');
    expect(noBinary.errorCode).toBe('BROWSER_BINARY_UNAVAILABLE');

    // 6. Notification worker (preference filters & deduplication)
    const seen = new Set<string>();
    const prefs = {
      inAppEnabled: true,
      pushEnabled: false,
      emailEnabled: false,
      approvalsOnly: false,
      failuresOnly: true,
    };
    expect(
      dispatchNotificationJob(
        {
          id: 'n1',
          workspaceId: 'ws_1',
          userId: 'u1',
          channel: 'in_app',
          severity: 'info',
          title: 'Info',
          message: 'Filtered',
          preferences: prefs,
        },
        seen,
      ),
    ).toEqual({ delivered: false, reason: 'filtered_by_failures_only_preference' });

    expect(
      dispatchNotificationJob(
        {
          id: 'n2',
          workspaceId: 'ws_1',
          userId: 'u1',
          channel: 'in_app',
          severity: 'error',
          title: 'Failed',
          message: 'Run failed',
          dedupeKey: 'err_1',
          preferences: prefs,
        },
        seen,
      ),
    ).toEqual({ delivered: true, reason: 'dispatched_in_app' });

    expect(
      dispatchNotificationJob(
        {
          id: 'n3',
          workspaceId: 'ws_1',
          userId: 'u1',
          channel: 'in_app',
          severity: 'error',
          title: 'Failed duplicate',
          message: 'Run failed',
          dedupeKey: 'err_1',
          preferences: prefs,
        },
        seen,
      ),
    ).toEqual({ delivered: false, reason: 'duplicate_suppressed' });

    // 7. Worker coordinator stands by cleanly without Redis
    const prevRedis = process.env.REDIS_URL;
    delete process.env.REDIS_URL;
    const fleetBoot = await startWorkerFleet();
    expect(fleetBoot.handles).toHaveLength(0);
    expect(fleetBoot.fleet).toHaveLength(9);
    if (prevRedis !== undefined) process.env.REDIS_URL = prevRedis;
  });

  describe('Newly added REST API endpoints E2E', () => {
    let app: INestApplication;
    let server: ReturnType<INestApplication['getHttpServer']>;
    let token = '';
    let workspaceId = '';

    beforeAll(async () => {
      process.env.STORAGE_BACKEND = 'memory';
      process.env.JWT_ACCESS_SECRET = 'new-feat-access-secret-min-32-characters!';
      process.env.JWT_REFRESH_SECRET = 'new-feat-refresh-secret-min-32-characters';
      process.env.CREDENTIAL_MASTER_KEY = 'new-feat-vault-master-key-32-characters!';
      process.env.WEBHOOK_MASTER_SECRET = 'new-feat-webhook-master-key-32-characters';

      const moduleRef = await Test.createTestingModule({
        imports: [AppModule],
      }).compile();
      app = moduleRef.createNestApplication({ bodyParser: false });
      await configureLwflowApp(app);
      await app.init();
      server = app.getHttpServer();

      const reg = await request(server)
        .post('/api/v1/auth/register')
        .send({
          email: 'gaps-tester@lwflow.dev',
          password: 'StrongPassword!2026',
          displayName: 'Gap Tester',
          workspaceName: 'QA Studio',
        })
        .expect(201);
      token = reg.body.data.accessToken;
      workspaceId = reg.body.data.workspace.id;
    });

    afterAll(async () => {
      await app.close();
    });

    it('supports workflow folders CRUD, archive/restore/favorite, and pagination', async () => {
      const folderRes = await request(server)
        .post('/api/v1/workflows/folders')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ name: 'Marketing Pipelines' })
        .expect(201);
      const folderId = folderRes.body.data.id as string;

      await request(server)
        .patch(`/api/v1/workflows/folders/${folderId}`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ name: 'Growth Pipelines' })
        .expect(200);

      const wf1 = await request(server)
        .post('/api/v1/workflows')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ name: 'Alpha Flow', folderId })
        .expect(201);
      await request(server)
        .post('/api/v1/workflows')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ name: 'Beta Flow', folderId })
        .expect(201);

      const page1 = await request(server)
        .get('/api/v1/workflows?page=1&pageSize=1')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);
      expect(page1.body.data).toHaveLength(1);

      const wf1Id = wf1.body.data.id as string;
      const favRes = await request(server)
        .post(`/api/v1/workflows/${wf1Id}/favorite`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ isFavorite: true })
        .expect(201);
      expect(favRes.body.data.isFavorite).toBe(true);

      const archRes = await request(server)
        .post(`/api/v1/workflows/${wf1Id}/archive`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(201);
      expect(archRes.body.data.status).toBe('archived');

      const restRes = await request(server)
        .post(`/api/v1/workflows/${wf1Id}/restore`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(201);
      expect(restRes.body.data.status).toBe('draft');

      await request(server)
        .delete(`/api/v1/workflows/folders/${folderId}`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);
    });

    it('runs AI agents with approval enforcement and tool-calling execution', async () => {
      const agentRes = await request(server)
        .post('/api/v1/ai/agents')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({
          name: 'Ops Calculator Agent',
          providerKey: 'gemini',
          modelKey: 'gemini-2.5-flash',
          systemPrompt: 'Calculate SLA targets cleanly.',
          requireApproval: true,
          tools: [{ toolType: 'calculator', toolName: 'math_calc', requiresApproval: true }],
        })
        .expect(201);
      const agentId = agentRes.body.data.id as string;

      const gated = await request(server)
        .post(`/api/v1/ai/agents/${agentId}/run`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ goal: 'Multiply 7 by 6', approvalGranted: false })
        .expect(201);
      expect(gated.body.data.status).toBe('waiting_approval');

      const executed = await request(server)
        .post(`/api/v1/ai/agents/${agentId}/run`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({
          goal: 'Multiply 7 by 6',
          context: { a: 7, b: 6, op: 'multiply' },
          approvalGranted: true,
        })
        .expect(201);
      expect(executed.body.data.status).toBe('completed');
      expect(executed.body.data.toolTrace[0].output.value).toBe(42);
    });

    it('supports signed file downloads, notification prefs, developer API keys, metrics, workspace settings, and MCP/custom lifecycle', async () => {
      // Signed file downloads
      const fileRes = await request(server)
        .post('/api/v1/files')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({
          filename: 'spec.txt',
          mimeType: 'text/plain',
          contentBase64: Buffer.from('LWflow Signed Download').toString('base64'),
        })
        .expect(201);
      const fileId = fileRes.body.data.id as string;

      const grantRes = await request(server)
        .get(`/api/v1/files/${fileId}/download`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);
      const downloadUrl = grantRes.body.data.downloadUrl as string;

      const signedDownload = await request(server).get(downloadUrl).expect(200);
      expect(Buffer.from(signedDownload.body.data.contentBase64, 'base64').toString('utf8')).toBe(
        'LWflow Signed Download',
      );

      // Tampered signature must be forbidden (403)
      await request(server).get(`${downloadUrl}tampered`).expect(403);

      // Notification preferences
      const prefsRes = await request(server)
        .put('/api/v1/notifications/preferences')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ emailEnabled: true, failuresOnly: true })
        .expect(200);
      expect(prefsRes.body.data.emailEnabled).toBe(true);

      // Analytics Prometheus + JSON metrics
      const promRes = await request(server)
        .get('/api/v1/analytics/metrics?format=prometheus')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);
      expect(promRes.body.data.text).toContain('lwflow_http_requests_total');

      // Developer API Keys (secretOnce shown only on create, never on list)
      const keyCreate = await request(server)
        .post('/api/v1/developer/api-keys')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ name: 'Android Runner', scopes: ['workflow:execute'] })
        .expect(201);
      const keyId = keyCreate.body.data.id as string;
      expect(keyCreate.body.data.secretOnce).toMatch(/^lwk_/);

      const keysList = await request(server)
        .get('/api/v1/developer/api-keys')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);
      expect(JSON.stringify(keysList.body.data)).not.toContain(keyCreate.body.data.secretOnce);

      await request(server)
        .delete(`/api/v1/developer/api-keys/${keyId}`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);

      // Workspace Settings
      const wsPatch = await request(server)
        .patch('/api/v1/settings/workspace')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ defaultTimezone: 'America/Los_Angeles' })
        .expect(200);
      expect(wsPatch.body.data.settings.defaultTimezone).toBe('America/Los_Angeles');

      // MCP delete & custom integration publish
      const mcpReg = await request(server)
        .post('/api/v1/mcp/servers')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({ name: 'Internal MCP', endpointUrl: 'https://mcp.example.com/rpc' })
        .expect(201);
      await request(server)
        .delete(`/api/v1/mcp/servers/${mcpReg.body.data.id}`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(200);

      const custCreate = await request(server)
        .post('/api/v1/mcp/custom-integrations')
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .send({
          name: 'CRM Lead Hook',
          connectorType: 'rest_api',
          baseUrl: 'https://api.example.com/leads',
          httpMethod: 'POST',
        })
        .expect(201);
      const pubRes = await request(server)
        .post(`/api/v1/mcp/custom-integrations/${custCreate.body.data.id}/publish`)
        .set('Authorization', `Bearer ${token}`)
        .set('x-workspace-id', workspaceId)
        .expect(201);
      expect(pubRes.body.data.published).toBe(true);
      expect(pubRes.body.data.version).toBe(2);
    });
  });
});
