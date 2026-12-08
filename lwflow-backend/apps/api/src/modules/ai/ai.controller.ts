import { Controller, Get, Post, Patch, Delete, Body, Param, Query, Req, UseGuards, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import {
  AiAgentCreateSchema,
  AiEnhancePromptSchema,
  AiFieldAssistSchema,
  AiGenerateWorkflowSchema,
} from '@lwflow/shared-schemas';
import { AI_PROVIDER_KEYS, type AiProviderKey } from '@lwflow/shared-types';
import { ZodValidationPipe } from '../../common/http.common';
import { CurrentUser, RequirePermissions, type AuthenticatedPrincipal } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { AiService } from './ai.service';

@ApiTags('AI Gateway, Generator & Agents')
@ApiBearerAuth()
@Controller('ai')
@UseGuards(WorkspaceRbacGuard)
export class AiController {
  constructor(@Inject(AiService) private readonly service: AiService) {}

  @Get('models')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'List AI models and live configuration readiness for active workspace' })
  models(@Req() req: Request & { workspaceId: string }) {
    return this.service.listAvailableModels(req.workspaceId);
  }

  @Get('skills')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'List the installed LWflow AI skill pack and task skill definitions' })
  skills() {
    return this.service.listSkills();
  }

  @Post('complete')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Execute a structured or multimodal AI prompt through the provider gateway with fallback support' })
  complete(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.enum(AI_PROVIDER_KEYS),
          modelKey: z.string().min(1),
          systemPrompt: z.string().optional(),
          prompt: z.string().min(1).max(24000),
          attachments: z
            .array(
              z.object({
                filename: z.string().min(1).max(200),
                mimeType: z.string().min(1).max(120),
                dataBase64: z.string().max(10_000_000).optional(),
                textContent: z.string().max(200_000).optional(),
              }),
            )
            .max(6)
            .optional(),
          temperature: z.number().min(0).max(2).optional(),
          fallbackProviderKey: z.enum(AI_PROVIDER_KEYS).optional(),
        }),
      ),
    )
    body: {
      providerKey: AiProviderKey;
      modelKey: string;
      systemPrompt?: string;
      prompt: string;
      attachments?: Array<{ filename: string; mimeType: string; dataBase64?: string; textContent?: string }>;
      temperature?: number;
      fallbackProviderKey?: AiProviderKey;
    },
  ) {
    return this.service.runCompletion({
      workspaceId: req.workspaceId,
      feature: 'direct_gateway',
      ...body,
    });
  }

  @Post('enhance-prompt')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Enhance natural-language prompt while preserving original input and missing info' })
  enhance(
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(AiEnhancePromptSchema)) body: { prompt: string },
  ) {
    return this.service.enhancePrompt(req.workspaceId, body.prompt);
  }

  @Post('generate-workflow')
  @RequirePermissions('ai:use', 'workflow:create')
  @ApiOperation({ summary: 'Generate a validated workflow draft from natural language using registered nodes' })
  generateWorkflow(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(AiGenerateWorkflowSchema)) body: z.infer<typeof AiGenerateWorkflowSchema>,
  ) {
    return this.service.generateWorkflow({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('edit-workflow')
  @RequirePermissions('ai:use', 'workflow:edit')
  @ApiOperation({ summary: 'Modify or preview-patch an existing workflow graph using natural-language instructions' })
  editWorkflow(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          workflowId: z.string().optional(),
          instruction: z.string().min(2).max(4000),
          providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
          modelKey: z.string().optional(),
          previewOnly: z.boolean().optional(),
          nodes: z.array(z.record(z.unknown())).default([]),
          connections: z.array(z.record(z.unknown())).default([]),
        }),
      ),
    )
    body: {
      workflowId?: string;
      instruction: string;
      providerKey: AiProviderKey;
      modelKey?: string;
      previewOnly?: boolean;
      nodes: Array<Record<string, unknown>>;
      connections: Array<Record<string, unknown>>;
    },
  ) {
    return this.service.editWorkflow({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      workflowId: body.workflowId,
      instruction: body.instruction,
      providerKey: body.providerKey,
      modelKey: body.modelKey,
      previewOnly: body.previewOnly,
      nodes: body.nodes as never,
      connections: body.connections as never,
    });
  }

  @Post('explain-workflow')
  @RequirePermissions('ai:use', 'workflow:read')
  @ApiOperation({ summary: 'Explain an open workflow graph step-by-step and flag operational risks' })
  explainWorkflow(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
          modelKey: z.string().optional(),
          nodes: z.array(z.record(z.unknown())).default([]),
          connections: z.array(z.record(z.unknown())).default([]),
        }),
      ),
    )
    body: {
      providerKey: AiProviderKey;
      modelKey?: string;
      nodes: Array<Record<string, unknown>>;
      connections: Array<Record<string, unknown>>;
    },
  ) {
    return this.service.explainWorkflow({
      workspaceId: req.workspaceId,
      providerKey: body.providerKey,
      modelKey: body.modelKey,
      nodes: body.nodes as never,
      connections: body.connections as never,
    });
  }

  @Post('optimize-workflow')
  @RequirePermissions('ai:use', 'workflow:read')
  @ApiOperation({ summary: 'Suggest reliability, fallback, and error-handling optimizations for a workflow graph' })
  optimizeWorkflow(
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
          modelKey: z.string().optional(),
          nodes: z.array(z.record(z.unknown())).default([]),
          connections: z.array(z.record(z.unknown())).default([]),
        }),
      ),
    )
    body: {
      providerKey: AiProviderKey;
      modelKey?: string;
      nodes: Array<Record<string, unknown>>;
      connections: Array<Record<string, unknown>>;
    },
  ) {
    return this.service.optimizeWorkflow({
      workspaceId: req.workspaceId,
      providerKey: body.providerKey,
      modelKey: body.modelKey,
      nodes: body.nodes as never,
      connections: body.connections as never,
    });
  }

  @Post('generate-image')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Generate an image through configured OpenAI or Gemini image model' })
  generateImage(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
          modelKey: z.string().optional(),
          prompt: z.string().min(2).max(4000),
          aspectRatio: z.string().max(16).optional(),
          size: z.string().max(24).optional(),
        }),
      ),
    )
    body: {
      providerKey: AiProviderKey;
      modelKey?: string;
      prompt: string;
      aspectRatio?: string;
      size?: string;
    },
  ) {
    return this.service.generateImage({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Post('generate-video')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Start an asynchronous video generation job (Gemini Veo)' })
  generateVideo(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(
      new ZodValidationPipe(
        z.object({
          providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
          modelKey: z.string().optional(),
          prompt: z.string().min(2).max(4000),
          aspectRatio: z.string().max(16).optional(),
          durationSeconds: z.number().int().min(2).max(15).optional(),
        }),
      ),
    )
    body: {
      providerKey: AiProviderKey;
      modelKey?: string;
      prompt: string;
      aspectRatio?: string;
      durationSeconds?: number;
    },
  ) {
    return this.service.generateVideo({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      ...body,
    });
  }

  @Get('jobs/:jobId')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Check status of an AI image or video generation job' })
  getJobStatus(
    @Req() req: Request & { workspaceId: string },
    @Param('jobId') jobId: string,
  ) {
    return this.service.getMediaJobStatus(req.workspaceId, jobId);
  }

  @Post('assist-field')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Contextual AI Field Assistant (never silently overwrites or invents secrets)' })
  assistField(
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(AiFieldAssistSchema)) body: z.infer<typeof AiFieldAssistSchema>,
  ) {
    return this.service.assistField({
      workspaceId: req.workspaceId,
      ...body,
    });
  }

  @Get('agents')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'List configured AI Agents with tools and memory bindings' })
  listAgents(@Req() req: Request & { workspaceId: string }) {
    return this.service.listAgents(req.workspaceId);
  }

  @Post('agents')
  @RequirePermissions('ai:agent_manage')
  @ApiOperation({ summary: 'Create AI Agent with model, typed tool permissions, memory & approval gates' })
  createAgent(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(AiAgentCreateSchema)) body: z.infer<typeof AiAgentCreateSchema>,
  ) {
    return this.service.createAgent(req.workspaceId, user.userId, body);
  }

  @Post('agents/:agentId/run')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Execute AI Agent tool-calling loop with bounded steps and approval enforcement' })
  runAgent(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('agentId') agentId: string,
    @Body(
      new ZodValidationPipe(
        z.object({
          goal: z.string().min(1).max(8000),
          context: z.record(z.unknown()).default({}),
          approvalGranted: z.boolean().default(false),
        }),
      ),
    )
    body: { goal: string; context: Record<string, unknown>; approvalGranted: boolean },
  ) {
    return this.service.runAgent({
      workspaceId: req.workspaceId,
      actorUserId: user.userId,
      agentId,
      ...body,
    });
  }

  // --- AI Chat History & Sessions ---
  @Get('chat/sessions')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'List AI chat sessions with search and archive/pin filters' })
  listChatSessions(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Query('q') q?: string,
    @Query('isPinned') isPinned?: string,
    @Query('isArchived') isArchived?: string,
  ) {
    return this.service.listChatSessions(req.workspaceId, user.userId, {
      q,
      isPinned: isPinned !== undefined ? isPinned === 'true' : undefined,
      isArchived: isArchived !== undefined ? isArchived === 'true' : undefined,
    });
  }

  @Post('chat/sessions')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Create a new AI chat session' })
  createChatSession(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body() body: { title?: string; initialMessage?: string },
  ) {
    return this.service.createChatSession(req.workspaceId, user.userId, body);
  }

  @Get('chat/sessions/:id')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Get AI chat session with messages' })
  getChatSession(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('id') sessionId: string,
  ) {
    return this.service.getChatSession(req.workspaceId, user.userId, sessionId);
  }

  @Patch('chat/sessions/:id')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Update AI chat session title, pin, or archive status' })
  updateChatSession(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('id') sessionId: string,
    @Body() body: { title?: string; isPinned?: boolean; isArchived?: boolean },
  ) {
    return this.service.updateChatSession(req.workspaceId, user.userId, sessionId, body);
  }

  @Delete('chat/sessions/:id')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Delete AI chat session and its messages' })
  deleteChatSession(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('id') sessionId: string,
  ) {
    return this.service.deleteChatSession(req.workspaceId, user.userId, sessionId);
  }

  @Post('chat/sessions/:id/messages')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Add message to AI chat session' })
  addChatMessage(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('id') sessionId: string,
    @Body() body: { role: string; content: string; metadataJson?: any },
  ) {
    return this.service.addChatMessage(req.workspaceId, user.userId, sessionId, body);
  }

  // --- AI Workflow History ---
  @Get('workflow/history')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'List AI workflow history entries with search and archive filter' })
  listWorkflowHistory(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Query('q') q?: string,
    @Query('isArchived') isArchived?: string,
  ) {
    return this.service.listWorkflowHistory(req.workspaceId, user.userId, {
      q,
      isArchived: isArchived !== undefined ? isArchived === 'true' : undefined,
    });
  }

  @Post('workflow/history')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Save AI workflow history conversation, prompt, and snapshot' })
  saveWorkflowHistory(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Body() body: { title: string; prompt: string; workflowSnapshotJson: any; versionNumber?: number },
  ) {
    return this.service.saveWorkflowHistory(req.workspaceId, user.userId, body);
  }

  @Patch('workflow/history/:id')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Update AI workflow history title or archive status' })
  updateWorkflowHistory(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('id') historyId: string,
    @Body() body: { title?: string; isArchived?: boolean },
  ) {
    return this.service.updateWorkflowHistory(req.workspaceId, user.userId, historyId, body);
  }

  @Delete('workflow/history/:id')
  @RequirePermissions('ai:use')
  @ApiOperation({ summary: 'Delete AI workflow history entry' })
  deleteWorkflowHistory(
    @CurrentUser() user: AuthenticatedPrincipal,
    @Req() req: Request & { workspaceId: string },
    @Param('id') historyId: string,
  ) {
    return this.service.deleteWorkflowHistory(req.workspaceId, user.userId, historyId);
  }
}
