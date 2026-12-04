import { z } from 'zod';
import {
  AI_MODEL_ROLES,
  AI_PROVIDER_KEYS,
  SOCIAL_PLATFORMS,
  SYSTEM_ROLES,
  WORKFLOW_CONNECTION_TYPES,
  WORKFLOW_STATUSES,
} from '@lwflow/shared-types';

export const RegisterSchema = z.object({
  email: z.string().email().max(180),
  password: z.string().min(8).max(128),
  displayName: z.string().min(1).max(80),
  workspaceName: z.string().min(1).max(80).optional(),
});

export const LoginSchema = z.object({
  email: z.string().email().max(180),
  password: z.string().min(1).max(128),
  mfaCode: z.string().regex(/^\d{6}$/).optional(),
  deviceName: z.string().max(80).optional(),
  deviceType: z.enum(['android', 'web', 'cli', 'other']).optional(),
});

export const RefreshTokenSchema = z.object({
  refreshToken: z.string().min(20).max(512),
});

export const PasswordResetRequestSchema = z.object({
  email: z.string().email(),
});

export const PasswordResetConfirmSchema = z.object({
  token: z.string().min(16),
  newPassword: z.string().min(8).max(128),
});

export const WorkspaceCreateSchema = z.object({
  name: z.string().min(1).max(80),
  environment: z.enum(['production', 'staging', 'sandbox']).default('production'),
});

export const WorkspaceInviteSchema = z.object({
  email: z.string().email(),
  role: z.enum(SYSTEM_ROLES).default('EDITOR'),
  customRoleId: z.string().optional(),
});

export const WorkflowNodeDtoSchema = z
  .object({
    id: z.string().min(1).max(64),
    type: z.string().min(1).max(80),
    version: z.string().default('1.0.0'),
    category: z.string().default('utility_nodes'),
    label: z.string().min(1).max(120),
    config: z.record(z.unknown()).default({}),
    inputPorts: z.array(z.string()).default(['main']),
    outputPorts: z.array(z.string()).default(['main']),
    posX: z.number().default(80),
    posY: z.number().default(80),
    credentialId: z.string().nullable().optional(),
    enabled: z.boolean().default(true),
    executionSettings: z
      .object({
        timeoutMs: z.number().int().min(500).max(300000).default(30000),
        maxRetries: z.number().int().min(0).max(5).default(2),
        continueOnFail: z.boolean().default(false),
      })
      .passthrough()
      .default({ timeoutMs: 30000, maxRetries: 2, continueOnFail: false }),
  })
  .passthrough();

export const AiModelParametersSchema = z
  .object({
    temperature: z.number().min(0).max(2).optional(),
    maxTokens: z.number().int().min(1).max(200000).optional(),
    topP: z.number().min(0).max(1).optional(),
    topK: z.number().int().min(1).max(500).optional(),
    frequencyPenalty: z.number().min(-2).max(2).optional(),
    presencePenalty: z.number().min(-2).max(2).optional(),
    stopSequences: z.array(z.string().max(128)).max(16).optional(),
    seed: z.number().int().optional(),
    streaming: z.boolean().optional(),
    jsonMode: z.boolean().optional(),
    providerOptions: z.record(z.unknown()).optional(),
  })
  .passthrough();

export const WorkflowConnectionSettingsSchema = z
  .object({
    role: z.enum(AI_MODEL_ROLES).optional(),
    priority: z.number().int().min(0).optional(),
    timeoutMs: z.number().int().min(500).max(300000).optional(),
    requiresApproval: z.boolean().optional(),
    permissionScope: z.string().max(120).optional(),
    parameterOverrides: AiModelParametersSchema.optional(),
    memoryMode: z.enum(['read_only', 'read_write']).optional(),
    memoryNamespace: z.string().max(120).optional(),
    retrievalLimit: z.number().int().min(1).max(100).optional(),
    retentionDays: z.number().int().min(1).max(3650).optional(),
    custom: z.record(z.unknown()).optional(),
  })
  .passthrough();

export const WorkflowConnectionDtoSchema = z
  .object({
    id: z.string().min(1).max(64),
    workflowId: z.string().max(64).optional(),
    sourceId: z.string().min(1).max(64),
    targetId: z.string().min(1).max(64),
    sourceOutputPort: z.string().default('main'),
    targetInputPort: z.string().default('main'),
    sourcePortId: z.string().optional(),
    targetPortId: z.string().optional(),
    connectionType: z.enum(WORKFLOW_CONNECTION_TYPES).default('sequential'),
    displayOrder: z.number().int().min(0).default(0),
    enabled: z.boolean().default(true),
    settings: WorkflowConnectionSettingsSchema.default({}),
    dataMapping: z.record(z.string()).default({}),
    createdAt: z.string().optional(),
    updatedAt: z.string().optional(),
  })
  .passthrough();

export const WorkflowCreateSchema = z.object({
  name: z.string().min(1).max(120),
  description: z.string().max(1000).optional(),
  folderId: z.string().nullable().optional(),
  status: z.enum(WORKFLOW_STATUSES).default('draft'),
  tags: z.array(z.string().max(40)).max(20).default([]),
  nodes: z.array(WorkflowNodeDtoSchema).default([]),
  connections: z.array(WorkflowConnectionDtoSchema).default([]),
});

export const WorkflowUpdateSchema = WorkflowCreateSchema.partial().extend({
  changelog: z.string().max(300).optional(),
});

