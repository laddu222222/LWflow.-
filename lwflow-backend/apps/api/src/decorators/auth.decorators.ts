import { SetMetadata, createParamDecorator, ExecutionContext } from '@nestjs/common';
import type { PermissionKey } from '@lwflow/shared-types';

export const IS_PUBLIC_KEY = 'lwflow:is_public';
export const REQUIRED_PERMISSIONS_KEY = 'lwflow:required_permissions';
export const RATE_LIMIT_KEY = 'lwflow:rate_limit';

export const Public = () => SetMetadata(IS_PUBLIC_KEY, true);
export const RequirePermissions = (...permissions: PermissionKey[]) =>
  SetMetadata(REQUIRED_PERMISSIONS_KEY, permissions);
export const RateLimit = (maxRequests: number, windowSeconds: number) =>
  SetMetadata(RATE_LIMIT_KEY, { maxRequests, windowSeconds });

export interface AuthenticatedPrincipal {
  userId: string;
  sessionId: string;
  email: string;
  activeWorkspaceId: string | null;
}

export const CurrentUser = createParamDecorator(
  (_data: unknown, ctx: ExecutionContext): AuthenticatedPrincipal => {
    const req = ctx.switchToHttp().getRequest<{ principal: AuthenticatedPrincipal }>();
    return req.principal;
  },
);
