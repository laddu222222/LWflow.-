import {
  Injectable,
  Inject,
  UnauthorizedException,
  ConflictException,
  BadRequestException,
  NotFoundException,
} from '@nestjs/common';
import {
  generateOpaqueToken,
  generateTotpSecret,
  hashOpaqueToken,
  hashPassword,
  signJwt,
  verifyPassword,
  verifyTotpCode,
  encryptSecret,
  decryptSecret,
} from '@lwflow/security';
import { createId } from '@lwflow/utilities';
import { DataStoreService } from '../../database/store.service';
import { loadAppConfig } from '../../config/env.config';

@Injectable()
export class AuthService {
  constructor(@Inject(DataStoreService) private readonly store: DataStoreService) {}

  async register(input: {
    email: string;
    password: string;
    displayName: string;
    workspaceName?: string;
    ipAddress?: string;
  }) {
    const email = input.email.trim().toLowerCase();
    if (this.store.usersByEmail.has(email)) {
      throw new ConflictException('An account with this email already exists.');
    }

    const userId = createId('usr');
    const now = new Date();
    const user = {
      id: userId,
      email,
      displayName: input.displayName.trim(),
      passwordHash: hashPassword(input.password),
      status: 'ACTIVE' as const,
      emailVerifiedAt: null,
      mfaEnabled: false,
      mfaSecretEncrypted: null,
      activeWorkspaceId: null as string | null,
      failedLoginAttempts: 0,
      lockedUntil: null,
      createdAt: now,
      updatedAt: now,
      deactivatedAt: null,
    };

    this.store.users.set(userId, user);
    this.store.usersByEmail.set(email, userId);

    const { workspace } = this.store.createWorkspaceWithDefaultRoles(
      userId,
      input.workspaceName?.trim() || `${user.displayName}'s Workspace`,
    );
    user.activeWorkspaceId = workspace.id;

    const tokens = this.issueSessionTokens(userId, email, 'Initial Device', 'web', input.ipAddress);

    this.store.recordAudit({
      workspaceId: workspace.id,
      actorUserId: userId,
      action: 'auth.registered',
      resourceType: 'user',
      resourceId: userId,
      metadata: { workspaceId: workspace.id },
    });

    return {
      user: this.sanitizeUser(user),
      workspace,
      ...tokens,
    };
  }

  async login(input: {
    email: string;
    password: string;
    mfaCode?: string;
    deviceName?: string;
    deviceType?: string;
    ipAddress?: string;
  }) {
    const email = input.email.trim().toLowerCase();
    const userId = this.store.usersByEmail.get(email);
    const user = userId ? this.store.users.get(userId) : undefined;
    if (!user || user.status === 'DEACTIVATED') {
      throw new UnauthorizedException('Invalid email or password.');
    }

    if (user.lockedUntil && user.lockedUntil.getTime() > Date.now()) {
      throw new UnauthorizedException('Account temporarily locked due to repeated failed attempts.');
    }

    if (!verifyPassword(input.password, user.passwordHash)) {
      user.failedLoginAttempts += 1;
      if (user.failedLoginAttempts >= 5) {
        user.lockedUntil = new Date(Date.now() + 15 * 60 * 1000);
      }
      throw new UnauthorizedException('Invalid email or password.');
    }

    if (user.mfaEnabled && user.mfaSecretEncrypted) {
      if (!input.mfaCode) {
        throw new UnauthorizedException('MFA verification code required.');
      }
      const cfg = loadAppConfig();
      const secret = decryptSecret(user.mfaSecretEncrypted, cfg.vaultMasterKey);
      if (!verifyTotpCode(secret, input.mfaCode)) {
        throw new UnauthorizedException('Invalid MFA verification code.');
      }
    }

    user.failedLoginAttempts = 0;
    user.lockedUntil = null;
    user.updatedAt = new Date();

    const tokens = this.issueSessionTokens(
      user.id,
      user.email,
      input.deviceName || 'Client Device',
      input.deviceType || 'other',
      input.ipAddress,
    );

    this.store.recordAudit({
      workspaceId: user.activeWorkspaceId,
      actorUserId: user.id,
      action: 'auth.login',
      resourceType: 'session',
      resourceId: tokens.sessionId,
      metadata: { deviceType: input.deviceType || 'other' },
    });

    return {
      user: this.sanitizeUser(user),
      ...tokens,
    };
  }

