import { Injectable, Inject, NotFoundException } from '@nestjs/common';
import { decryptSecret, encryptSecret, maskSecret } from '@lwflow/security';
import { createId } from '@lwflow/utilities';
import { loadAppConfig } from '../../config/env.config';
import { DataStoreService, type CredentialEntity } from '../../database/store.service';

@Injectable()
export class CredentialsService {
  constructor(@Inject(DataStoreService) private readonly store: DataStoreService) {}

  listCredentials(workspaceId: string) {
    return Array.from(this.store.credentials.values())
      .filter((c) => c.workspaceId === workspaceId)
      .map((c) => this.maskCredentialEntity(c));
  }

  createCredential(input: {
    workspaceId: string;
    actorUserId: string;
    providerKey: string;
    name: string;
    authType: string;
    rawSecret: string;
    scopes: string[];
  }) {
    const cfg = loadAppConfig();
    const id = createId('cred');
    const now = new Date();
    const envelope = encryptSecret(input.rawSecret, cfg.vaultMasterKey, cfg.CREDENTIAL_VAULT_KEY_VERSION);
    const entity: CredentialEntity = {
      id,
      workspaceId: input.workspaceId,
      providerKey: input.providerKey,
      name: input.name.trim(),
      authType: input.authType,
      envelope,
      maskedHint: maskSecret(input.rawSecret),
      scopes: input.scopes,
      expiresAt: null,
      lastRotatedAt: now,
      createdById: input.actorUserId,
      createdAt: now,
      updatedAt: now,
    };
    this.store.credentials.set(id, entity);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'credential.created',
      resourceType: 'credential',
      resourceId: id,
      metadata: { providerKey: input.providerKey, authType: input.authType },
    });
    return this.maskCredentialEntity(entity);
  }

  rotateCredential(workspaceId: string, credentialId: string, actorUserId: string, newRawSecret: string) {
    const entity = this.store.credentials.get(credentialId);
    if (!entity || entity.workspaceId !== workspaceId) {
      throw new NotFoundException('Credential not found in workspace.');
    }
    const cfg = loadAppConfig();
    entity.envelope = encryptSecret(newRawSecret, cfg.vaultMasterKey, cfg.CREDENTIAL_VAULT_KEY_VERSION);
    entity.maskedHint = maskSecret(newRawSecret);
    entity.lastRotatedAt = new Date();
    entity.updatedAt = new Date();
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'credential.rotated',
      resourceType: 'credential',
      resourceId: credentialId,
      metadata: { keyVersion: entity.envelope.keyVersion },
    });
    return this.maskCredentialEntity(entity);
  }

  deleteCredential(workspaceId: string, credentialId: string, actorUserId: string) {
    const entity = this.store.credentials.get(credentialId);
    if (!entity || entity.workspaceId !== workspaceId) {
      throw new NotFoundException('Credential not found in workspace.');
    }
    this.store.credentials.delete(credentialId);
    for (const acc of this.store.connectedAccounts.values()) {
      if (acc.workspaceId === workspaceId && acc.credentialId === credentialId) {
        acc.credentialId = null;
        acc.status = 'revoked';
      }
    }
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'credential.deleted',
      resourceType: 'credential',
      resourceId: credentialId,
      metadata: { providerKey: entity.providerKey },
    });
    return { deleted: true, credentialId };
  }

  /**
   * Server/worker-internal helper only. Never expose over REST!
   */
  resolveSecretForWorker(workspaceId: string, credentialId: string): Record<string, string> {
    const entity = this.store.credentials.get(credentialId);
    if (!entity || entity.workspaceId !== workspaceId) return {};
    const cfg = loadAppConfig();
    const plaintext = decryptSecret(entity.envelope, cfg.vaultMasterKey);
    if (entity.authType === 'api_key') return { apiKey: plaintext };
    if (entity.authType === 'oauth2') {
      // New OAuth credentials are stored as an encrypted token bundle. Keep
      // backward compatibility with legacy credentials that contain only a token.
      try {
        const bundle = JSON.parse(plaintext) as {
          accessToken?: unknown;
          refreshToken?: unknown;
          tokenType?: unknown;
          expiresAt?: unknown;
        };
        if (typeof bundle.accessToken === 'string' && bundle.accessToken) {
          return {
            oauthToken: bundle.accessToken,
            bearer: bundle.accessToken,
            ...(typeof bundle.refreshToken === 'string' ? { oauthRefreshToken: bundle.refreshToken } : {}),
            ...(typeof bundle.tokenType === 'string' ? { tokenType: bundle.tokenType } : {}),
            ...(typeof bundle.expiresAt === 'number' ? { oauthExpiresAt: String(bundle.expiresAt) } : {}),
          };
        }
      } catch {
        // Legacy plain-text OAuth token.
      }
      return { oauthToken: plaintext, bearer: plaintext };
    }
    return { bearer: plaintext };
  }

  private maskCredentialEntity(c: CredentialEntity) {
    return {
      id: c.id,
      workspaceId: c.workspaceId,
      providerKey: c.providerKey,
      name: c.name,
      authType: c.authType,
      maskedHint: c.maskedHint,
      keyVersion: c.envelope.keyVersion,
      scopes: c.scopes,
      lastRotatedAt: c.lastRotatedAt,
      createdAt: c.createdAt,
    };
  }
}
