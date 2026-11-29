import {
  Injectable,
  Inject,
  NotFoundException,
  BadRequestException,
  ConflictException,
  ForbiddenException,
} from '@nestjs/common';
import cronParser from 'cron-parser';
import {
  decryptSecret,
  encryptSecret,
  generateOpaqueToken,
  hashOpaqueToken,
  signWebhookPayload,
  validateSafeOutboundUrl,
  verifyWebhookSignature,
  redactSecrets,
} from '@lwflow/security';
import { createId, sha256Hex } from '@lwflow/utilities';
import { loadAppConfig } from '../../config/env.config';
import { DataStoreService } from '../../database/store.service';
import { ExecutionsService } from '../executions/executions.service';
import { ApprovalsService } from '../approvals/approvals.service';

const ALLOWED_UPLOAD_MIMES = new Set([
  'image/png',
  'image/jpeg',
  'image/webp',
  'application/pdf',
  'text/plain',
  'application/json',
  'video/mp4',
  'audio/mpeg',
]);

function detectContentMismatch(mimeType: string, buf: Buffer): string | null {
  if (buf.length === 0) return 'Uploaded file cannot be empty.';
  if (buf.length > 15 * 1024 * 1024) return 'File exceeds maximum 15MB upload limit.';
  const asciiHead = buf.subarray(0, 64).toString('utf8').toLowerCase();
  if (asciiHead.includes('<script') || buf.subarray(0, 2).toString('ascii') === 'MZ' || (buf[0] === 0x7f && buf.subarray(1, 4).toString('ascii') === 'ELF')) {
    return 'Executable or active HTML script content rejected.';
  }
  if (mimeType === 'image/png' && !(buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47)) {
    return 'File magic bytes do not match image/png.';
  }
  if (mimeType === 'image/jpeg' && !(buf[0] === 0xff && buf[1] === 0xd8)) {
    return 'File magic bytes do not match image/jpeg.';
  }
  if (mimeType === 'application/pdf' && buf.subarray(0, 4).toString('ascii') !== '%PDF') {
    return 'File magic bytes do not match application/pdf.';
  }
  return null;
}