  async refresh(refreshToken: string) {
    const tokenHash = hashOpaqueToken(refreshToken);
    let matched = Array.from(this.store.sessions.values()).find((s) => s.refreshTokenHash === tokenHash);
    if (!matched) {
      throw new UnauthorizedException('Invalid refresh token.');
    }

    // Refresh-token reuse detection: if an already-rotated/revoked token is replayed, revoke entire session family!
    if (matched.revokedAt || matched.replacedById) {
      for (const s of this.store.sessions.values()) {
        if (s.familyId === matched.familyId && !s.revokedAt) {
          s.revokedAt = new Date();
        }
      }
      throw new UnauthorizedException('Refresh token reuse detected; session family revoked.');
    }

    if (matched.expiresAt.getTime() <= Date.now()) {
      throw new UnauthorizedException('Refresh token expired.');
    }

    const user = this.store.users.get(matched.userId);
    if (!user || user.status === 'DEACTIVATED') {
      throw new UnauthorizedException('User account inactive.');
    }

    const nextTokens = this.issueSessionTokens(
      user.id,
      user.email,
      matched.deviceName,
      matched.deviceType,
      matched.ipAddress ?? undefined,
      matched.familyId,
    );
    matched.revokedAt = new Date();
    matched.replacedById = nextTokens.sessionId;

    return {
      user: this.sanitizeUser(user),
      ...nextTokens,
    };
  }

  async logout(userId: string, sessionId: string) {
    const session = this.store.sessions.get(sessionId);
    if (session && session.userId === userId) {
      session.revokedAt = new Date();
    }
    return { loggedOut: true };
  }

  async listSessions(userId: string) {
    return Array.from(this.store.sessions.values())
      .filter((s) => s.userId === userId && !s.revokedAt)
      .map((s) => ({
        id: s.id,
        deviceName: s.deviceName,
        deviceType: s.deviceType,
        lastActiveAt: s.lastActiveAt,
        expiresAt: s.expiresAt,
        createdAt: s.createdAt,
      }));
  }

  async revokeSession(userId: string, targetSessionId: string) {
    const session = this.store.sessions.get(targetSessionId);
    if (!session || session.userId !== userId) {
      throw new NotFoundException('Session not found.');
    }
    session.revokedAt = new Date();
    return { revoked: true, sessionId: targetSessionId };
  }

  async setupMfa(userId: string) {
    const user = this.store.users.get(userId);
    if (!user) throw new NotFoundException('User not found.');
    const secret = generateTotpSecret();
    const cfg = loadAppConfig();
    user.mfaSecretEncrypted = encryptSecret(secret, cfg.vaultMasterKey, cfg.CREDENTIAL_VAULT_KEY_VERSION);
    return {
      otpauthUri: `otpauth://totp/LWflow:${encodeURIComponent(user.email)}?secret=${secret}&issuer=LWflow`,
      secret,
    };
  }

  async enableMfa(userId: string, code: string) {
    const user = this.store.users.get(userId);
    if (!user || !user.mfaSecretEncrypted) {
      throw new BadRequestException('Initialize MFA setup first.');
    }
    const cfg = loadAppConfig();
    const secret = decryptSecret(user.mfaSecretEncrypted, cfg.vaultMasterKey);
    if (!verifyTotpCode(secret, code)) {
      throw new BadRequestException('Invalid TOTP code.');
    }
    user.mfaEnabled = true;
    return { mfaEnabled: true };
  }

