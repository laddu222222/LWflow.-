import {
  Injectable,
  Inject,
  CanActivate,
  ExecutionContext,
  UnauthorizedException,
  ForbiddenException,
  HttpException,
  HttpStatus,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import type { Request } from 'express';
import { verifyJwt } from '@lwflow/security';
import type { PermissionKey } from '@lwflow/shared-types';
import {
  IS_PUBLIC_KEY,
  RATE_LIMIT_KEY,
  REQUIRED_PERMISSIONS_KEY,
  type AuthenticatedPrincipal,
} from '../decorators/auth.decorators';
import { loadAppConfig } from '../config/env.config';
import { DataStoreService } from '../database/store.service';

@Injectable()
export class JwtAuthGuard implements CanActivate {
  constructor(
    @Inject(Reflector) private readonly reflector: Reflector,
    @Inject(DataStoreService) private readonly store: DataStoreService,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const isPublic = this.reflector.getAllAndOverride<boolean>(IS_PUBLIC_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (isPublic) return true;

    const req = context.switchToHttp().getRequest<Request & { principal?: AuthenticatedPrincipal }>();
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      throw new UnauthorizedException('Missing or malformed Bearer access token.');
    }

    const token = authHeader.slice('Bearer '.length).trim();
    const config = loadAppConfig();
    const claims = verifyJwt(token, config.jwtAccessSecret);
    if (!claims || claims.type !== 'access') {
      throw new UnauthorizedException('Invalid or expired access token.');
    }

    const session = this.store.sessions.get(claims.sid);
    if (!session || session.revokedAt || session.expiresAt.getTime() <= Date.now()) {
      throw new UnauthorizedException('Session has been revoked or expired.');
    }
    const user = this.store.users.get(claims.sub);
    if (!user || user.status === 'DEACTIVATED') {
      throw new UnauthorizedException('User account is inactive.');
    }

    session.lastActiveAt = new Date();
    req.principal = {
      userId: user.id,
      sessionId: session.id,
      email: user.email,
      activeWorkspaceId: user.activeWorkspaceId,
    };
    return true;
  }
}

@Injectable()
export class WorkspaceRbacGuard implements CanActivate {
  constructor(
    @Inject(Reflector) private readonly reflector: Reflector,
    @Inject(DataStoreService) private readonly store: DataStoreService,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const isPublic = this.reflector.getAllAndOverride<boolean>(IS_PUBLIC_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (isPublic) return true;

    const requiredPermissions = this.reflector.getAllAndOverride<PermissionKey[]>(
      REQUIRED_PERMISSIONS_KEY,
      [context.getHandler(), context.getClass()],
    );
    if (!requiredPermissions || requiredPermissions.length === 0) return true;

    const req = context
      .switchToHttp()
      .getRequest<Request & { principal?: AuthenticatedPrincipal; workspaceId?: string }>();
    const principal = req.principal;
    if (!principal) {
      throw new UnauthorizedException('Authentication required for workspace resource.');
    }

    const rawParamWs = req.params?.workspaceId;
    const paramWs = Array.isArray(rawParamWs) ? rawParamWs[0] : rawParamWs;
    const rawHeaderWs = req.headers['x-workspace-id'];
    const headerWs = Array.isArray(rawHeaderWs) ? rawHeaderWs[0] : rawHeaderWs;
    const rawQueryWs = req.query?.workspaceId;
    const queryWs = typeof rawQueryWs === 'string' ? rawQueryWs : Array.isArray(rawQueryWs) ? String(rawQueryWs[0] ?? '') : undefined;
    const workspaceId = paramWs || headerWs || queryWs || principal.activeWorkspaceId;

    if (!workspaceId) {
      throw new ForbiddenException('Target workspaceId is required.');
    }

    const hasPerms = this.store.userHasPermissions(principal.userId, workspaceId, requiredPermissions);
    if (!hasPerms) {
      throw new ForbiddenException(
        `Missing required permissions (${requiredPermissions.join(', ')}) in workspace "${workspaceId}".`,
      );
    }
    req.workspaceId = workspaceId;
    return true;
  }
}

@Injectable()
export class RateLimitGuard implements CanActivate {
  private readonly buckets = new Map<string, { count: number; resetAtMs: number }>();

  constructor(@Inject(Reflector) private readonly reflector: Reflector) {}

  canActivate(context: ExecutionContext): boolean {
    const rule = this.reflector.getAllAndOverride<{ maxRequests: number; windowSeconds: number }>(
      RATE_LIMIT_KEY,
      [context.getHandler(), context.getClass()],
    );
    if (!rule) return true;

    const req = context.switchToHttp().getRequest<Request>();
    const ip = req.ip || req.socket.remoteAddress || 'unknown';
    const key = `${context.getClass().name}:${context.getHandler().name}:${ip}`;
    const now = Date.now();
    const existing = this.buckets.get(key);

    if (!existing || existing.resetAtMs <= now) {
      this.buckets.set(key, { count: 1, resetAtMs: now + rule.windowSeconds * 1000 });
      return true;
    }

    if (existing.count >= rule.maxRequests) {
      throw new HttpException('Too many requests; rate limit exceeded.', HttpStatus.TOO_MANY_REQUESTS);
    }

    existing.count += 1;
    return true;
  }
}
