import { Body, Controller, Delete, Get, Inject, Post, Query, Req, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { TerminalService } from './terminal.service';

@ApiTags('Workspace Linux Sandbox Terminal')
@ApiBearerAuth()
@Controller('terminal')
@UseGuards(WorkspaceRbacGuard)
export class TerminalController {
  constructor(@Inject(TerminalService) private readonly service: TerminalService) {}

  @Get('info')
  @RequirePermissions('terminal:read')
  @ApiOperation({ summary: 'Inspect confined Linux workspace sandbox capabilities and git branch' })
  info(@Req() req: Request & { workspaceId: string }) {
    return this.service.getInfo(req.workspaceId);
  }

  @Post('exec')
  @RequirePermissions('terminal:execute')
  @ApiOperation({ summary: 'Execute an allowlisted Linux, Node.js, Python, or Git command inside the workspace sandbox' })
  exec(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          command: z.string().min(1).max(1000),
          cwd: z.string().max(300).optional(),
          timeoutMs: z.number().int().min(1000).max(25000).optional(),
        }),
      ),
    )
    body: { command: string; cwd?: string; timeoutMs?: number },
  ) {
    return this.service.executeCommand({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      command: body.command,
      cwd: body.cwd,
      timeoutMs: body.timeoutMs,
    });
  }

  @Get('files')
  @RequirePermissions('terminal:read')
  @ApiOperation({ summary: 'List files inside the confined workspace sandbox' })
  listFiles(
    @Req() req: Request & { workspaceId: string },
    @Query('path') relPath?: string,
  ) {
    return this.service.listFiles(req.workspaceId, relPath);
  }

  @Get('file')
  @RequirePermissions('terminal:read')
  @ApiOperation({ summary: 'Read a text/code file inside the workspace sandbox' })
  readFile(
    @Req() req: Request & { workspaceId: string },
    @Query('path') relPath: string,
  ) {
    return this.service.readFile(req.workspaceId, relPath || '');
  }

  @Post('file')
  @RequirePermissions('terminal:write')
  @ApiOperation({ summary: 'Create or overwrite a file inside the workspace sandbox' })
  writeFile(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          path: z.string().min(1).max(300),
          content: z.string().max(512_000),
        }),
      ),
    )
    body: { path: string; content: string },
  ) {
    return this.service.writeFile(req.workspaceId, user.userId, body.path, body.content);
  }

  @Delete('file')
  @RequirePermissions('terminal:write')
  @ApiOperation({ summary: 'Delete a file or directory inside the workspace sandbox' })
  deleteFile(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Query('path') relPath: string,
  ) {
    return this.service.deleteFile(req.workspaceId, user.userId, relPath || '');
  }

  @Post('git')
  @RequirePermissions('terminal:execute')
  @ApiOperation({ summary: 'Run safe repository actions inside the workspace sandbox' })
  gitAction(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          action: z.enum(['init', 'status', 'diff', 'log', 'branch', 'add', 'commit', 'checkout']),
          message: z.string().max(300).optional(),
          branch: z.string().max(120).optional(),
          files: z.array(z.string().max(300)).max(25).optional(),
        }),
      ),
    )
    body: {
      action: 'init' | 'status' | 'diff' | 'log' | 'branch' | 'add' | 'commit' | 'checkout';
      message?: string;
      branch?: string;
      files?: string[];
    },
  ) {
    return this.service.runGitAction({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('ai-assist')
  @RequirePermissions('ai:use', 'terminal:read')
  @ApiOperation({ summary: 'Suggest safe sandbox commands or diagnose terminal errors via AI' })
  aiAssist(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          goal: z.string().min(2).max(2000),
          recentOutput: z.string().max(4000).optional(),
          cwd: z.string().max(300).optional(),
        }),
      ),
    )
    body: { goal: string; recentOutput?: string; cwd?: string },
  ) {
    return this.service.aiAssist({
      workspaceId: req.workspaceId,
      ...body,
    });
  }
}
