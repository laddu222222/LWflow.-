import 'reflect-metadata';
import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import { Test } from '@nestjs/testing';
import type { INestApplication } from '@nestjs/common';
import request from 'supertest';
import { AppModule } from '../apps/api/src/app.module';
import { configureLwflowApp } from '../apps/api/src/main';

describe('Terminal Sandbox Security & AI Media/Edit Endpoints', () => {
  let app: INestApplication;
  let server: ReturnType<INestApplication['getHttpServer']>;
  let ownerToken = '';
  let workspaceId = '';
  let viewerToken = '';

  beforeAll(async () => {
    process.env.STORAGE_BACKEND = 'memory';
    process.env.TERMINAL_SANDBOX_ROOT = `/tmp/lwflow-test-sandboxes-${Date.now()}`;
    process.env.JWT_ACCESS_SECRET = 'terminal-ai-test-access-secret-32-chars!!';
    process.env.JWT_REFRESH_SECRET = 'terminal-ai-test-refresh-secret-32-chars!';
    process.env.CREDENTIAL_MASTER_KEY = 'terminal-ai-test-vault-master-32-chars!!';

    const moduleRef = await Test.createTestingModule({
      imports: [AppModule],
    }).compile();

    app = moduleRef.createNestApplication({ bodyParser: false });
    await configureLwflowApp(app);
    await app.init();
    server = app.getHttpServer();

    const regOwner = await request(server)
      .post('/api/v1/auth/register')
      .send({
        email: 'termowner@lwflow.dev',
        password: 'StrongPassword!2026',
        displayName: 'Terminal Owner',
        workspaceName: 'Sandbox Lab',
      })
      .expect(201);
    ownerToken = regOwner.body.data.accessToken;
    workspaceId = regOwner.body.data.workspace.id;

    const regViewer = await request(server)
      .post('/api/v1/auth/register')
      .send({
        email: 'termviewer@lwflow.dev',
        password: 'StrongPassword!2026',
        displayName: 'Terminal Viewer',
        workspaceName: 'Viewer Lab',
      })
      .expect(201);
    viewerToken = regViewer.body.data.accessToken;

    const inviteRes = await request(server)
      .post(`/api/v1/teams/${workspaceId}/invitations`)
      .set('Authorization', `Bearer ${ownerToken}`)
      .send({ email: 'termviewer@lwflow.dev', role: 'VIEWER' })
      .expect(201);

    await request(server)
      .post('/api/v1/teams/invitations/accept')
      .set('Authorization', `Bearer ${viewerToken}`)
      .send({ token: inviteRes.body.data.inviteToken })
      .expect(201);
  });

  afterAll(async () => {
    await app.close();
  });

  it('executes allowlisted sandbox commands, files, and git while blocking injection and traversal', async () => {
    const infoRes = await request(server)
      .get('/api/v1/terminal/info')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    expect(infoRes.body.data.allowedCommands).toContain('node');
    expect(infoRes.body.data.allowedCommands).toContain('git');

    // Write and execute a script inside workspace sandbox
    await request(server)
      .post('/api/v1/terminal/file')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ path: 'scripts/hello.js', content: 'console.log("lwflow-sandbox-ok");' })
      .expect(201);

    const filesRes = await request(server)
      .get('/api/v1/terminal/files?path=scripts')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    expect(filesRes.body.data.entries.some((e: { name: string }) => e.name === 'hello.js')).toBe(true);

    const execRes = await request(server)
      .post('/api/v1/terminal/exec')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ command: 'node scripts/hello.js', cwd: '.' })
      .expect(201);
    expect(execRes.body.data.exitCode).toBe(0);
    expect(execRes.body.data.stdout).toContain('lwflow-sandbox-ok');

    // Git init -> add -> commit -> log
    await request(server)
      .post('/api/v1/terminal/git')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ action: 'init' })
      .expect(201);
    await request(server)
      .post('/api/v1/terminal/git')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ action: 'add', files: ['scripts/hello.js'] })
      .expect(201);
    await request(server)
      .post('/api/v1/terminal/git')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ action: 'commit', message: 'feat: initial script' })
      .expect(201);
    const gitLog = await request(server)
      .post('/api/v1/terminal/git')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ action: 'log' })
      .expect(201);
    expect(gitLog.body.data.stdout).toContain('initial script');

    // Block shell metacharacters, path traversal, and non-allowlisted binaries
    await request(server)
      .post('/api/v1/terminal/exec')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ command: 'ls; id' })
      .expect(400);

    await request(server)
      .post('/api/v1/terminal/exec')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ command: 'cat ../../etc/passwd' })
      .expect(403);

    await request(server)
      .post('/api/v1/terminal/exec')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ command: 'curl https://example.com' })
      .expect(403);

    await request(server)
      .get('/api/v1/terminal/file?path=../escape.txt')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(403);

    // VIEWER cannot execute commands or write files
    await request(server)
      .post('/api/v1/terminal/exec')
      .set('Authorization', `Bearer ${viewerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ command: 'pwd' })
      .expect(403);

    const assistRes = await request(server)
      .post('/api/v1/terminal/ai-assist')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ goal: 'check git repository status' })
      .expect(201);
    expect(assistRes.body.data.suggestedCommand).toContain('git');
  });

  it('handles AI workflow editing, multimodal completion validation, and honest image/video errors when unconfigured', async () => {
    const wfRes = await request(server)
      .post('/api/v1/workflows')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        name: 'AI Editable Flow',
        status: 'draft',
        nodes: [
          {
            id: 'n1',
            type: 'trigger_manual',
            category: 'trigger_nodes',
            label: 'Manual Launch',
            config: {},
            inputPorts: [],
            outputPorts: ['main'],
            posX: 60,
            posY: 120,
            enabled: true,
          },
        ],
        connections: [],
      })
      .expect(201);

    const editRes = await request(server)
      .post('/api/v1/ai/edit-workflow')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        workflowId: wfRes.body.data.id,
        instruction: 'Add human approval review gate before publishing',
        providerKey: 'gemini',
        nodes: wfRes.body.data.activeVersion?.nodes ?? [],
        connections: wfRes.body.data.activeVersion?.connections ?? [],
      })
      .expect(201);
    expect(editRes.body.data.nodes.length).toBe(2);
    expect(editRes.body.data.nodes.some((n: { type: string }) => n.type === 'human_approval')).toBe(true);

    // Image & video endpoints fail honestly when provider key is unconfigured (never fake media URLs)
    await request(server)
      .post('/api/v1/ai/generate-image')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ providerKey: 'gemini', prompt: 'Minimal dark automation circuit' })
      .expect(500);

    await request(server)
      .post('/api/v1/ai/generate-video')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ providerKey: 'gemini', prompt: 'Animated workflow node graph' })
      .expect(500);

    await request(server)
      .get('/api/v1/ai/jobs/nonexistent_job_id')
      .set('Authorization', `Bearer ${ownerToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(404);
  });
});