  async requestVerificationOrReset(
    email: string,
    type: 'EMAIL_VERIFICATION' | 'PASSWORD_RESET',
  ) {
    const userId = this.store.usersByEmail.get(email.trim().toLowerCase());
    if (!userId) {
      return { accepted: true }; // Do not enumerate emails
    }
    const rawToken = generateOpaqueToken(24);
    const id = createId('vt');
    this.store.verificationTokens.set(id, {
      id,
      userId,
      tokenHash: hashOpaqueToken(rawToken),
      type,
      expiresAt: new Date(Date.now() + 30 * 60 * 1000),
      consumedAt: null,
      createdAt: new Date(),
    });
    // Returned in response only in test/non-production environments when SMTP isn't wired
    const cfg = loadAppConfig();
    return {
      accepted: true,
      ...(cfg.NODE_ENV !== 'production' ? { devTokenPreview: rawToken } : {}),
    };
  }

  async confirmPasswordReset(token: string, newPassword: string) {
    const tokenHash = hashOpaqueToken(token);
    const entry = Array.from(this.store.verificationTokens.values()).find(
      (v) => v.tokenHash === tokenHash && v.type === 'PASSWORD_RESET',
    );
    if (!entry || entry.consumedAt || entry.expiresAt.getTime() <= Date.now()) {
      throw new BadRequestException('Invalid or expired password reset token.');
    }
    const user = this.store.users.get(entry.userId);
    if (!user) throw new NotFoundException('User not found.');
    user.passwordHash = hashPassword(newPassword);
    entry.consumedAt = new Date();
    // Revoke active sessions on password reset
    for (const s of this.store.sessions.values()) {
      if (s.userId === user.id && !s.revokedAt) s.revokedAt = new Date();
    }
    return { passwordReset: true };
  }

  async deactivateAccount(userId: string) {
    const user = this.store.users.get(userId);
    if (!user) throw new NotFoundException('User not found.');
    user.status = 'DEACTIVATED';
    user.deactivatedAt = new Date();
    for (const s of this.store.sessions.values()) {
      if (s.userId === userId && !s.revokedAt) s.revokedAt = new Date();
    }
    return { deactivated: true };
  }

  getProfile(userId: string) {
    const user = this.store.users.get(userId);
    if (!user) throw new NotFoundException('User not found.');
    return this.sanitizeUser(user);
  }

  private issueSessionTokens(
    userId: string,
    email: string,
    deviceName: string | null,
    deviceType: string | null,
    ipAddress?: string,
    existingFamilyId?: string,
  ) {
    const cfg = loadAppConfig();
    const sessionId = createId('sess');
    const rawRefresh = generateOpaqueToken(36);
    const now = new Date();
    const refreshExpiresAt = new Date(now.getTime() + 30 * 24 * 60 * 60 * 1000);

    this.store.sessions.set(sessionId, {
      id: sessionId,
      userId,
      refreshTokenHash: hashOpaqueToken(rawRefresh),
      familyId: existingFamilyId ?? createId('fam'),
      deviceName,
      deviceType,
      ipAddress: ipAddress ?? null,
      expiresAt: refreshExpiresAt,
      revokedAt: null,
      replacedById: null,
      lastActiveAt: now,
      createdAt: now,
    });

    const accessToken = signJwt(
      { sub: userId, sid: sessionId, email, type: 'access' },
      cfg.jwtAccessSecret,
      900, // 15m
    );

    return {
      sessionId,
      accessToken,
      refreshToken: rawRefresh,
      expiresInSeconds: 900,
    };
  }

  private sanitizeUser(user: {
    id: string;
    email: string;
    displayName: string;
    status: string;
    mfaEnabled: boolean;
    activeWorkspaceId: string | null;
    createdAt: Date;
  }) {
    return {
      id: user.id,
      email: user.email,
      displayName: user.displayName,
      status: user.status,
      mfaEnabled: user.mfaEnabled,
      activeWorkspaceId: user.activeWorkspaceId,
      createdAt: user.createdAt,
    };
  }
}
