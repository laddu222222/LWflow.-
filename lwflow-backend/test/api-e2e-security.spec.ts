import 'reflect-metadata';
import { describe, it, expect, beforeAll, afterAll, vi } from 'vitest';
import { Test } from '@nestjs/testing';
import type { INestApplication } from '@nestjs/common';
import request from 'supertest';
import { signWebhookPayload } from '@lwflow/security';
import { AppModule } from '../apps/api/src/app.module';
import { configureLwflowApp } from '../apps/api/src/main';

describe('LWflow API E2E Journey (12 Steps) & Security Regression Suite', () => {
  let app: INestApplication;
  let server: ReturnType<INestApplication['getHttpServer']>;

  // State shared across the 12-step End-to-End journey
  let accessToken = '';
  let refreshToken = '';
  let workspaceId = '';
  let socialAccountId = '';
  let approvalPolicyId = '';
  let workflowId = '';
  let pausedExecutionId = '';
  let approvalRequestId = '';

  beforeAll(async () => {
    process.env.STORAGE_BACKEND = 'memory';
    process.env.JWT_ACCESS_SECRET = 'e2e-test-access-secret-min-32-characters!!';
    process.env.JWT_REFRESH_SECRET = 'e2e-test-refresh-secret-min-32-characters!';
    process.env.CREDENTIAL_MASTER_KEY = 'e2e-test-vault-master-key-32-characters!';
    process.env.X_CLIENT_ID = 'test_x_oauth_client_id';
    process.env.X_CLIENT_SECRET = 'test_x_oauth_client_secret';
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify({ access_token: 'test-x-access-token', refresh_token: 'test-x-refresh-token', token_type: 'Bearer', expires_in: 3600 }), { status: 200, headers: { 'Content-Type': 'application/json' } })));

    const moduleRef = await Test.createTestingModule({
      imports: [AppModule],
    }).compile();

    app = moduleRef.createNestApplication({ bodyParser: false });
    await configureLwflowApp(app);
    await app.init();
    server = app.getHttpServer();
  });

  afterAll(async () => {
    await app.close();
    vi.unstubAllGlobals();
  });

  it('completes the full 12-step operator automation lifecycle end-to-end', async () => {
    // STEP 1: Register operator account + workspace
    const regRes = await request(server)
      .post('/api/v1/auth/register')
      .send({
        email: 'operator@lwflow.dev',
        password: 'StrongPassword!2026',
        displayName: 'Lead Operator',
        workspaceName: 'Production Studio',
      })
      .expect(201);

    expect(regRes.body.success).toBe(true);
    accessToken = regRes.body.data.accessToken;
    refreshToken = regRes.body.data.refreshToken;
    workspaceId = regRes.body.data.workspace.id;
    expect(accessToken).toBeTruthy();
    expect(workspaceId).toBeTruthy();

    // STEP 2: Verify workspace membership & roles
    const wsRes = await request(server)
      .get('/api/v1/workspaces')
      .set('Authorization', `Bearer ${accessToken}`)
      .expect(200);
    expect(wsRes.body.data).toHaveLength(1);
    expect(wsRes.body.data[0].id).toBe(workspaceId);

    // STEP 3: Connect an authorized X social media account via PKCE OAuth authorize -> callback
    const authUrlRes = await request(server)
      .post('/api/v1/integrations/oauth/authorize')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ providerKey: 'x', redirectUri: 'https://app.lwflow.dev/oauth/callback' })
      .expect(201);

    const stateToken = authUrlRes.body.data.state as string;
    const cbRes = await request(server)
      .post('/api/v1/integrations/oauth/callback')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ state: stateToken, code: 'oauth_code_123456', accountLabel: '@lwflow_official' })
      .expect(201);
    socialAccountId = cbRes.body.data.id;
    const socialCredentialId = cbRes.body.data.credentialId as string;
    expect(cbRes.body.data.providerKey).toBe('x');

    // Replay of consumed single-use OAuth state must be rejected
    await request(server)
      .post('/api/v1/integrations/oauth/callback')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ state: stateToken, code: 'oauth_code_123456' })
      .expect(400);

    // STEP 4: Create Draft workflow
    const wfCreateRes = await request(server)
      .post('/api/v1/workflows')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ name: 'Release Announcement Pipeline', status: 'draft' })
      .expect(201);
    workflowId = wfCreateRes.body.data.id;
    expect(wfCreateRes.body.data.status).toBe('draft');

    // STEP 5 & 6: Configure Human Approval policy + connect nodes in workflow
    const policyRes = await request(server)
      .post('/api/v1/approval-rules')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ name: 'Publish Review Policy', mode: 'human', rules: [] })
      .expect(201);
    approvalPolicyId = policyRes.body.data.id;

    const nodes = [
      { id: 'n1', type: 'trigger_manual', category: 'trigger_nodes', label: 'Manual Launch', config: {}, inputPorts: [], outputPorts: ['main'], posX: 60, posY: 120, enabled: true },
      { id: 'n2', type: 'data_transform', category: 'data_transformation_nodes', label: 'Prepare Copy', config: { mapping: { text: 'LWflow v{{ $json.release }} is now live!' } }, inputPorts: ['main'], outputPorts: ['main'], posX: 240, posY: 120, enabled: true },
      { id: 'n3', type: 'human_approval', category: 'human_approval_nodes', label: 'Operator Approval', config: { policyId: approvalPolicyId, actionType: 'social.publish', riskLevel: 'medium' }, inputPorts: ['main'], outputPorts: ['main', 'rejected'], posX: 420, posY: 120, enabled: true },
      { id: 'n4', type: 'social_publish', category: 'social_media_nodes', label: 'Publish to X', config: { platform: 'x', connectedAccountId: socialAccountId, contentText: 'Announcement: {{ $json.text }}' }, credentialId: socialCredentialId, inputPorts: ['main'], outputPorts: ['main'], posX: 600, posY: 120, enabled: true },
    ];
    const connections = [
      { id: 'e1', sourceId: 'n1', targetId: 'n2', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e2', sourceId: 'n2', targetId: 'n3', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e3', sourceId: 'n3', targetId: 'n4', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
    ];

    const wfUpdateRes = await request(server)
      .patch(`/api/v1/workflows/${workflowId}`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ nodes, connections, changelog: 'Connected 4-node social approval pipeline' })
      .expect(200);
    expect(wfUpdateRes.body.data.currentVersionNo).toBe(2);

    // STEP 7: Test individual node & test_preview workflow
    const nodeTestRes = await request(server)
      .post('/api/v1/node-tests')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        nodeType: 'data_transform',
        config: { mapping: { text: 'LWflow v{{ $json.release }} is now live!' } },
        inputPayload: { release: '2.5' },
      })
      .expect(201);
    expect(nodeTestRes.body.data.output.text).toBe('LWflow v2.5 is now live!');

    const testRunRes = await request(server)
      .post(`/api/v1/executions/workflows/${workflowId}/start`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ mode: 'test_preview', payload: { release: '2.5' } })
      .expect(201);
    expect(testRunRes.body.data.status).toBe('WAITING_APPROVAL');

    // STEP 8: Activate workflow
    const actRes = await request(server)
      .patch(`/api/v1/workflows/${workflowId}`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ status: 'active' })
      .expect(200);
    expect(actRes.body.data.status).toBe('active');

    // STEP 9: Trigger LIVE execution -> pauses in WAITING_APPROVAL
    const liveRunRes = await request(server)
      .post(`/api/v1/executions/workflows/${workflowId}/start`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ mode: 'live', payload: { release: '2.5' } })
      .expect(201);
    pausedExecutionId = liveRunRes.body.data.id;
    expect(liveRunRes.body.data.status).toBe('WAITING_APPROVAL');

    // STEP 10: Approve pending approval -> resumes paused execution to SUCCEEDED
    const approvalsListRes = await request(server)
      .get('/api/v1/approvals?status=PENDING')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    const matchingApproval = (approvalsListRes.body.data as Array<{ id: string; executionId: string | null }>).find(
      (a) => a.executionId === pausedExecutionId,
    );
    expect(matchingApproval).toBeDefined();
    approvalRequestId = matchingApproval!.id;

    await request(server)
      .post(`/api/v1/approvals/${approvalRequestId}/decide`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ decision: 'approved', comment: 'Copy looks great, ship it!' })
      .expect(201);

    // STEP 11: Verify resumed execution succeeded & inspect logs
    const finalExecRes = await request(server)
      .get(`/api/v1/executions/${pausedExecutionId}`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    expect(finalExecRes.body.data.status).toBe('SUCCEEDED');

    const logsRes = await request(server)
      .get(`/api/v1/execution-logs/${pausedExecutionId}`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    expect(Array.isArray(logsRes.body.data)).toBe(true);
    expect(logsRes.body.data.length).toBeGreaterThanOrEqual(3);

    // STEP 12: Recover from workflow failure via diagnosis + Fix Automatically with AI / Fix Manually
    const failWfRes = await request(server)
      .post('/api/v1/workflows')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        name: 'Failing Probe Pipeline',
        status: 'active',
        nodes: [
          { id: 't1', type: 'trigger_manual', category: 'trigger_nodes', label: 'Start', config: {}, inputPorts: [], outputPorts: ['main'], posX: 40, posY: 40, enabled: true },
          { id: 'f1', type: 'testing_assert', category: 'testing_debugging_nodes', label: 'Must Be Approved', config: { expression: 'false' }, inputPorts: ['main'], outputPorts: ['main'], posX: 240, posY: 40, enabled: true },
        ],
        connections: [
          { id: 'fe1', sourceId: 't1', targetId: 'f1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
        ],
      })
      .expect(201);
    const failWfId = failWfRes.body.data.id;

    const failedExecRes = await request(server)
      .post(`/api/v1/executions/workflows/${failWfId}/start`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ mode: 'live', payload: {} })
      .expect(201);
    expect(failedExecRes.body.data.status).toBe('FAILED');
    const failedExecId = failedExecRes.body.data.id;

    const diagRes = await request(server)
      .get(`/api/v1/executions/${failedExecId}/diagnose`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    expect(diagRes.body.data.recoveryOptions).toContain('fix_automatically_with_ai');
    expect(diagRes.body.data.recoveryOptions).toContain('fix_manually');

    // Recover manually by patching assertion expression to true
    const recoverRes = await request(server)
      .post(`/api/v1/executions/${failedExecId}/recover`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ mode: 'fix_manually', manualPatch: { expression: 'true' } })
      .expect(201);
    expect(recoverRes.body.data.retriedExecution.status).toBe('SUCCEEDED');
  });

  it('enforces authentication, cross-workspace isolation, RBAC viewer limits, and token rotation reuse detection', async () => {
    // 1. Unauthenticated access denied (401)
    await request(server).get('/api/v1/workflows').expect(401);
    await request(server).get('/api/v1/credentials').expect(401);

    // 2. Register second user in isolated workspace
    const userBReg = await request(server)
      .post('/api/v1/auth/register')
      .send({
        email: 'outsider@lwflow.dev',
        password: 'OutsiderPass!2026',
        displayName: 'User B',
        workspaceName: 'Workspace B',
      })
      .expect(201);
    const userBToken = userBReg.body.data.accessToken;
    const userBRefresh = userBReg.body.data.refreshToken;

    // Cross-workspace access must return 403 Forbidden
    await request(server)
      .get('/api/v1/workflows')
      .set('Authorization', `Bearer ${userBToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(403);

    // 3. Invite User B as VIEWER in workspaceId, accept invite, verify read allowed & write/credential blocked (403)
    const inviteRes = await request(server)
      .post(`/api/v1/teams/${workspaceId}/invitations`)
      .set('Authorization', `Bearer ${accessToken}`)
      .send({ email: 'outsider@lwflow.dev', role: 'VIEWER' })
      .expect(201);
    const inviteToken = inviteRes.body.data.inviteToken;

    await request(server)
      .post('/api/v1/teams/invitations/accept')
      .set('Authorization', `Bearer ${userBToken}`)
      .send({ token: inviteToken })
      .expect(201);

    await request(server)
      .get('/api/v1/workflows')
      .set('Authorization', `Bearer ${userBToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);

    await request(server)
      .post('/api/v1/workflows')
      .set('Authorization', `Bearer ${userBToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ name: 'Unauthorized Viewer Workflow' })
      .expect(403);

    await request(server)
      .post('/api/v1/credentials')
      .set('Authorization', `Bearer ${userBToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        providerKey: 'github',
        name: 'Viewer Token',
        authType: 'bearer',
        rawSecret: 'ghp_1234567890abcdef',
      })
      .expect(403);

    // 4. Refresh token rotation & reuse detection revoking compromised session family
    const rotatedRes = await request(server)
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: userBRefresh })
      .expect(201);
    const secondRefresh = rotatedRes.body.data.refreshToken;
    expect(secondRefresh).not.toEqual(userBRefresh);

    // Reusing old token triggers family revocation (401)
    await request(server)
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: userBRefresh })
      .expect(401);

    // Subsequent attempt with rotated token must also fail because entire session family was revoked
    await request(server)
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: secondRefresh })
      .expect(401);
  });

  it('protects credential vault secrets, signed webhooks, file uploads, and SSRF-guarded browser tasks', async () => {
    // 1. Credential vault masks secrets and never returns rawSecret
    const credRes = await request(server)
      .post('/api/v1/credentials')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        providerKey: 'stripe',
        name: 'Stripe Secret',
        authType: 'api_key',
        rawSecret: 'sk_live_51SuperSecretValue9876',
      })
      .expect(201);
    expect(credRes.body.data.maskedHint).toBe('••••9876');
    expect(JSON.stringify(credRes.body)).not.toContain('sk_live_51SuperSecretValue9876');

    const credList = await request(server)
      .get('/api/v1/credentials')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(200);
    expect(JSON.stringify(credList.body)).not.toContain('sk_live_51SuperSecretValue9876');

    // 2. Signed webhook ingest + replay protection + secret rotation
    const whRes = await request(server)
      .post('/api/v1/webhooks')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({ workflowId, name: 'Release Hook', rateLimitPerMin: 60 })
      .expect(201);
    const slug = whRes.body.data.slug as string;
    const whSecret = whRes.body.data.secretOnce as string;
    const whId = whRes.body.data.id as string;

    const bodyObj = { release: '2.6.0' };
    const rawBody = JSON.stringify(bodyObj);
    const ts = Math.floor(Date.now() / 1000);
    const sig = signWebhookPayload(rawBody, whSecret, ts);

    await request(server)
      .post(`/api/v1/webhooks/ingest/${slug}`)
      .set('x-lwflow-signature', sig)
      .set('x-lwflow-timestamp', String(ts))
      .set('x-lwflow-delivery-id', 'deliv_unique_1')
      .send(bodyObj)
      .expect(201);

    // Duplicate deliveryId rejected as replay (409)
    await request(server)
      .post(`/api/v1/webhooks/ingest/${slug}`)
      .set('x-lwflow-signature', sig)
      .set('x-lwflow-timestamp', String(ts))
      .set('x-lwflow-delivery-id', 'deliv_unique_1')
      .send(bodyObj)
      .expect(409);

    // Rotate secret -> old secret rejected with 403 Forbidden
    await request(server)
      .post(`/api/v1/webhooks/${whId}/rotate-secret`)
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .expect(201);

    await request(server)
      .post(`/api/v1/webhooks/ingest/${slug}`)
      .set('x-lwflow-signature', sig)
      .set('x-lwflow-timestamp', String(ts))
      .set('x-lwflow-delivery-id', 'deliv_unique_2')
      .send(bodyObj)
      .expect(403);

    // 3. File upload magic-byte spoofing rejection vs valid PDF
    await request(server)
      .post('/api/v1/files')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        filename: 'fake.pdf',
        mimeType: 'application/pdf',
        contentBase64: Buffer.from('MZ_fake_executable').toString('base64'),
      })
      .expect(400);

    const validPdf = await request(server)
      .post('/api/v1/files')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        filename: 'report.pdf',
        mimeType: 'application/pdf',
        contentBase64: Buffer.from('%PDF-1.7\nHello LWflow').toString('base64'),
      })
      .expect(201);
    expect(validPdf.body.data.mimeType).toBe('application/pdf');

    // 4. Browser task SSRF, CAPTCHA refusal (403) & consequential action approval enforcement
    await request(server)
      .post('/api/v1/browser/tasks')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        url: 'http://169.254.169.254/latest/meta-data/',
        actions: [{ type: 'navigate', consequential: false }],
      })
      .expect(403);

    await request(server)
      .post('/api/v1/browser/tasks')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        url: 'https://example.com/login',
        actions: [{ type: 'click', selector: '#captcha-bypass', consequential: false }],
      })
      .expect(403);

    const pendingBrowser = await request(server)
      .post('/api/v1/browser/tasks')
      .set('Authorization', `Bearer ${accessToken}`)
      .set('x-workspace-id', workspaceId)
      .send({
        url: 'https://example.com/checkout',
        actions: [{ type: 'click', selector: '#confirm-order', consequential: true }],
      })
      .expect(201);
    expect(pendingBrowser.body.data.status).toBe('waiting_approval');
  });
});
