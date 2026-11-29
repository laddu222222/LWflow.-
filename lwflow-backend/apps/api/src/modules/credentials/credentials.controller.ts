import { Controller, Get, Post, Delete, Body, Param, Req, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import { CredentialCreateSchema } from '@lwflow/shared-schemas';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { CredentialsService } from './credentials.service';

@ApiTags('Credential Vault')
@ApiBearerAuth()
@Controller('credentials')
@UseGuards(WorkspaceRbacGuard)
export class CredentialsController {
  constructor(@Inject(CredentialsService) private readonly service: CredentialsService) {}

  @Get()
  @RequirePermissions('credential:read')
  @ApiOperation({ summary: 'List masked workspace credentials (raw secrets never returned)' })
  list(@Req() req: Request & { workspaceId: string }) {
    return this.service.listCredentials(req.workspaceId);
  }

  @Post()
  @RequirePermissions('credential:create')
  @ApiOperation({ summary: 'Encrypt and store a workspace credential in the vault' })
  create(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(CredentialCreateSchema)) body: z.infer<typeof CredentialCreateSchema>,
  ) {
    return this.service.createCredential({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      providerKey: body.providerKey,
      name: body.name,
      authType: body.authType,
      rawSecret: body.rawSecret,
      scopes: body.scopes,
    });
  }

  @Post(':credentialId/rotate')
  @RequirePermissions('credential:rotate')
  @ApiOperation({ summary: 'Rotate stored credential secret with updated encryption envelope' })
  rotate(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('credentialId') credentialId: string,
    @Body(new ZodValidationPipe(z.object({ rawSecret: z.string().min(1).max(8192) }))) body: { rawSecret: string },
  ) {
    return this.service.rotateCredential(req.workspaceId, credentialId, user.userId, body.rawSecret);
  }

  @Delete(':credentialId')
  @RequirePermissions('credential:delete')
  @ApiOperation({ summary: 'Delete and revoke workspace credential' })
  remove(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('credentialId') credentialId: string,
  ) {
    return this.service.deleteCredential(req.workspaceId, credentialId, user.userId);
  }
}
