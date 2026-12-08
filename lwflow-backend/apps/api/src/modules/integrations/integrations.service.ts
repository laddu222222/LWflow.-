import { Injectable, Inject, BadRequestException, NotFoundException } from '@nestjs/common';
import { defaultIntegrationCatalog } from '@lwflow/integration-sdk';
import { generateOpaqueToken, generatePkcePair, validateSafeOutboundUrl } from '@lwflow/security';
import { createId } from '@lwflow/utilities';
import { DataStoreService } from '../../database/store.service';
import { CredentialsService } from '../credentials/credentials.service';

@Injectable()
export class IntegrationsService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(CredentialsService) private readonly credentials: CredentialsService,
  ) {}

  listProviders(category?: string) {
    return defaultIntegrationCatalog.list(category);
  }

  getProvider(providerKey: string) {
    const provider = defaultIntegrationCatalog.get(providerKey);
    if (!provider) throw new NotFoundException(`Integration provider "${providerKey}" not found.`);
    return provider;
  }

  listConnectedAccounts(workspaceId: string, category?: string) {
    return Array.from(this.store.connectedAccounts.values())
      .filter((a) => a.workspaceId === workspaceId)
      .filter((a) => {
        if (!category) return true;
        return defaultIntegrationCatalog.get(a.providerKey)?.category === category;
      });
  }

  connectDirectCredentialAccount(input: {
    workspaceId: string;
    actorUserId: string;
    providerKey: string;
    accountLabel: string;
    accountType?: string;
    authType: 'bearer' | 'api_key' | 'basic' | 'bot_token' | 'hmac' | 'oauth2';
    rawSecret: string;
    scopes: string[];
    externalAccountId?: string;
  }) {
    const spec = defaultIntegrationCatalog.get(input.providerKey);
    if (!spec) {
      throw new BadRequestException(`Unknown provider "${input.providerKey}".`);
    }
    const cred = this.credentials.createCredential({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      providerKey: input.providerKey,
      name: `${spec.displayName} — ${input.accountLabel}`,
      authType: input.authType,
      rawSecret: input.rawSecret,
      scopes: input.scopes.length ? input.scopes : spec.oauthConfig?.defaultScopes ?? [],
    });

    const id = createId('acc');
    const account = {
      id,
      workspaceId: input.workspaceId,
      providerKey: input.providerKey,
      credentialId: cred.id,
      externalAccountId: input.externalAccountId ?? null,
      accountLabel: input.accountLabel.trim(),
      accountType: input.accountType ?? 'standard',
      status: 'connected' as const,
      scopes: cred.scopes,
      metadata: { providerVersion: spec.version },
      lastCheckedAt: new Date(),
      createdAt: new Date(),
    };
    this.store.connectedAccounts.set(id, account);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'integration.account_connected',
      resourceType: 'connected_account',
      resourceId: id,
      metadata: { providerKey: input.providerKey },
    });
    return account;
  }

  startOAuthAuthorization(input: {
    workspaceId: string;
    userId: string;
    providerKey: string;
    redirectUri: string;
    scopes?: string[];
  }) {
    const spec = this.getProvider(input.providerKey);
    if (!spec.oauthConfig) {
      throw new BadRequestException(`Provider "${input.providerKey}" does not use OAuth 2.0.`);
    }
    const uriCheck = validateSafeOutboundUrl(input.redirectUri, { allowPrivateInDev: true });
    if (!uriCheck.ok) {
      throw new BadRequestException(`Invalid redirectUri: ${uriCheck.reason}`);
    }

    const { codeVerifier, codeChallenge } = generatePkcePair();
    const stateToken = generateOpaqueToken(24);
    const stateId = createId('oauth');
    const scopes = input.scopes?.length ? input.scopes : spec.oauthConfig.defaultScopes;

    this.store.oauthStates.set(stateToken, {
      id: stateId,
      workspaceId: input.workspaceId,
      userId: input.userId,
      providerKey: input.providerKey,
      stateToken,
      codeVerifier,
      redirectUri: input.redirectUri,
      scopes,
      expiresAt: new Date(Date.now() + 10 * 60 * 1000),
      consumedAt: null,
    });

    const url = new URL(spec.oauthConfig.authorizeUrl);
    url.searchParams.set('response_type', 'code');
    url.searchParams.set('state', stateToken);
    url.searchParams.set('redirect_uri', input.redirectUri);
    url.searchParams.set('scope', scopes.join(' '));
    // Google requires offline access to issue refresh tokens for server-side
    // integrations. Request explicit consent only for the Google OAuth flow.
    if (input.providerKey === 'gmail' || input.providerKey === 'youtube') {
      url.searchParams.set('access_type', 'offline');
      url.searchParams.set('prompt', 'consent');
    }
    if (spec.oauthConfig.pkceRequired) {
      url.searchParams.set('code_challenge', codeChallenge);
      url.searchParams.set('code_challenge_method', 'S256');
    }

    return {
      authorizationUrl: url.toString(),
      state: stateToken,
      pkceEnabled: spec.oauthConfig.pkceRequired,
      expiresInSeconds: 600,
    };
  }

  async completeOAuthCallback(input: {
    state: string;
    code: string;
    accountLabel?: string;
  }) {
    const oauthState = this.store.oauthStates.get(input.state);
    if (!oauthState || oauthState.consumedAt || oauthState.expiresAt.getTime() <= Date.now()) {
      throw new BadRequestException('Invalid, expired, or replayed OAuth state token.');
    }
    if (!input.code.trim()) {
      throw new BadRequestException('Authorization code is required.');
    }

    const provider = this.getProvider(oauthState.providerKey);
    const oauth = provider.oauthConfig;
    if (!oauth) throw new BadRequestException('OAuth configuration is unavailable for this provider.');

    const envPrefix = oauthState.providerKey.toUpperCase().replace(/[^A-Z0-9]/g, '_');
    const clientId = process.env[`${envPrefix}_CLIENT_ID`];
    const clientSecret = process.env[`${envPrefix}_CLIENT_SECRET`];
    if (!clientId || !clientSecret) {
      throw new BadRequestException(
        `OAuth client credentials (${envPrefix}_CLIENT_ID / ${envPrefix}_CLIENT_SECRET) are not configured on this server.`,
      );
    }

    // Consume before network I/O so a callback cannot be replayed concurrently.
    oauthState.consumedAt = new Date();
    const tokenUrlCheck = validateSafeOutboundUrl(oauth.tokenUrl);
    if (!tokenUrlCheck.ok) {
      throw new BadRequestException(`OAuth token endpoint rejected: ${tokenUrlCheck.reason}`);
    }

    const form = new URLSearchParams({
      grant_type: 'authorization_code',
      client_id: clientId,
      client_secret: clientSecret,
      code: input.code,
      redirect_uri: oauthState.redirectUri,
    });
    if (oauth.pkceRequired) form.set('code_verifier', oauthState.codeVerifier);

    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 12000);
    let tokenPayload: Record<string, unknown>;
    try {
      const response = await fetch(oauth.tokenUrl, {
        method: 'POST',
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: form.toString(),
        signal: controller.signal,
        redirect: 'error',
      });
      const raw = await response.text();
      let parsed: unknown;
      try { parsed = JSON.parse(raw); } catch { parsed = Object.fromEntries(new URLSearchParams(raw)); }
      if (!response.ok || !parsed || typeof parsed !== 'object') {
        throw new BadRequestException(`OAuth token exchange failed (HTTP ${response.status}).`);
      }
      tokenPayload = parsed as Record<string, unknown>;
      const accessToken = tokenPayload.access_token;
      if (typeof accessToken !== 'string' || !accessToken.trim()) {
        throw new BadRequestException('OAuth provider did not return an access token.');
      }
      if (tokenPayload.error) {
        throw new BadRequestException('OAuth provider rejected the authorization code.');
      }
    } catch (error) {
      if (error instanceof BadRequestException) throw error;
      throw new BadRequestException('OAuth token exchange could not be completed. Check provider configuration and try connecting again.');
    } finally {
      clearTimeout(timeout);
    }

    const accessToken = String(tokenPayload.access_token);
    const refreshToken = typeof tokenPayload.refresh_token === 'string' ? tokenPayload.refresh_token : undefined;
    const expiresIn = Number(tokenPayload.expires_in);
    const tokenBundle = JSON.stringify({
      accessToken,
      refreshToken,
      tokenType: typeof tokenPayload.token_type === 'string' ? tokenPayload.token_type : 'Bearer',
      expiresAt: Number.isFinite(expiresIn) && expiresIn > 0 ? Date.now() + expiresIn * 1000 : null,
    });

    const account = this.connectDirectCredentialAccount({
      workspaceId: oauthState.workspaceId,
      actorUserId: oauthState.userId,
      providerKey: oauthState.providerKey,
      accountLabel: input.accountLabel || `${provider.displayName} OAuth Account`,
      authType: 'oauth2',
      rawSecret: tokenBundle,
      scopes: oauthState.scopes,
    });
    this.store.recordAudit({
      workspaceId: oauthState.workspaceId,
      actorUserId: oauthState.userId,
      action: 'integration.oauth_token_exchanged',
      resourceType: 'connected_account',
      resourceId: account.id,
      metadata: { providerKey: oauthState.providerKey, hasRefreshToken: !!refreshToken },
    });
    return account;
  }

  testAccountConnection(workspaceId: string, accountId: string) {
    const acc = this.store.connectedAccounts.get(accountId);
    if (!acc || acc.workspaceId !== workspaceId) {
      throw new NotFoundException('Connected account not found in workspace.');
    }
    const spec = defaultIntegrationCatalog.get(acc.providerKey);
    const hasCred = acc.credentialId ? this.store.credentials.has(acc.credentialId) : false;
    acc.lastCheckedAt = new Date();
    acc.status = hasCred ? 'connected' : 'revoked';
    return {
      accountId: acc.id,
      providerKey: acc.providerKey,
      status: acc.status,
      hasEncryptedCredential: hasCred,
      rateLimitRpm: spec?.rateLimitRpm ?? 60,
      checkedAt: acc.lastCheckedAt,
    };
  }

  disconnectAccount(workspaceId: string, accountId: string, actorUserId: string) {
    const acc = this.store.connectedAccounts.get(accountId);
    if (!acc || acc.workspaceId !== workspaceId) {
      throw new NotFoundException('Connected account not found.');
    }
    if (acc.credentialId) {
      this.credentials.deleteCredential(workspaceId, acc.credentialId, actorUserId);
    }
    this.store.connectedAccounts.delete(accountId);
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'integration.account_disconnected',
      resourceType: 'connected_account',
      resourceId: accountId,
      metadata: { providerKey: acc.providerKey },
    });
    return { disconnected: true, accountId };
  }

  resolveMentions(workspaceId: string, text: string) {
    const rawTokens = Array.from(text.matchAll(/@([A-Za-z0-9_-]+)(?::([A-Za-z0-9_-]+))?/g));
    const allProviders = defaultIntegrationCatalog.list();
    const connectedList = Array.from(this.store.connectedAccounts.values()).filter(
      (a) => a.workspaceId === workspaceId && a.status === 'connected',
    );

    const resolvedMentions: Array<{
      token: string;
      providerKey: string;
      displayName: string;
      category: string;
      actionKey: string | null;
      actionName: string | null;
      description: string;
      isConnected: boolean;
      connectedAccountId: string | null;
      requiresApproval: boolean;
      requiredScopes: string[];
      capabilityStatus: string;
    }> = [];
    const missingConnections: Array<{
      providerKey: string;
      displayName: string;
      authMethod: string;
      docsHint: string;
    }> = [];

    for (const match of rawTokens) {
      const providerSlug = match[1].toLowerCase().replace(/-/g, '_');
      const actionSlug = match[2]?.toLowerCase().replace(/-/g, '_');

      const provider = allProviders.find(
        (p) =>
          p.providerKey.toLowerCase() === providerSlug ||
          p.displayName.toLowerCase().replace(/\s+/g, '') === providerSlug ||
          p.displayName.toLowerCase().replace(/\s+/g, '_') === providerSlug,
      );

      if (!provider) continue;

      const action = actionSlug
        ? provider.operations.find(
            (op) =>
              op.kind === 'action' &&
              (op.key.toLowerCase() === actionSlug ||
                op.displayName.toLowerCase().replace(/\s+/g, '_') === actionSlug ||
                op.displayName.toLowerCase().replace(/\s+/g, '') === actionSlug),
          )
        : null;

      const connection = connectedList.find((c) => c.providerKey === provider.providerKey);
      const isConnected = !!connection;

      const requiresApproval =
        (action?.requiredScopes?.length ?? 0) > 0 ||
        action?.key.includes('send') ||
        action?.key.includes('post') ||
        action?.key.includes('create') ||
        action?.key.includes('delete') ||
        false;

      const item = {
        token: match[0],
        providerKey: provider.providerKey,
        displayName: provider.displayName,
        category: provider.category,
        actionKey: action?.key ?? null,
        actionName: action?.displayName ?? null,
        description: action?.description ?? provider.description,
        isConnected,
        connectedAccountId: connection?.id ?? null,
        requiresApproval,
        requiredScopes: action?.requiredScopes ?? provider.oauthConfig?.defaultScopes ?? [],
        capabilityStatus: action?.capabilityStatus ?? 'implemented',
      };

      resolvedMentions.push(item);
      if (!isConnected && !missingConnections.some((m) => m.providerKey === provider.providerKey)) {
        missingConnections.push({
          providerKey: provider.providerKey,
          displayName: provider.displayName,
          authMethod: provider.authMethod,
          docsHint: provider.docsHint,
        });
      }
    }

    return {
      resolvedMentions,
      missingConnections,
      totalMentions: resolvedMentions.length,
      allConnected: missingConnections.length === 0,
    };
  }

  listRegisteredActions(workspaceId: string, providerKey?: string) {
    const providers = providerKey
      ? [defaultIntegrationCatalog.get(providerKey)].filter(Boolean)
      : defaultIntegrationCatalog.list();

    const connectedMap = new Map(
      Array.from(this.store.connectedAccounts.values())
        .filter((a) => a.workspaceId === workspaceId && a.status === 'connected')
        .map((a) => [a.providerKey, a]),
    );

    const actions = [];
    for (const p of providers) {
      if (!p) continue;
      const conn = connectedMap.get(p.providerKey);
      for (const op of p.operations) {
        if (op.kind !== 'action') continue;
        actions.push({
          providerKey: p.providerKey,
          providerName: p.displayName,
          actionKey: op.key,
          actionName: op.displayName,
          description: op.description,
          requiredScopes: op.requiredScopes,
          requiresApproval:
            op.requiredScopes.length > 0 ||
            op.key.includes('send') ||
            op.key.includes('post') ||
            op.key.includes('create') ||
            op.key.includes('delete'),
          capabilityStatus: op.capabilityStatus,
          isConnected: !!conn,
          connectedAccountId: conn?.id ?? null,
        });
      }
    }
    return actions;
  }


  async executeAiChatReadAction(input: {
    workspaceId: string;
    actorUserId: string;
    providerKey: string;
    actionKey: string;
    params?: Record<string, unknown>;
  }) {
    // AI Chat is deliberately read-only. Never accept arbitrary URLs, HTTP
    // methods, provider paths, or write actions from model-generated input.
    if (input.providerKey !== 'gmail' || !['list_messages', 'get_message'].includes(input.actionKey)) {
      throw new BadRequestException('This App Plugin action is not enabled for read-only AI Chat.');
    }
    const params = input.params ?? {};
    const account = Array.from(this.store.connectedAccounts.values()).find(
      (a) => a.workspaceId === input.workspaceId && a.providerKey === 'gmail' && a.status === 'connected',
    );
    if (!account?.credentialId) {
      throw new BadRequestException('Gmail is not connected in this workspace. Connect Gmail in App Plugin first.');
    }
    const requiredScope = 'https://www.googleapis.com/auth/gmail.readonly';
    if (!account.scopes.includes(requiredScope)) {
      throw new BadRequestException('The connected Gmail account is missing read-only permission. Reconnect Gmail with Gmail read access.');
    }
    let secrets = this.credentials.resolveSecretForWorker(input.workspaceId, account.credentialId);
    let accessToken = secrets.oauthToken || secrets.bearer;
    const refreshToken = secrets.oauthRefreshToken;
    const expiresAt = Number(secrets.oauthExpiresAt);
    if (refreshToken && Number.isFinite(expiresAt) && expiresAt > 0 && expiresAt <= Date.now() + 60_000) {
      const provider = this.getProvider('gmail');
      const oauth = provider.oauthConfig!;
      const clientId = process.env.GMAIL_CLIENT_ID;
      const clientSecret = process.env.GMAIL_CLIENT_SECRET;
      if (!clientId || !clientSecret) throw new BadRequestException('Gmail OAuth client credentials are not configured on the server.');
      const refreshForm = new URLSearchParams({
        grant_type: 'refresh_token',
        refresh_token: refreshToken,
        client_id: clientId,
        client_secret: clientSecret,
      });
      const refreshCheck = validateSafeOutboundUrl(oauth.tokenUrl);
      if (!refreshCheck.ok) throw new BadRequestException('Gmail OAuth token endpoint failed outbound validation.');
      const refreshController = new AbortController();
      const refreshTimeout = setTimeout(() => refreshController.abort(), 12000);
      try {
        const refreshed = await fetch(oauth.tokenUrl, {
          method: 'POST',
          headers: { Accept: 'application/json', 'Content-Type': 'application/x-www-form-urlencoded' },
          body: refreshForm.toString(),
          signal: refreshController.signal,
          redirect: 'error',
        });
        const refreshPayload = await refreshed.json() as Record<string, unknown>;
        if (!refreshed.ok || typeof refreshPayload.access_token !== 'string') {
          account.status = 'expired';
          throw new BadRequestException('Gmail access token refresh failed. Reconnect the account.');
        }
        const nextRefreshToken = typeof refreshPayload.refresh_token === 'string' ? refreshPayload.refresh_token : refreshToken;
        const nextExpiresIn = Number(refreshPayload.expires_in);
        const nextBundle = JSON.stringify({
          accessToken: refreshPayload.access_token,
          refreshToken: nextRefreshToken,
          tokenType: typeof refreshPayload.token_type === 'string' ? refreshPayload.token_type : 'Bearer',
          expiresAt: Number.isFinite(nextExpiresIn) && nextExpiresIn > 0 ? Date.now() + nextExpiresIn * 1000 : null,
        });
        this.credentials.rotateCredential(input.workspaceId, account.credentialId, input.actorUserId, nextBundle);
        secrets = this.credentials.resolveSecretForWorker(input.workspaceId, account.credentialId);
        accessToken = secrets.oauthToken || secrets.bearer;
      } finally {
        clearTimeout(refreshTimeout);
      }
    }
    if (!accessToken) throw new BadRequestException('Gmail credential is unavailable. Reconnect the account.');

    let url: URL;
    if (input.actionKey === 'list_messages') {
      url = new URL('https://gmail.googleapis.com/gmail/v1/users/me/messages');
      const query = typeof params.query === 'string' ? params.query.trim().slice(0, 500) : '';
      if (query) url.searchParams.set('q', query);
      const max = Number(params.maxResults ?? 10);
      url.searchParams.set('maxResults', String(Number.isFinite(max) ? Math.max(1, Math.min(20, Math.floor(max))) : 10));
    } else {
      const messageId = typeof params.messageId === 'string' ? params.messageId.trim() : '';
      if (!/^[A-Za-z0-9_-]{1,200}$/.test(messageId)) {
        throw new BadRequestException('A valid Gmail messageId is required for Get Message.');
      }
      url = new URL(`https://gmail.googleapis.com/gmail/v1/users/me/messages/${encodeURIComponent(messageId)}`);
      url.searchParams.set('format', 'full');
    }

    const safe = validateSafeOutboundUrl(url.toString());
    if (!safe.ok) throw new BadRequestException('Gmail API destination failed outbound URL validation.');
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 12000);
    try {
      const response = await fetch(url, {
        method: 'GET',
        headers: { Authorization: `Bearer ${accessToken}`, Accept: 'application/json' },
        signal: controller.signal,
        redirect: 'error',
      });
      const raw = await response.text();
      if (!response.ok) {
        if (response.status === 401 || response.status === 403) account.status = 'expired';
        throw new BadRequestException(`Gmail read request failed (HTTP ${response.status}). Reconnect or check Gmail permissions if needed.`);
      }
      if (raw.length > 100_000) throw new BadRequestException('Gmail response exceeded the safe response size limit.');
      let data = JSON.parse(raw) as Record<string, unknown>;
      if (input.actionKey === 'list_messages' && Array.isArray(data.messages)) {
        const ids = (data.messages as Array<Record<string, unknown>>)
          .map((item) => typeof item.id === 'string' ? item.id : '')
          .filter(Boolean)
          .slice(0, 20);
        const summaries = await Promise.all(ids.map(async (id) => {
          const detailUrl = new URL(`https://gmail.googleapis.com/gmail/v1/users/me/messages/${encodeURIComponent(id)}`);
          detailUrl.searchParams.set('format', 'metadata');
          for (const header of ['Subject', 'From', 'Date']) detailUrl.searchParams.append('metadataHeaders', header);
          const detailSafe = validateSafeOutboundUrl(detailUrl.toString());
          if (!detailSafe.ok) return { id, unavailable: true };
          const detailResponse = await fetch(detailUrl, {
            method: 'GET',
            headers: { Authorization: `Bearer ${accessToken}`, Accept: 'application/json' },
            signal: controller.signal,
            redirect: 'error',
          });
          if (!detailResponse.ok) return { id, unavailable: true };
          const detail = await detailResponse.json() as Record<string, unknown>;
          const payload = (detail.payload && typeof detail.payload === 'object' ? detail.payload : {}) as Record<string, unknown>;
          const headers = Array.isArray(payload.headers) ? payload.headers as Array<Record<string, unknown>> : [];
          const readHeader = (name: string) =>
            headers.find((h) => String(h.name).toLowerCase() === name.toLowerCase())?.value;
          return {
            id,
            threadId: detail.threadId,
            subject: readHeader('Subject') ?? '(no subject)',
            from: readHeader('From') ?? '(unknown sender)',
            date: readHeader('Date') ?? '',
            snippet: typeof detail.snippet === 'string' ? detail.snippet : '',
          };
        }));
        data = { resultSizeEstimate: data.resultSizeEstimate ?? summaries.length, messages: summaries };
      }
      this.store.recordAudit({
        workspaceId: input.workspaceId,
        actorUserId: input.actorUserId,
        action: 'integration.ai_chat_read',
        resourceType: 'connected_account',
        resourceId: account.id,
        metadata: { providerKey: 'gmail', actionKey: input.actionKey },
      });
      return { providerKey: 'gmail', actionKey: input.actionKey, data };
    } catch (error) {
      if (error instanceof BadRequestException) throw error;
      throw new BadRequestException('Gmail could not be reached. Check the connection and try again.');
    } finally {
      clearTimeout(timeout);
    }
  }

  validateActionExecution(
    workspaceId: string,
    input: { providerKey: string; actionKey: string; params?: Record<string, unknown> },
  ) {
    const provider = defaultIntegrationCatalog.get(input.providerKey);
    if (!provider) {
      throw new NotFoundException(`Unknown provider "${input.providerKey}".`);
    }

    const action = provider.operations.find((op) => op.kind === 'action' && op.key === input.actionKey);
    if (!action) {
      throw new NotFoundException(`Action "${input.actionKey}" not registered for provider "${input.providerKey}".`);
    }

    const connected = Array.from(this.store.connectedAccounts.values()).find(
      (a) => a.workspaceId === workspaceId && a.providerKey === input.providerKey && a.status === 'connected',
    );

    if (!connected) {
      throw new BadRequestException(
        `Provider "${provider.displayName}" is not connected in this workspace. Please connect the account before executing.`,
      );
    }

    return {
      valid: true,
      providerKey: provider.providerKey,
      actionKey: action.key,
      connectedAccountId: connected.id,
      requiresApproval:
        action.requiredScopes.length > 0 ||
        action.key.includes('send') ||
        action.key.includes('post') ||
        action.key.includes('create') ||
        action.key.includes('delete'),
      scopes: action.requiredScopes,
    };
  }
}