export const ExecuteWorkflowSchema = z.object({
  mode: z.enum(['live', 'test_preview', 'agent_run']).default('live'),
  triggerType: z.enum(['manual', 'schedule', 'webhook', 'app_event', 'polling']).default('manual'),
  payload: z.record(z.unknown()).default({}),
  idempotencyKey: z.string().max(128).optional(),
});

export const NodeTestSchema = z.object({
  nodeType: z.string().min(1),
  config: z.record(z.unknown()).default({}),
  inputPayload: z.record(z.unknown()).default({}),
  credentialId: z.string().optional(),
});

export const ApprovalPolicyCreateSchema = z.object({
  name: z.string().min(1).max(120),
  description: z.string().max(500).optional(),
  mode: z.enum(['human', 'auto', 'conditional']),
  rules: z
    .array(
      z.object({
        name: z.string().min(1).max(120),
        priority: z.number().int().min(1).max(1000).default(100),
        condition: z.object({
          actionTypes: z.array(z.string()).optional(),
          appKeys: z.array(z.string()).optional(),
          accountIds: z.array(z.string()).optional(),
          maxRiskLevel: z.enum(['low', 'medium', 'high', 'critical']).optional(),
          allowedHoursUtc: z.tuple([z.number().int().min(0).max(23), z.number().int().min(0).max(23)]).optional(),
          contentMustNotMatch: z.array(z.string()).optional(),
        }),
        outcome: z.enum(['human', 'auto']),
        requireCriticalExplicit: z.boolean().default(true),
      }),
    )
    .default([]),
});

export const ApprovalDecisionSchema = z.object({
  decision: z.enum(['approved', 'edited_and_approved', 'rejected', 'changes_requested']),
  comment: z.string().max(1000).optional(),
  editedPayload: z.record(z.unknown()).optional(),
  idempotencyKey: z.string().max(128).optional(),
});

export const CredentialCreateSchema = z.object({
  providerKey: z.string().min(1).max(80),
  name: z.string().min(1).max(120),
  authType: z.enum(['oauth2', 'bearer', 'api_key', 'basic', 'bot_token', 'hmac']),
  rawSecret: z.string().min(1).max(8192),
  scopes: z.array(z.string()).max(40).default([]),
  accountLabel: z.string().max(120).optional(),
});

export const SocialPublishSchema = z.object({
  connectedAccountId: z.string().min(1),
  platform: z.enum(SOCIAL_PLATFORMS),
  contentText: z.string().min(1).max(4000),
  mediaUrls: z.array(z.string().url()).max(10).default([]),
  scheduledFor: z.string().datetime().optional(),
  idempotencyKey: z.string().min(8).max(128),
  approvalPolicyId: z.string().optional(),
});

export const AiGenerateWorkflowSchema = z.object({
  prompt: z.string().min(5).max(4000),
  providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
  modelKey: z.string().max(100).optional(),
  saveAsDraft: z.boolean().default(true),
});

export const AiEnhancePromptSchema = z.object({
  prompt: z.string().min(3).max(4000),
});

export const AiFieldAssistSchema = z.object({
  nodeType: z.string().min(1),
  operation: z.string().default('default'),
  fieldId: z.string().min(1),
  fieldDescription: z.string().default(''),
  currentValue: z.string().default(''),
  workflowContext: z.record(z.unknown()).default({}),
});

export const AiAgentCreateSchema = z.object({
  name: z.string().min(1).max(120),
  description: z.string().max(500).optional(),
  providerKey: z.enum(AI_PROVIDER_KEYS).default('gemini'),
  modelKey: z.string().default('gemini-2.5-flash'),
  systemPrompt: z.string().max(4000).default('You are a helpful LWflow automation agent.'),
  temperature: z.number().min(0).max(2).default(0.3),
  maxSteps: z.number().int().min(1).max(20).default(8),
  timeoutMs: z.number().int().min(1000).max(120000).default(60000),
  requireApproval: z.boolean().default(true),
  tools: z
    .array(
      z.object({
        toolType: z.string().min(1),
        toolName: z.string().min(1),
        requiresApproval: z.boolean().default(true),
        config: z.record(z.unknown()).default({}),
      }),
    )
    .default([]),
  memories: z
    .array(
      z.object({
        backend: z.enum(['conversation', 'postgres', 'redis', 'vector']),
        sourceType: z.enum(['pdf', 'document', 'website', 'database', 'file_search']).optional(),
        sourceRef: z.string().min(1),
      }),
    )
    .default([]),
});

export const ScheduleCreateSchema = z.object({
  workflowId: z.string().min(1),
  name: z.string().min(1).max(120),
  cronExpression: z.string().max(100).optional(),
  runAt: z.string().datetime().optional(),
  timezone: z.string().default('UTC'),
  misfirePolicy: z.enum(['skip', 'run_once']).default('skip'),
  enabled: z.boolean().default(true),
});

export const WebhookCreateSchema = z.object({
  workflowId: z.string().min(1).optional(),
  name: z.string().min(1).max(120),
  rateLimitPerMin: z.number().int().min(1).max(10000).default(120),
});

export const BrowserTaskSchema = z.object({
  url: z.string().url(),
  actions: z
    .array(
      z.object({
        type: z.enum(['navigate', 'click', 'fill', 'extract_visible', 'wait', 'screenshot', 'download']),
        selector: z.string().max(300).optional(),
        value: z.string().max(2000).optional(),
        waitMs: z.number().int().min(0).max(30000).optional(),
        consequential: z.boolean().default(false),
      }),
    )
    .min(1)
    .max(25),
  approvalId: z.string().optional(),
});
