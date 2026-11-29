import { Controller, Post, Get, Delete, Body, Param, Req, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import {
  LoginSchema,
  PasswordResetConfirmSchema,
  PasswordResetRequestSchema,
  RefreshTokenSchema,
  RegisterSchema,
} from '@lwflow/shared-schemas';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, Public, RateLimit, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { AuthService } from './auth.service';

@ApiTags('Authentication')
@Controller('auth')
export class AuthController {
  constructor(@Inject(AuthService) private readonly authService: AuthService) {}

  @Public()
  @RateLimit(15, 60)
  @Post('register')
  @ApiOperation({ summary: 'Register a new user and initial workspace' })
  register(@Body(new ZodValidationPipe(RegisterSchema)) body: z.infer<typeof RegisterSchema>, @Req() req: Request) {
    return this.authService.register({ ...body, ipAddress: req.ip });
  }

  @Public()
  @RateLimit(20, 60)
  @Post('login')
  @ApiOperation({ summary: 'Authenticate with email, password, and optional MFA code' })
  login(@Body(new ZodValidationPipe(LoginSchema)) body: z.infer<typeof LoginSchema>, @Req() req: Request) {
    return this.authService.login({ ...body, ipAddress: req.ip });
  }

  @Public()
  @RateLimit(30, 60)
  @Post('refresh')
  @ApiOperation({ summary: 'Rotate refresh token and issue fresh access token' })
  refresh(@Body(new ZodValidationPipe(RefreshTokenSchema)) body: z.infer<typeof RefreshTokenSchema>) {
    return this.authService.refresh(body.refreshToken);
  }

  @ApiBearerAuth()
  @Post('logout')
  @ApiOperation({ summary: 'Revoke current session' })
  logout(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.authService.logout(user.userId, user.sessionId);
  }

  @ApiBearerAuth()
  @Post('mfa/setup')
  @ApiOperation({ summary: 'Generate TOTP MFA setup URI' })
  setupMfa(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.authService.setupMfa(user.userId);
  }

  @ApiBearerAuth()
  @Post('mfa/enable')
  @ApiOperation({ summary: 'Verify TOTP code and enable MFA' })
  enableMfa(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Body(new ZodValidationPipe(z.object({ code: z.string().regex(/^\d{6}$/) }))) body: { code: string },
  ) {
    return this.authService.enableMfa(user.userId, body.code);
  }

  @Public()
  @RateLimit(5, 60)
  @Post('password-reset/request')
  @ApiOperation({ summary: 'Request a password reset token' })
  requestReset(@Body(new ZodValidationPipe(PasswordResetRequestSchema)) body: { email: string }) {
    return this.authService.requestVerificationOrReset(body.email, 'PASSWORD_RESET');
  }

  @Public()
  @RateLimit(10, 60)
  @Post('password-reset/confirm')
  @ApiOperation({ summary: 'Confirm password reset using token' })
  confirmReset(@Body(new ZodValidationPipe(PasswordResetConfirmSchema)) body: { token: string; newPassword: string }) {
    return this.authService.confirmPasswordReset(body.token, body.newPassword);
  }
}

@ApiTags('Users & Sessions')
@ApiBearerAuth()
@Controller('users')
export class UsersController {
  constructor(@Inject(AuthService) private readonly authService: AuthService) {}

  @Get('me')
  @ApiOperation({ summary: 'Get authenticated operator profile' })
  me(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.authService.getProfile(user.userId);
  }

  @Post('me/deactivate')
  @ApiOperation({ summary: 'Deactivate current user account and revoke all sessions' })
  deactivate(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.authService.deactivateAccount(user.userId);
  }
}

@ApiTags('Users & Sessions')
@ApiBearerAuth()
@Controller('sessions')
export class SessionsController {
  constructor(@Inject(AuthService) private readonly authService: AuthService) {}

  @Get()
  @ApiOperation({ summary: 'List active device sessions' })
  list(@CurrentUser() user: AuthenticatedPrincipal) {
    return this.authService.listSessions(user.userId);
  }

  @Delete(':sessionId')
  @ApiOperation({ summary: 'Revoke a specific device session' })
  revoke(@CurrentUser() user: AuthenticatedPrincipal, @Param('sessionId') sessionId: string) {
    return this.authService.revokeSession(user.userId, sessionId);
  }
}
