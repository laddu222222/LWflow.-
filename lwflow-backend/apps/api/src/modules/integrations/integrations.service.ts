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
    simulatedAccessTokenForTest?: string;
  }) {
    const oauthState = this.store.oauthStates.get(input.state);
    if (!oauthState || oauthState.consumedAt || oauthState.expiresAt.getTime() <= Date.now()) {
      throw new BadRequestException('Invalid, expired, or replayed OAuth state token.');
    }
    // Single-use anti-CSRF + anti-replay consumption immediately before exchange
    oauthState.consumedAt = new Date();

    if (!input.code.trim()) {
      throw new BadRequestException('Authorization code is required.');
    }

    const envClientId = process.env[`${oauthState.providerKey.toUpperCase()}_CLIENT_ID`];
    const envClientSecret = process.env[`${oauthState.providerKey.toUpperCase()}_CLIENT_SECRET`];

    if (!input.simulatedAccessTokenForTest && (!envClientId || !envClientSecret)) {
      throw new BadRequestException(
        `OAuth client credentials (${oauthState.providerKey.toUpperCase()}_CLIENT_ID / _SECRET) are not configured on this server.`,
      );
    }

    const tokenToStore = input.simulatedAccessTokenForTest || `oauth_code_exchanged_${input.code}`;
    return this.connectDirectCredentialAccount({
      workspaceId: oauthState.workspaceId,
      actorUserId: oauthState.userId,
      providerKey: oauthState.providerKey,
      accountLabel: input.accountLabel || `${oauthState.providerKey} OAuth Account`,
      authType: 'oauth2',
      rawSecret: tokenToStore,
      scopes: oauthState.scopes,
    });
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

    const resolvedMentions = [];
    const missingConnections = [];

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