@Injectable()
export class OperationsService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(ExecutionsService) private readonly executions: ExecutionsService,
    @Inject(ApprovalsService) private readonly approvals: ApprovalsService,
  ) {}

  // ==================== SCHEDULES ====================
  listSchedules(workspaceId: string) {
    return Array.from(this.store.schedules.values()).filter((s) => s.workspaceId === workspaceId);
  }

  createSchedule(input: {
    workspaceId: string;
    actorUserId: string;
    workflowId: string;
    name: string;
    cronExpression?: string;
    runAt?: string;
    timezone: string;
    misfirePolicy: 'skip' | 'run_once';
    enabled: boolean;
  }) {
    const wf = this.store.workflows.get(input.workflowId);
    if (!wf || wf.workspaceId !== input.workspaceId) throw new NotFoundException('Workflow not found.');
    if (!input.cronExpression && !input.runAt) {
      throw new BadRequestException('Either cronExpression or runAt is required.');
    }

    let nextRunAt: Date | null = input.runAt ? new Date(input.runAt) : null;
    if (input.cronExpression) {
      try {
        const interval = cronParser.parseExpression(input.cronExpression, { tz: input.timezone });
        nextRunAt = interval.next().toDate();
      } catch (err) {
        throw new BadRequestException(`Invalid cron expression or timezone: ${err instanceof Error ? err.message : String(err)}`);
      }
    }

    const id = createId('sch');
    const sched = {
      id,
      workspaceId: input.workspaceId,
      workflowId: input.workflowId,
      name: input.name.trim(),
      cronExpression: input.cronExpression ?? null,
      runAt: input.runAt ? new Date(input.runAt) : null,
      timezone: input.timezone,
      misfirePolicy: input.misfirePolicy,
      enabled: input.enabled,
      nextRunAt,
      lastRunAt: null,
      createdAt: new Date(),
    };
    this.store.schedules.set(id, sched);
    return sched;
  }

  // ==================== WEBHOOKS ====================
  listWebhooks(workspaceId: string) {
    return Array.from(this.store.webhooks.values())
      .filter((w) => w.workspaceId === workspaceId)
      .map(({ secretHash: _h, secretEncrypted: _e, ...safe }) => safe);
  }

  createWebhook(input: { workspaceId: string; actorUserId: string; workflowId?: string; name: string; rateLimitPerMin: number }) {
    const cfg = loadAppConfig();
    const rawSecret = `whsec_${generateOpaqueToken(24)}`;
    const id = createId('wh');
    const slug = `whk_${generateOpaqueToken(10).toLowerCase()}`;
    const entity = {
      id,
      workspaceId: input.workspaceId,
      workflowId: input.workflowId ?? null,
      name: input.name.trim(),
      slug,
      secretHash: hashOpaqueToken(rawSecret),
      secretEncrypted: encryptSecret(rawSecret, cfg.vaultMasterKey, cfg.CREDENTIAL_VAULT_KEY_VERSION),
      rateLimitPerMin: input.rateLimitPerMin,
      enabled: true,
      lastRotatedAt: new Date(),
      createdAt: new Date(),
    };
    this.store.webhooks.set(id, entity);
    return {
      id,
      slug,
      signingAlgorithm: 'hmac-sha256',
      secretOnce: rawSecret,
    };
  }

  rotateWebhookSecret(workspaceId: string, webhookId: string, actorUserId: string) {
    const wh = this.store.webhooks.get(webhookId);
    if (!wh || wh.workspaceId !== workspaceId) throw new NotFoundException('Webhook not found.');
    const cfg = loadAppConfig();
    const nextSecret = `whsec_${generateOpaqueToken(24)}`;
    wh.secretHash = hashOpaqueToken(nextSecret);
    wh.secretEncrypted = encryptSecret(nextSecret, cfg.vaultMasterKey, cfg.CREDENTIAL_VAULT_KEY_VERSION);
    wh.lastRotatedAt = new Date();
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'webhook.secret_rotated',
      resourceType: 'webhook',
      resourceId: webhookId,
      metadata: {},
    });
    return { id: wh.id, slug: wh.slug, secretOnce: nextSecret, rotatedAt: wh.lastRotatedAt };
  }

  async ingestWebhookEvent(input: {
    slug: string;
    rawBody: string;
    payload: Record<string, unknown>;
    signatureHeader?: string;
    timestampHeader?: string;
    deliveryIdHeader?: string;
  }) {
    const wh = Array.from(this.store.webhooks.values()).find((w) => w.slug === input.slug);
    if (!wh || !wh.enabled) throw new NotFoundException('Webhook endpoint not found or disabled.');

    const timestampSec = Number(input.timestampHeader);
    if (!input.signatureHeader || !Number.isFinite(timestampSec) || !input.deliveryIdHeader) {
      throw new ForbiddenException('Missing required webhook HMAC signature, timestamp, or delivery-id headers.');
    }

    // Replay protection: delivery key must be unique per webhook
    const replayKey = `${wh.id}:${input.deliveryIdHeader}`;
    if (this.store.webhookDeliveries.has(replayKey)) {
      throw new ConflictException('Webhook delivery replay detected; event already processed.');
    }

    const cfg = loadAppConfig();
    const secret = decryptSecret(wh.secretEncrypted, cfg.vaultMasterKey);
    const sigCheck = verifyWebhookSignature(input.rawBody, secret, input.signatureHeader, timestampSec, 300);
    if (!sigCheck.valid) {
      this.store.webhookDeliveries.set(replayKey, {
        id: createId('whd'),
        webhookId: wh.id,
        deliveryKey: input.deliveryIdHeader,
        statusCode: 403,
        verified: false,
        payload: {},
        createdAt: new Date(),
      });
      throw new ForbiddenException(sigCheck.reason || 'Invalid webhook signature.');
    }

    const delivery = {
      id: createId('whd'),
      webhookId: wh.id,
      deliveryKey: input.deliveryIdHeader,
      statusCode: 202,
      verified: true,
      payload: input.payload,
      createdAt: new Date(),
    };
    this.store.webhookDeliveries.set(replayKey, delivery);

    let executionId: string | null = null;
    if (wh.workflowId) {
      const exec = await this.executions.startExecution({
        workspaceId: wh.workspaceId,
        workflowId: wh.workflowId,
        actorUserId: 'system_webhook',
        triggerType: 'webhook',
        mode: 'LIVE',
        payload: input.payload,
        idempotencyKey: `wh_${wh.id}_${input.deliveryIdHeader}`,
      });
      executionId = exec.id;
    }

    return { accepted: true, deliveryId: input.deliveryIdHeader, executionId };
  }

  // ==================== BROWSER AUTOMATION ====================
  submitBrowserTask(input: {
    workspaceId: string;
    actorUserId: string;
    url: string;
    actions: Array<{ type: string; selector?: string; value?: string; waitMs?: number; consequential?: boolean }>;
    approvalId?: string;
  }) {
    const check = validateSafeOutboundUrl(input.url, { requireHttps: true });
    if (!check.ok) {
      throw new ForbiddenException(`SSRF policy blocked browser task: ${check.reason}`);
    }

    const serializedActions = JSON.stringify(input.actions).toLowerCase();
    if (serializedActions.includes('captcha') || serializedActions.includes('paywall')) {
      throw new ForbiddenException('Bypassing CAPTCHA or paywall protections is strictly prohibited.');
    }

    const hasConsequential = input.actions.some((a) => a.consequential || a.value?.toLowerCase().includes('purchase'));
    if (hasConsequential && !input.approvalId) {
      const gate = this.approvals.evaluateApprovalGate({
        workspaceId: input.workspaceId,
        title: `Consequential browser action on ${check.parsed.hostname}`,
        actionType: 'browser.consequential_submit',
        riskLevel: 'high',
        payload: { url: check.parsed.toString(), actions: input.actions },
        requestedById: input.actorUserId,
      });
      const id = createId('brw');
      const task = {
        id,
        workspaceId: input.workspaceId,
        url: check.parsed.toString(),
        actions: input.actions,
        status: 'waiting_approval' as const,
        result: { approvalRequestId: gate.request.id },
        errorMessage: null,
        createdAt: new Date(),
      };
      this.store.browserTasks.set(id, task);
      return task;
    }

    const id = createId('brw');
    const task = {
      id,
      workspaceId: input.workspaceId,
      url: check.parsed.toString(),
      actions: input.actions,
      status: 'queued' as const,
      result: {
        runtime: 'playwright_worker',
        ssrfVerified: true,
        sandboxedSession: true,
        note: 'Queued for isolated Playwright browser-worker container execution.',
      },
      errorMessage: null,
      createdAt: new Date(),
    };
    this.store.browserTasks.set(id, task);
    return task;
  }

  // ==================== MCP & CUSTOM INTEGRATIONS ====================
  listMcpServers(workspaceId: string) {
    return Array.from(this.store.mcpServers.values()).filter((m) => m.workspaceId === workspaceId);
  }

  async registerMcpServer(input: {
    workspaceId: string;
    name: string;
    endpointUrl: string;
    transport: 'streamable_http' | 'sse';
    authMode: 'none' | 'bearer' | 'api_key' | 'oauth';
    requiresApproval: boolean;
  }) {
    const check = validateSafeOutboundUrl(input.endpointUrl, { requireHttps: true });
    if (!check.ok) {
      throw new ForbiddenException(`SSRF policy blocked MCP endpoint: ${check.reason}`);
    }
    const id = createId('mcp');
    const server = {
      id,
      workspaceId: input.workspaceId,
      name: input.name.trim(),
      endpointUrl: check.parsed.toString(),
      transport: input.transport,
      authMode: input.authMode,
      credentialId: null,
      requiresApproval: input.requiresApproval,
      status: 'untested' as const,
      discoveredTools: [],
      resourcesCount: 0,
      promptsCount: 0,
      lastError: null,
      lastSyncedAt: null,
      createdAt: new Date(),
    };
    this.store.mcpServers.set(id, server);
    return server;
  }

  async discoverMcpServer(workspaceId: string, serverId: string) {
    const server = this.store.mcpServers.get(serverId);
    if (!server || server.workspaceId !== workspaceId) throw new NotFoundException('MCP server not found.');
    const check = validateSafeOutboundUrl(server.endpointUrl, { requireHttps: true });
    if (!check.ok) throw new ForbiddenException(`SSRF policy blocked MCP endpoint: ${check.reason}`);

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 12000);
    try {
      const initRes = await fetch(check.parsed.toString(), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
        body: JSON.stringify({
          jsonrpc: '2.0',
          id: 1,
          method: 'initialize',
          params: {
            protocolVersion: '2025-03-26',
            capabilities: {},
            clientInfo: { name: 'lwflow-backend', version: '1.0.0' },
          },
        }),
        signal: controller.signal,
      });
      if (!initRes.ok) {
        server.status = 'error';
        server.lastError = `MCP initialize HTTP ${initRes.status}`;
        server.lastSyncedAt = new Date();
        return server;
      }

      const toolsRes = await fetch(check.parsed.toString(), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
        body: JSON.stringify({ jsonrpc: '2.0', id: 2, method: 'tools/list', params: {} }),
        signal: controller.signal,
      });
      if (toolsRes.ok) {
        const json = (await toolsRes.json()) as {
          result?: { tools?: Array<{ name: string; description?: string; inputSchema?: Record<string, unknown> }> };
        };
        server.discoveredTools = (json.result?.tools ?? []).slice(0, 50).map((t) => ({
          name: String(t.name),
          description: String(t.description ?? ''),
          inputSchema: t.inputSchema ?? {},
        }));
      }
      server.status = 'connected';
      server.lastError = null;
      server.lastSyncedAt = new Date();
      return server;
    } catch (err) {
      server.status = 'error';
      server.lastError = err instanceof Error ? err.message : String(err);
      server.lastSyncedAt = new Date();
      return server;
    } finally {
      clearTimeout(timer);
    }
  }

  deleteMcpServer(workspaceId: string, serverId: string) {
    const server = this.store.mcpServers.get(serverId);
    if (!server || server.workspaceId !== workspaceId) throw new NotFoundException('MCP server not found.');
    this.store.mcpServers.delete(serverId);
    return { deleted: true, serverId };
  }

  listCustomIntegrations(workspaceId: string) {
    return Array.from(this.store.customIntegrations.values()).filter((c) => c.workspaceId === workspaceId);
  }

  createCustomIntegration(input: {
    workspaceId: string;
    name: string;
    description: string;
    connectorType: 'rest_api' | 'graphql' | 'incoming_webhook' | 'outgoing_webhook' | 'custom_node';
    baseUrl: string;
    httpMethod: string;
    authType: string;
    headers: Record<string, string>;
    samplePayload: string;
    published: boolean;
  }) {
    if (input.baseUrl) {
      const check = validateSafeOutboundUrl(input.baseUrl, { requireHttps: true });
      if (!check.ok) throw new ForbiddenException(`SSRF policy blocked custom integration baseUrl: ${check.reason}`);
    }
    const id = createId('cst');
    const item = {
      id,
      workspaceId: input.workspaceId,
      name: input.name.trim(),
      description: input.description,
      connectorType: input.connectorType,
      baseUrl: input.baseUrl,
      httpMethod: input.httpMethod,
      authType: input.authType,
      credentialId: null,
      headers: input.headers,
      samplePayload: input.samplePayload,
      published: input.published,
      version: 1,
      createdAt: new Date(),
    };
    this.store.customIntegrations.set(id, item);
    return item;
  }

  async testCustomIntegration(workspaceId: string, integrationId: string) {
    const item = this.store.customIntegrations.get(integrationId);
    if (!item || item.workspaceId !== workspaceId) throw new NotFoundException('Custom integration not found.');
    if (!item.baseUrl) {
      throw new BadRequestException('Custom integration requires a baseUrl before running a live test.');
    }
    const check = validateSafeOutboundUrl(item.baseUrl, { requireHttps: true });
    if (!check.ok) throw new ForbiddenException(`SSRF policy blocked test target: ${check.reason}`);

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 12000);
    const started = Date.now();
    try {
      const res = await fetch(check.parsed.toString(), {
        method: item.httpMethod || 'GET',
        headers: { Accept: 'application/json', ...item.headers },
        body: ['POST', 'PUT', 'PATCH'].includes(item.httpMethod.toUpperCase()) ? item.samplePayload || '{}' : undefined,
        signal: controller.signal,
      });
      const body = redactSecrets((await res.text()).slice(0, 4000));
      return {
        integrationId,
        ok: res.ok,
        statusCode: res.status,
        durationMs: Date.now() - started,
        responsePreview: body,
      };
    } catch (err) {
      return {
        integrationId,
        ok: false,
        statusCode: 0,
        durationMs: Date.now() - started,
        errorMessage: err instanceof Error ? err.message : String(err),
      };
    } finally {
      clearTimeout(timer);
    }
  }

  publishCustomIntegration(workspaceId: string, integrationId: string) {
    const item = this.store.customIntegrations.get(integrationId);
    if (!item || item.workspaceId !== workspaceId) throw new NotFoundException('Custom integration not found.');
    item.published = true;
    item.version += 1;
    return item;
  }

  // ==================== FILES & MEDIA (S3 CONTRACT + SIGNED DOWNLOAD TOKEN + VALIDATION) ====================
  uploadFile(input: {
    workspaceId: string;
    actorUserId: string;
    filename: string;
    mimeType: string;
    contentBase64: string;
  }) {
    if (!ALLOWED_UPLOAD_MIMES.has(input.mimeType)) {
      throw new BadRequestException(`Unsupported MIME type "${input.mimeType}".`);
    }
    const buf = Buffer.from(input.contentBase64, 'base64');
    const contentErr = detectContentMismatch(input.mimeType, buf);
    if (contentErr) {
      throw new BadRequestException(contentErr);
    }

    const cfg = loadAppConfig();
    const id = createId('file');
    const safeName = input.filename.replace(/[^a-zA-Z0-9._-]/g, '_').slice(0, 100);
    const storageKey = `${input.workspaceId}/${id}/${safeName}`;
    const file = {
      id,
      workspaceId: input.workspaceId,
      uploadedById: input.actorUserId,
      filename: safeName,
      mimeType: input.mimeType,
      sizeBytes: buf.length,
      sha256: sha256Hex(buf),
      storageKey,
      bucket: cfg.S3_BUCKET,
      contentBase64: input.contentBase64,
      createdAt: new Date(),
    };
    this.store.uploadedFiles.set(id, file);
    const { contentBase64: _b, ...metadata } = file;
    return metadata;
  }

  listFiles(workspaceId: string) {
    return Array.from(this.store.uploadedFiles.values())
      .filter((f) => f.workspaceId === workspaceId)
      .map(({ contentBase64: _b, ...metadata }) => metadata);
  }

  getFileDownloadGrant(workspaceId: string, fileId: string) {
    const f = this.store.uploadedFiles.get(fileId);
    if (!f || f.workspaceId !== workspaceId) throw new NotFoundException('File not found.');
    const cfg = loadAppConfig();
    const exp = Math.floor(Date.now() / 1000) + 300;
    const sig = signWebhookPayload(`${fileId}:${exp}`, cfg.webhookMasterSecret, exp);
    return {
      fileId: f.id,
      filename: f.filename,
      mimeType: f.mimeType,
      expiresAtUnix: exp,
      downloadUrl: `${cfg.API_PREFIX}/files/download/${f.id}?exp=${exp}&sig=${sig}`,
    };
  }

  resolveFileBySignedToken(fileId: string, expRaw?: string, sig?: string) {
    const f = this.store.uploadedFiles.get(fileId);
    if (!f) throw new NotFoundException('File not found.');
    const exp = Number(expRaw);
    if (!sig || !Number.isFinite(exp) || exp < Math.floor(Date.now() / 1000)) {
      throw new ForbiddenException('Signed download URL is invalid or expired.');
    }
    const cfg = loadAppConfig();
    const expected = signWebhookPayload(`${fileId}:${exp}`, cfg.webhookMasterSecret, exp);
    if (sig !== expected) {
      throw new ForbiddenException('Signed download signature mismatch.');
    }
    return {
      filename: f.filename,
      mimeType: f.mimeType,
      sizeBytes: f.sizeBytes,
      contentBase64: f.contentBase64 ?? '',
    };
  }

  deleteFile(workspaceId: string, fileId: string) {
    const f = this.store.uploadedFiles.get(fileId);
    if (!f || f.workspaceId !== workspaceId) throw new NotFoundException('File not found.');
    this.store.uploadedFiles.delete(fileId);
    return { deleted: true, fileId };
  }

  // ==================== NOTIFICATIONS, ANALYTICS, DEVELOPER KEYS & SETTINGS ====================
  listNotifications(workspaceId: string, userId: string, unreadOnly = false, page?: number, pageSize?: number) {
    const items = Array.from(this.store.notifications.values())
      .filter((n) => n.workspaceId === workspaceId && n.userId === userId && (!unreadOnly || !n.readAt))
      .sort((a, b) => b.createdAt.getTime() - a.createdAt.getTime());
    if (page && pageSize) {
      const start = Math.max(0, (page - 1) * pageSize);
      return items.slice(start, start + pageSize);
    }
    return items;
  }

  markNotificationRead(workspaceId: string, userId: string, notificationId: string) {
    const n = this.store.notifications.get(notificationId);
    if (!n || n.workspaceId !== workspaceId || n.userId !== userId) {
      throw new NotFoundException('Notification not found.');
    }
    if (!n.readAt) n.readAt = new Date();
    return n;
  }

  markNotificationsRead(workspaceId: string, userId: string) {
    const now = new Date();
    for (const n of this.store.notifications.values()) {
      if (n.workspaceId === workspaceId && n.userId === userId && !n.readAt) {
        n.readAt = now;
      }
    }
    return { updated: true };
  }

  getNotificationPreferences(userId: string) {
    return (
      this.store.notificationPrefs.get(userId) ?? {
        userId,
        inAppEnabled: true,
        pushEnabled: true,
        emailEnabled: false,
        approvalsOnly: false,
        failuresOnly: false,
      }
    );
  }

  updateNotificationPreferences(
    userId: string,
    patch: Partial<{ inAppEnabled: boolean; pushEnabled: boolean; emailEnabled: boolean; approvalsOnly: boolean; failuresOnly: boolean }>,
  ) {
    const current = this.getNotificationPreferences(userId);
    const updated = { ...current, ...patch, userId };
    this.store.notificationPrefs.set(userId, updated);
    return updated;
  }

  listApiKeys(workspaceId: string) {
    return Array.from(this.store.apiKeys.values())
      .filter((k) => k.workspaceId === workspaceId && !k.revokedAt)
      .map(({ keyHash: _h, ...safe }) => safe);
  }

  createApiKey(input: { workspaceId: string; actorUserId: string; name: string; scopes: string[] }) {
    const rawKey = `lwk_${generateOpaqueToken(24)}`;
    const id = createId('key');
    const key = {
      id,
      workspaceId: input.workspaceId,
      name: input.name.trim(),
      prefix: rawKey.slice(0, 10),
      keyHash: hashOpaqueToken(rawKey),
      scopes: input.scopes,
      createdById: input.actorUserId,
      lastUsedAt: null,
      revokedAt: null,
      createdAt: new Date(),
    };
    this.store.apiKeys.set(id, key);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'developer.api_key_created',
      resourceType: 'workspace_api_key',
      resourceId: id,
      metadata: { prefix: key.prefix, scopes: key.scopes },
    });
    return {
      id: key.id,
      name: key.name,
      prefix: key.prefix,
      scopes: key.scopes,
      secretOnce: rawKey,
      createdAt: key.createdAt,
    };
  }

  revokeApiKey(workspaceId: string, actorUserId: string, keyId: string) {
    const key = this.store.apiKeys.get(keyId);
    if (!key || key.workspaceId !== workspaceId) throw new NotFoundException('API key not found.');
    key.revokedAt = new Date();
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'developer.api_key_revoked',
      resourceType: 'workspace_api_key',
      resourceId: keyId,
      metadata: { prefix: key.prefix },
    });
    return { revoked: true, keyId };
  }

  getWorkspaceSettings(workspaceId: string) {
    const ws = this.store.workspaces.get(workspaceId);
    if (!ws) throw new NotFoundException('Workspace not found.');
    return {
      workspaceId: ws.id,
      name: ws.name,
      environment: ws.environment,
      settings: ws.settings,
    };
  }

  updateWorkspaceSettings(workspaceId: string, actorUserId: string, settingsPatch: Record<string, unknown>) {
    const ws = this.store.workspaces.get(workspaceId);
    if (!ws) throw new NotFoundException('Workspace not found.');
    ws.settings = { ...ws.settings, ...settingsPatch };
    ws.updatedAt = new Date();
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'settings.workspace_updated',
      resourceType: 'workspace',
      resourceId: workspaceId,
      metadata: { updatedKeys: Object.keys(settingsPatch) },
    });
    return { workspaceId: ws.id, settings: ws.settings };
  }

  getAnalyticsOverview(workspaceId: string) {
    const execs = Array.from(this.store.executions.values()).filter((e) => e.workspaceId === workspaceId);
    const workflows = Array.from(this.store.workflows.values()).filter((w) => w.workspaceId === workspaceId);
    const approvals = Array.from(this.store.approvalRequests.values()).filter((a) => a.workspaceId === workspaceId);
    const aiRecords = this.store.aiUsage.filter((u) => u.workspaceId === workspaceId);
    const social = Array.from(this.store.socialPosts.values()).filter((s) => s.workspaceId === workspaceId);

    const succeeded = execs.filter((e) => e.status === 'SUCCEEDED').length;
    const failed = execs.filter((e) => e.status === 'FAILED').length;
    const avgDurationMs = execs.length
      ? Math.round(execs.reduce((acc, e) => acc + (e.durationMs ?? 0), 0) / execs.length)
      : 0;

    return {
      workflows: {
        total: workflows.length,
        active: workflows.filter((w) => w.status === 'active').length,
      },
      executions: {
        total: execs.length,
        succeeded,
        failed,
        waitingApproval: execs.filter((e) => e.status === 'WAITING_APPROVAL').length,
        successRate: execs.length ? Number(((succeeded / execs.length) * 100).toFixed(1)) : 0,
        avgDurationMs,
      },
      approvals: {
        total: approvals.length,
        pending: approvals.filter((a) => a.status === 'PENDING').length,
        approved: approvals.filter((a) => a.status === 'APPROVED' || a.status === 'EDITED_AND_APPROVED').length,
        rejected: approvals.filter((a) => a.status === 'REJECTED').length,
      },
      aiUsage: {
        totalRequests: aiRecords.length,
        totalTokens: aiRecords.reduce((acc, u) => acc + u.totalTokens, 0),
        estimatedCostUsd: Number(aiRecords.reduce((acc, u) => acc + (u.estimatedCostUsd ?? 0), 0).toFixed(4)),
      },
      socialPublishing: {
        totalPosts: social.length,
        waitingForApproval: social.filter((s) => s.status === 'waiting_for_approval').length,
      },
      auditEventCount: this.store.auditLogs.filter((a) => a.workspaceId === workspaceId).length,
    };
  }

  getAuditLogs(workspaceId: string, page?: number, pageSize?: number) {
    const items = this.store.auditLogs.filter((a) => a.workspaceId === workspaceId);
    if (page && pageSize) {
      const start = Math.max(0, (page - 1) * pageSize);
      return items.slice(start, start + pageSize);
    }
    return items.slice(0, 200);
  }
}
