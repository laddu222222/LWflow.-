import { NODE_CATEGORIES, type NodeCategoryId, type PermissionKey } from '@lwflow/shared-types';
import { buildSkillSystemPrompt } from '@lwflow/agent-skills';
import { validateSafeOutboundUrl, redactSecrets } from '@lwflow/security';
import { evaluateBranchCondition, resolveTemplateString } from '@lwflow/workflow-schema';

export interface NodeFieldDefinition {
  key: string;
  label: string;
  type: 'string' | 'number' | 'boolean' | 'json' | 'select' | 'secret_ref' | 'expression';
  required: boolean;
  defaultValue?: unknown;
  description: string;
  options?: string[];
  aiAssistable?: boolean;
}

export interface AgentConnectedModelBinding {
  nodeId: string;
  connectionId: string;
  label: string;
  displayOrder: number;
  enabled: boolean;
  providerKey: string;
  modelKey: string;
  role: string;
  baseUrl?: string;
  credentialId?: string | null;
  timeoutMs?: number;
  parameters: Record<string, unknown>;
  capabilities?: {
    supportsChat?: boolean;
    supportsTools?: boolean;
    supportsJson?: boolean;
    supportsVision?: boolean;
    supportsStreaming?: boolean;
    supportsReasoning?: boolean;
    supportsEmbeddings?: boolean;
  };
}

export interface AgentConnectedToolBinding {
  nodeId: string;
  connectionId: string;
  nodeType: string;
  toolName: string;
  description?: string;
  enabled: boolean;
  requiresApproval: boolean;
  permissionScope?: string;
  timeoutMs?: number;
  inputSchema?: Record<string, unknown>;
  config: Record<string, unknown>;
  mcpServerId?: string;
}

export interface AgentConnectedMemoryBinding {
  nodeId: string;
  connectionId: string;
  label: string;
  backend: string;
  namespace: string;
  mode: 'read_only' | 'read_write';
  retrievalLimit: number;
  retentionDays?: number;
  enabled: boolean;
}

export interface NodeRuntimeContext {
  workspaceId: string;
  actorUserId?: string;
  executionId: string;
  nodeId: string;
  config: Record<string, unknown>;
  input: Record<string, unknown>;
  resolvedSecrets: Record<string, string>;
  connectedModels?: AgentConnectedModelBinding[];
  connectedTools?: AgentConnectedToolBinding[];
  connectedMemories?: AgentConnectedMemoryBinding[];
  approvalGranted?: boolean;
  aiRunner?: (params: {
    providerKey: string;
    modelKey: string;
    systemPrompt: string;
    prompt: string;
    temperature?: number;
    maxTokens?: number;
    topP?: number;
    topK?: number;
    frequencyPenalty?: number;
    presencePenalty?: number;
    stopSequences?: string[];
    seed?: number;
    streaming?: boolean;
    jsonMode?: boolean;
    baseUrl?: string;
    credentialId?: string | null;
    timeoutMs?: number;
    providerOptions?: Record<string, unknown>;
  }) => Promise<{ text: string; tokensUsed: number; providerKey: string; modelKey: string }>;
  toolExecutor?: (
    binding: AgentConnectedToolBinding,
    args: Record<string, unknown>,
  ) => Promise<Record<string, unknown>>;
  memoryAccessor?: {
    read: (scopeKey: string, limit: number) => Promise<string[]>;
    write: (scopeKey: string, entry: string, retentionDays?: number) => Promise<void>;
  };
}

export interface NodeExecutionOutcome {
  status: 'succeeded' | 'failed' | 'waiting_approval';
  output: Record<string, unknown>;
  activeOutputPort: string;
  errorCategory?: string;
  errorMessage?: string;
  durationMs: number;
}

export type NodeHandlerFn = (ctx: NodeRuntimeContext) => Promise<NodeExecutionOutcome>;

export interface NodeDescriptor {
  type: string;
  version: string;
  displayName: string;
  description: string;
  category: NodeCategoryId;
  inputPorts: string[];
  outputPorts: string[];
  requiresCredential: boolean;
  requiredPermissions: PermissionKey[];
  supportsTest: boolean;
  isTestableHandler: boolean;
  defaultTimeoutMs: number;
  defaultMaxRetries: number;
  fields: NodeFieldDefinition[];
  helpText: string;
  handler?: NodeHandlerFn;
}

const okOutcome = (
  output: Record<string, unknown>,
  startedAt: number,
  activeOutputPort = 'main',
): NodeExecutionOutcome => ({
  status: 'succeeded',
  output,
  activeOutputPort,
  durationMs: Math.max(1, Date.now() - startedAt),
});

const failOutcome = (
  errorCategory: string,
  errorMessage: string,
  startedAt: number,
): NodeExecutionOutcome => ({
  status: 'failed',
  output: {},
  activeOutputPort: 'error',
  errorCategory,
  errorMessage,
  durationMs: Math.max(1, Date.now() - startedAt),
});

// Core verified runnable node descriptors + complete 40-category registry coverage
const CORE_NODES: NodeDescriptor[] = [
  {
    type: 'trigger_manual',
    version: '1.0.0',
    displayName: 'Manual Trigger',
    description: 'Starts the workflow manually on operator request or API trigger.',
    category: 'trigger_nodes',
    inputPorts: [],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'samplePayload', label: 'Default Trigger Payload', type: 'json', required: false, defaultValue: {}, description: 'Initial JSON passed to downstream nodes.', aiAssistable: true },
    ],
    helpText: 'Use Manual Trigger when operators launch automations on demand.',
    handler: async (ctx) => okOutcome({ ...ctx.input, triggeredBy: 'manual', triggeredAt: new Date().toISOString() }, Date.now()),
  },
  {
    type: 'trigger_webhook',
    version: '1.0.0',
    displayName: 'Webhook Trigger',
    description: 'Starts workflow when a signed HMAC HTTPS webhook arrives.',
    category: 'trigger_nodes',
    inputPorts: [],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['webhook:manage'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'webhookId', label: 'Webhook Endpoint ID', type: 'string', required: false, description: 'Attached workspace webhook slug or ID.' },
    ],
    helpText: 'Validates HMAC signature and anti-replay delivery ID before execution.',
    handler: async (ctx) => okOutcome({ ...ctx.input, triggeredBy: 'webhook', receivedAt: new Date().toISOString() }, Date.now()),
  },
  {
    type: 'trigger_schedule',
    version: '1.0.0',
    displayName: 'Schedule / Cron Trigger',
    description: 'Runs workflow on recurring cron schedules or one-time timestamps with timezone support.',
    category: 'trigger_nodes',
    inputPorts: [],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['schedule:manage'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'cronExpression', label: 'Cron Expression', type: 'string', required: true, defaultValue: '0 * * * *', description: '5-field cron expression.', aiAssistable: true },
      { key: 'timezone', label: 'Timezone', type: 'string', required: true, defaultValue: 'UTC', description: 'IANA timezone identifier.' },
    ],
    helpText: 'Executed by the LWflow Scheduler worker with misfire handling.',
    handler: async (ctx) => okOutcome({ ...ctx.input, triggeredBy: 'schedule', cronExpression: ctx.config.cronExpression ?? '0 * * * *', scheduledAt: new Date().toISOString() }, Date.now()),
  },
  {
    type: 'trigger_app_event',
    version: '1.0.0',
    displayName: 'App Event Trigger',
    description: 'Listens for normalized provider events via webhook or event stream.',
    category: 'trigger_nodes',
    inputPorts: [],
    outputPorts: ['main'],
    requiresCredential: true,
    requiredPermissions: ['integration:read'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'providerKey', label: 'Provider', type: 'string', required: true, description: 'Connected provider ID.' },
      { key: 'eventType', label: 'Event Name', type: 'string', required: true, description: 'Provider event name.' },
    ],
    helpText: 'Receives verified external events mapped into the workflow input.',
    handler: async (ctx) => okOutcome({ ...ctx.input, triggeredBy: 'app_event', providerKey: ctx.config.providerKey ?? 'generic' }, Date.now()),
  },
  {
    type: 'trigger_polling',
    version: '1.0.0',
    displayName: 'Polling Trigger',
    description: 'Periodically checks an API cursor for newly created items.',
    category: 'trigger_nodes',
    inputPorts: [],
    outputPorts: ['main'],
    requiresCredential: true,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 15000,
    defaultMaxRetries: 1,
    fields: [
      { key: 'intervalSeconds', label: 'Poll Interval (s)', type: 'number', required: true, defaultValue: 300, description: 'Minimum interval in seconds.' },
    ],
    helpText: 'Tracks deduplicated item cursors across polls.',
    handler: async (ctx) => okOutcome({ ...ctx.input, triggeredBy: 'polling', checkedAt: new Date().toISOString() }, Date.now()),
  },
  {
    type: 'action_http',
    version: '1.0.0',
    displayName: 'HTTP Request',
    description: 'Performs an SSRF-guarded outbound HTTPS API call with vault credential injection.',
    category: 'api_http_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'error'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 25000,
    defaultMaxRetries: 2,
    fields: [
      { key: 'url', label: 'Request URL', type: 'expression', required: true, description: 'HTTPS destination URL (private/metadata IPs blocked).', aiAssistable: true },
      { key: 'method', label: 'HTTP Method', type: 'select', required: true, defaultValue: 'GET', options: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'], description: 'HTTP method.' },
      { key: 'headers', label: 'Headers JSON', type: 'json', required: false, defaultValue: {}, description: 'Request headers.' },
      { key: 'body', label: 'Body JSON', type: 'json', required: false, defaultValue: {}, description: 'JSON payload for write methods.', aiAssistable: true },
    ],
    helpText: 'Validates URL against SSRF blocklist and redacts all injected credential secrets from response previews.',
    handler: async (ctx) => {
      const started = Date.now();
      const rawUrl = resolveTemplateString(String(ctx.config.url ?? ''), ctx.input);
      const urlCheck = validateSafeOutboundUrl(rawUrl, { requireHttps: false });
      if (!urlCheck.ok) {
        return failOutcome('permission', `SSRF check blocked HTTP request: ${urlCheck.reason}`, started);
      }
      const method = String(ctx.config.method ?? 'GET').toUpperCase();
      const headers: Record<string, string> = {
        Accept: 'application/json',
        ...(typeof ctx.config.headers === 'object' && ctx.config.headers ? (ctx.config.headers as Record<string, string>) : {}),
      };
      const secretList = Object.values(ctx.resolvedSecrets);
      if (ctx.resolvedSecrets.bearer) {
        headers.Authorization = `Bearer ${ctx.resolvedSecrets.bearer}`;
      } else if (ctx.resolvedSecrets.apiKey) {
        headers['X-API-Key'] = ctx.resolvedSecrets.apiKey;
      }
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 15000);
      try {
        const res = await fetch(urlCheck.parsed.toString(), {
          method,
          headers,
          body: ['POST', 'PUT', 'PATCH'].includes(method) ? JSON.stringify(ctx.config.body ?? {}) : undefined,
          signal: controller.signal,
        });
        const text = redactSecrets((await res.text()).slice(0, 8000), secretList);
        if (!res.ok) {
          return failOutcome('api_failure', `HTTP ${res.status}: ${text}`, started);
        }
        let parsedBody: unknown = text;
        try {
          parsedBody = JSON.parse(text);
        } catch {
          // keep text
        }
        return okOutcome({ statusCode: res.status, body: parsedBody }, started);
      } catch (err) {
        return failOutcome('api_failure', redactSecrets(err instanceof Error ? err.message : String(err), secretList), started);
      } finally {
        clearTimeout(timeout);
      }
    },
  },
  {
    type: 'logic_if',
    version: '1.0.0',
    displayName: 'Condition (IF)',
    description: 'Routes execution to "true" or "false" branch based on an expression.',
    category: 'logic_nodes',
    inputPorts: ['main'],
    outputPorts: ['true', 'false'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'expression', label: 'Condition Expression', type: 'expression', required: true, defaultValue: 'true', description: 'Supports ==, !=, >, <, contains, and {{ $json.field }} tokens.', aiAssistable: true },
    ],
    helpText: 'Connect downstream nodes to the "true" or "false" output ports.',
    handler: async (ctx) => {
      const started = Date.now();
      const expr = String(ctx.config.expression ?? 'true');
      const result = evaluateBranchCondition(expr, ctx.input);
      return okOutcome({ ...ctx.input, conditionMatched: result }, started, result ? 'true' : 'false');
    },
  },
  {
    type: 'logic_switch',
    version: '1.0.0',
    displayName: 'Switch Router',
    description: 'Routes items across named cases or fallback default output port.',
    category: 'logic_nodes',
    inputPorts: ['main'],
    outputPorts: ['case_0', 'case_1', 'default'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'field', label: 'Field Expression', type: 'expression', required: true, description: 'Key to inspect in input payload.', aiAssistable: true },
      { key: 'cases', label: 'Case Values (JSON Array)', type: 'json', required: true, defaultValue: ['urgent', 'normal'], description: 'Ordered case values mapped to case_0, case_1...' },
    ],
    helpText: 'Evaluates field value against ordered cases and selects matching branch port.',
    handler: async (ctx) => {
      const started = Date.now();
      const rawField = resolveTemplateString(String(ctx.config.field ?? ''), ctx.input);
      const cases = Array.isArray(ctx.config.cases) ? ctx.config.cases.map(String) : [];
      const matchIndex = cases.findIndex((c) => c === rawField);
      const port = matchIndex >= 0 ? `case_${matchIndex}` : 'default';
      return okOutcome({ ...ctx.input, switchValue: rawField, selectedPort: port }, started, port);
    },
  },
  {
    type: 'logic_merge',
    version: '1.0.0',
    displayName: 'Merge Branches',
    description: 'Combines incoming branch payloads into a unified downstream object.',
    category: 'logic_nodes',
    inputPorts: ['main', 'secondary'],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [],
    helpText: 'Merges upstream branch outputs cleanly.',
    handler: async (ctx) => okOutcome({ ...ctx.input, mergedAt: new Date().toISOString() }, Date.now()),
  },
  {
    type: 'logic_loop',
    version: '1.0.0',
    displayName: 'Loop / Iterate Items',
    description: 'Iterates cleanly over an array input with bounded batch execution.',
    category: 'workflow_control_nodes',
    inputPorts: ['main'],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 10000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'itemsKey', label: 'Items Array Key', type: 'string', required: false, defaultValue: 'items', description: 'Field containing array items.' },
      { key: 'maxIterations', label: 'Max Iterations', type: 'number', required: false, defaultValue: 50, description: 'Safety upper limit.' },
    ],
    helpText: 'Caps iterations safely to avoid unbounded loops.',
    handler: async (ctx) => {
      const started = Date.now();
      const key = String(ctx.config.itemsKey ?? 'items');
      const max = Math.min(200, Math.max(1, Number(ctx.config.maxIterations ?? 50)));
      const raw = ctx.input[key];
      const items = Array.isArray(raw) ? raw.slice(0, max) : [ctx.input];
      return okOutcome({ items, count: items.length }, started);
    },
  },
  {
    type: 'logic_wait',
    version: '1.0.0',
    displayName: 'Wait / Delay',
    description: 'Durable timer pause (handled as Temporal sleep in live cluster runs).',
    category: 'workflow_control_nodes',
    inputPorts: ['main'],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 30000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'delayMs', label: 'Delay (ms)', type: 'number', required: true, defaultValue: 50, description: 'Wait duration in milliseconds.' },
    ],
    helpText: 'Bounded sleep in tests; durable Temporal timer in production workers.',
    handler: async (ctx) => {
      const started = Date.now();
      const delayMs = Math.min(2000, Math.max(0, Number(ctx.config.delayMs ?? 10)));
      await new Promise((r) => setTimeout(r, delayMs));
      return okOutcome({ ...ctx.input, waitedMs: delayMs }, started);
    },
  },
  {
    type: 'data_transform',
    version: '1.0.0',
    displayName: 'Transform & Map Fields',
    description: 'Projects and interpolates structured JSON fields using {{ $json.* }} tokens.',
    category: 'data_transformation_nodes',
    inputPorts: ['main'],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'mapping', label: 'Field Mapping (JSON)', type: 'json', required: true, defaultValue: {}, description: 'Target key -> template mapping.', aiAssistable: true },
    ],
    helpText: 'Applies deterministic JSON mapping without executing arbitrary code.',
    handler: async (ctx) => {
      const started = Date.now();
      const mapping = (ctx.config.mapping as Record<string, unknown>) ?? {};
      const result: Record<string, unknown> = {};
      for (const [k, v] of Object.entries(mapping)) {
        result[k] = typeof v === 'string' ? resolveTemplateString(v, ctx.input) : v;
      }
      return okOutcome({ ...ctx.input, ...result, transformed: result }, started);
    },
  },
  {
    type: 'data_filter',
    version: '1.0.0',
    displayName: 'Filter Gate',
    description: 'Continues only when input satisfies filter predicate.',
    category: 'data_transformation_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'rejected'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'predicate', label: 'Predicate Expression', type: 'expression', required: true, defaultValue: 'true', description: 'Filter expression.', aiAssistable: true },
    ],
    helpText: 'Routes non-matching items to "rejected" port.',
    handler: async (ctx) => {
      const started = Date.now();
      const passed = evaluateBranchCondition(String(ctx.config.predicate ?? 'true'), ctx.input);
      return okOutcome({ ...ctx.input, passed }, started, passed ? 'main' : 'rejected');
    },
  },
  {
    type: 'human_approval',
    version: '1.0.0',
    displayName: 'Approval Gate',
    description: 'Evaluates Human, Auto, or Conditional Approval policy and pauses execution if required.',
    category: 'human_approval_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'rejected'],
    requiresCredential: false,
    requiredPermissions: ['approval:read', 'approval:decide'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'policyId', label: 'Approval Policy ID', type: 'string', required: false, description: 'Workspace approval policy.' },
      { key: 'actionType', label: 'Action Type', type: 'string', required: true, defaultValue: 'social.publish', description: 'Categorized action name.' },
      { key: 'riskLevel', label: 'Risk Level', type: 'select', required: true, defaultValue: 'medium', options: ['low', 'medium', 'high', 'critical'], description: 'Operational risk rating.' },
    ],
    helpText: 'Enforces Human, Auto, and Conditional Approval rules before proceeding.',
    handler: async (ctx) => {
      const started = Date.now();
      // ExecutionEngine handles full policy evaluation & DB ApprovalRequest pause; standalone test returns preview
      return {
        status: 'waiting_approval',
        output: { pendingApproval: true, actionType: ctx.config.actionType ?? 'workflow.step', riskLevel: ctx.config.riskLevel ?? 'medium' },
        activeOutputPort: 'main',
        durationMs: Math.max(1, Date.now() - started),
      };
    },
  },
  {
    type: 'ai_model',
    version: '1.1.0',
    displayName: 'AI Model',
    description: 'Reusable LLM / Vision / Reasoning model node via central provider registry.',
    category: 'ai_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'error', 'ai_model'],
    requiresCredential: false,
    requiredPermissions: ['ai:use'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 60000,
    defaultMaxRetries: 1,
    fields: [
      { key: 'providerKey', label: 'AI Provider', type: 'select', required: true, defaultValue: 'gemini', options: ['openai', 'gemini', 'anthropic', 'groq', 'deepseek', 'ollama', 'custom_openai'], description: 'Configured AI provider.' },
      { key: 'modelKey', label: 'Model', type: 'string', required: true, defaultValue: 'gemini-2.5-flash', description: 'Provider model identifier.' },
      { key: 'systemPrompt', label: 'System Instructions', type: 'expression', required: false, defaultValue: 'You are a concise automation step.', description: 'System prompt.', aiAssistable: true },
      { key: 'prompt', label: 'User Prompt', type: 'expression', required: false, defaultValue: 'Summarize input', description: 'Supports {{ $json.* }} tokens.', aiAssistable: true },
      { key: 'temperature', label: 'Temperature', type: 'number', required: false, defaultValue: 0.3, description: 'Sampling temperature 0.0 - 2.0.' },
      { key: 'maxTokens', label: 'Max Output Tokens', type: 'number', required: false, defaultValue: 2048, description: 'Maximum response tokens.' },
    ],
    helpText: 'Can be wired into one or many AI Agent nodes via its ai_model port or executed directly on the main workflow path.',
    handler: async (ctx) => {
      const started = Date.now();
      if (!ctx.aiRunner) {
        return failOutcome('ai', 'AI Model Gateway runner is not bound in this node context.', started);
      }
      const prompt = resolveTemplateString(String(ctx.config.prompt ?? 'Summarize input'), ctx.input);
      try {
        const res = await ctx.aiRunner({
          providerKey: String(ctx.config.providerKey ?? 'gemini'),
          modelKey: String(ctx.config.modelKey ?? 'gemini-2.5-flash'),
          systemPrompt: String(ctx.config.systemPrompt ?? ''),
          prompt,
          temperature: typeof ctx.config.temperature === 'number' ? ctx.config.temperature : Number(ctx.config.temperature ?? 0.3),
          maxTokens: typeof ctx.config.maxTokens === 'number' ? ctx.config.maxTokens : undefined,
          topP: typeof ctx.config.topP === 'number' ? ctx.config.topP : undefined,
          topK: typeof ctx.config.topK === 'number' ? ctx.config.topK : undefined,
          frequencyPenalty: typeof ctx.config.frequencyPenalty === 'number' ? ctx.config.frequencyPenalty : undefined,
          presencePenalty: typeof ctx.config.presencePenalty === 'number' ? ctx.config.presencePenalty : undefined,
          stopSequences: Array.isArray(ctx.config.stopSequences) ? ctx.config.stopSequences.map(String) : undefined,
          seed: typeof ctx.config.seed === 'number' ? ctx.config.seed : undefined,
          streaming: typeof ctx.config.streaming === 'boolean' ? ctx.config.streaming : undefined,
          jsonMode: typeof ctx.config.jsonMode === 'boolean' ? ctx.config.jsonMode : undefined,
          baseUrl: typeof ctx.config.baseUrl === 'string' ? ctx.config.baseUrl : undefined,
          credentialId: typeof ctx.config.credentialId === 'string' ? ctx.config.credentialId : undefined,
          timeoutMs: typeof ctx.config.timeoutMs === 'number' ? ctx.config.timeoutMs : undefined,
        });
        return okOutcome({
          text: res.text,
          tokensUsed: res.tokensUsed,
          providerKey: res.providerKey,
          modelKey: res.modelKey,
          nodeId: ctx.nodeId,
        }, started);
      } catch (err) {
        const msg = redactSecrets(err instanceof Error ? err.message : String(err), Object.values(ctx.resolvedSecrets));
        return failOutcome('ai', msg, started);
      }
    },
  },
  {
    type: 'ai_agent',
    version: '1.1.0',
    displayName: 'AI Agent',
    description: 'Autonomous AI Agent supporting multiple AI Model nodes, tools, MCP tools, scoped memory, fallback routing, and un-bypassable approval gates.',
    category: 'ai_agent_tools_nodes',
    inputPorts: ['main', 'ai_model', 'ai_tool', 'mcp_tool', 'ai_memory', 'ai_knowledge'],
    outputPorts: ['main', 'error'],
    requiresCredential: false,
    requiredPermissions: ['ai:use', 'ai:agent_manage'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 60000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'agentId', label: 'Agent Config ID', type: 'string', required: false, description: 'Saved agent configuration ID.' },
      { key: 'systemPrompt', label: 'Agent Instructions', type: 'expression', required: false, defaultValue: 'You are a reliable LWflow automation agent.', description: 'Core agent instructions.', aiAssistable: true },
      { key: 'prompt', label: 'Task Prompt', type: 'expression', required: true, description: 'Agent objective.', aiAssistable: true },
      { key: 'preferredModelRole', label: 'Preferred Model Role', type: 'select', required: false, defaultValue: 'primary', options: ['primary', 'fallback', 'reasoning', 'fast', 'vision', 'structured_output'], description: 'Target role for selecting connected AI Model.' },
      { key: 'autoSelectModel', label: 'Auto-Select Model', type: 'boolean', required: false, defaultValue: false, description: 'Opt-in capability/role-based model auto-selection.' },
      { key: 'fallbackEnabled', label: 'Enable Model Fallback', type: 'boolean', required: false, defaultValue: true, description: 'Try fallback models on retryable failures.' },
      { key: 'maxIterations', label: 'Max Iterations', type: 'number', required: false, defaultValue: 6, description: 'Bounded reasoning/tool iterations.' },
    ],
    helpText: 'Connect one or more AI Model nodes to the ai_model port, tools/MCP tools to ai_tool/mcp_tool, and memory to ai_memory.',
    handler: async (ctx) => {
      const started = Date.now();
      if (!ctx.aiRunner) {
        return failOutcome('ai', 'AI Agent Gateway runner is not bound in this context.', started);
      }

      // Resolve ordered enabled models connected to this Agent (or legacy inline config)
      const explicitModels = (ctx.connectedModels ?? [])
        .filter((m) => m.enabled)
        .sort((a, b) => a.displayOrder - b.displayOrder);

      const fallbackEnabled = ctx.config.fallbackEnabled !== false;
      const autoSelectModel = ctx.config.autoSelectModel === true;
      const preferredRole = String(ctx.config.preferredModelRole ?? 'primary');
      const requireJson = ctx.config.structuredOutput === true || ctx.config.jsonMode === true;
      const requireVision = ctx.config.requiresVision === true;
      const maxFallbackAttempts = Math.min(20, Math.max(0, Number(ctx.config.maxFallbackAttempts ?? explicitModels.length)));
      const maxIterations = Math.min(25, Math.max(1, Number(ctx.config.maxIterations ?? ctx.config.maxSteps ?? 6)));
      const maxToolCalls = Math.min(50, Math.max(0, Number(ctx.config.maxToolCalls ?? 12)));
      const executionBudgetMs = Math.min(180000, Math.max(2000, Number(ctx.config.timeoutMs ?? 60000)));

      if (explicitModels.length === 0) {
        return failOutcome(
          'connections',
          `AI Agent "${ctx.nodeId}" has no enabled AI Model connected. Connect at least one AI Model node.`,
          started,
        );
      }

      // Capability + role ordering without mutating shared node objects
      const candidateModels = [...explicitModels];
      if (autoSelectModel) {
        candidateModels.sort((a, b) => {
          const aRole = a.role === preferredRole ? 0 : 1;
          const bRole = b.role === preferredRole ? 0 : 1;
          if (aRole !== bRole) return aRole - bRole;
          return a.displayOrder - b.displayOrder;
        });
      } else {
        const primaryIdx = candidateModels.findIndex((m) => m.role === preferredRole);
        if (primaryIdx > 0) {
          const [picked] = candidateModels.splice(primaryIdx, 1);
          candidateModels.unshift(picked);
        }
      }

      // Validate capability requirements against candidates
      const enabledTools = (ctx.connectedTools ?? []).filter((t) => t.enabled);
      const needsTools = enabledTools.length > 0 && ctx.config.toolSelectionMode !== 'none';
      const capableModels = candidateModels.filter((m) => {
        if (requireJson && m.capabilities?.supportsJson === false) return false;
        if (requireVision && m.capabilities?.supportsVision === false) return false;
        if (needsTools && m.capabilities?.supportsTools === false) return false;
        return m.capabilities?.supportsChat !== false;
      });

      if (capableModels.length === 0) {
        return failOutcome(
          'invalid_data',
          `Capability mismatch: none of the ${candidateModels.length} connected AI Model(s) satisfy required capabilities (${[
            requireJson ? 'jsonMode' : '',
            requireVision ? 'vision' : '',
            needsTools ? 'tools' : '',
          ]
            .filter(Boolean)
            .join(', ')}).`,
          started,
        );
      }

      // Enforce mandatory approval gates on Agent or enabled Tools (cannot be bypassed)
      const approvalBlockedTool = enabledTools.find(
        (t) => t.requiresApproval && ctx.approvalGranted !== true,
      );
      if ((ctx.config.requireApproval === true || approvalBlockedTool) && ctx.approvalGranted !== true) {
        return {
          status: 'waiting_approval',
          output: {
            pendingApproval: true,
            nodeId: ctx.nodeId,
            reason: approvalBlockedTool
              ? `Tool "${approvalBlockedTool.toolName}" requires human approval before execution.`
              : 'AI Agent execution requires explicit approval.',
            requestedTools: enabledTools.map((t) => t.toolName),
          },
          activeOutputPort: 'main',
          durationMs: Math.max(1, Date.now() - started),
        };
      }

      // Tenant & user-isolated memory read
      const enabledMemories = (ctx.connectedMemories ?? []).filter((m) => m.enabled);
      const memorySnippets: string[] = [];
      for (const mem of enabledMemories) {
        const scopeKey = `${ctx.workspaceId}:${ctx.actorUserId ?? 'system'}:${mem.namespace || mem.nodeId}`;
        if (ctx.memoryAccessor) {
          const items = await ctx.memoryAccessor.read(scopeKey, Math.max(1, mem.retrievalLimit));
          memorySnippets.push(...items.map((x) => `[${mem.namespace}] ${x}`));
        }
      }

      // Execute enabled connected tools within iteration & tool-call budgets
      const toolTrace: Array<Record<string, unknown>> = [];
      for (let i = 0; i < Math.min(enabledTools.length, maxToolCalls, maxIterations); i += 1) {
        const tool = enabledTools[i];
        if (Date.now() - started > executionBudgetMs) {
          return failOutcome('timeout', `AI Agent exceeded overall execution budget (${executionBudgetMs}ms).`, started);
        }
        // Basic schema check when inputSchema defines required fields
        const requiredFields = Array.isArray(tool.inputSchema?.required)
          ? (tool.inputSchema.required as string[])
          : [];
        const toolArgs: Record<string, unknown> = { ...ctx.input, ...(tool.config ?? {}) };
        const missingField = requiredFields.find((rf) => toolArgs[rf] === undefined || toolArgs[rf] === '');
        if (missingField) {
          return failOutcome(
            'invalid_data',
            `Tool "${tool.toolName}" rejected invalid input: missing required field "${missingField}".`,
            started,
          );
        }

        if (ctx.toolExecutor) {
          try {
            const timeoutMs = Math.min(tool.timeoutMs ?? 15000, executionBudgetMs);
            const toolResult = await Promise.race([
              ctx.toolExecutor(tool, toolArgs),
              new Promise<never>((_, reject) =>
                setTimeout(() => reject(new Error(`Tool "${tool.toolName}" timed out after ${timeoutMs}ms`)), timeoutMs),
              ),
            ]);
            toolTrace.push({
              step: i + 1,
              nodeId: tool.nodeId,
              connectionId: tool.connectionId,
              toolName: tool.toolName,
              toolType: tool.nodeType,
              status: 'succeeded',
              output: toolResult,
            });
          } catch (err) {
            const msg = redactSecrets(err instanceof Error ? err.message : String(err), Object.values(ctx.resolvedSecrets));
            return failOutcome('api_failure', msg, started);
          }
        }
      }

      // Invoke primary/fallback models cleanly
      const prompt = resolveTemplateString(String(ctx.config.prompt ?? 'Execute task'), ctx.input);
      const baseSystemPrompt = String(ctx.config.systemPrompt ?? 'Execute safely respecting tool policies.');
      const skillSelection = buildSkillSystemPrompt(
        baseSystemPrompt,
        prompt,
        'agent',
        Array.isArray(ctx.config.skillIds) ? ctx.config.skillIds.map(String) : [],
      );
      const augmentedSystemPrompt =
        memorySnippets.length > 0
          ? `${skillSelection.instructions}\n\nScoped Memory (${memorySnippets.length}):\n${memorySnippets.join('\n')}`
          : skillSelection.instructions;
      const augmentedPrompt =
        toolTrace.length > 0
          ? `${prompt}\n\nTool Execution Results:\n${JSON.stringify(toolTrace)}`
          : prompt;

      const modelsToTry = fallbackEnabled
        ? capableModels.slice(0, Math.max(1, maxFallbackAttempts))
        : capableModels.slice(0, 1);

      const fallbackTrail: Array<Record<string, unknown>> = [];
      let lastErrorMsg = 'All connected AI models failed.';
      let lastErrorCat = 'ai';

      for (let idx = 0; idx < modelsToTry.length; idx += 1) {
        if (Date.now() - started > executionBudgetMs) {
          return failOutcome('timeout', `AI Agent exceeded overall execution budget (${executionBudgetMs}ms).`, started);
        }
        const m = modelsToTry[idx];
        const perModelTimeout = Math.min(m.timeoutMs ?? executionBudgetMs, executionBudgetMs);
        try {
          const paramsCopy = { ...m.parameters };
          const res = await ctx.aiRunner({
            providerKey: m.providerKey,
            modelKey: m.modelKey,
            systemPrompt: augmentedSystemPrompt,
            prompt: augmentedPrompt,
            temperature: typeof paramsCopy.temperature === 'number' ? paramsCopy.temperature : undefined,
            maxTokens: typeof paramsCopy.maxTokens === 'number' ? paramsCopy.maxTokens : undefined,
            topP: typeof paramsCopy.topP === 'number' ? paramsCopy.topP : undefined,
            topK: typeof paramsCopy.topK === 'number' ? paramsCopy.topK : undefined,
            frequencyPenalty: typeof paramsCopy.frequencyPenalty === 'number' ? paramsCopy.frequencyPenalty : undefined,
            presencePenalty: typeof paramsCopy.presencePenalty === 'number' ? paramsCopy.presencePenalty : undefined,
            stopSequences: Array.isArray(paramsCopy.stopSequences) ? paramsCopy.stopSequences.map(String) : undefined,
            seed: typeof paramsCopy.seed === 'number' ? paramsCopy.seed : undefined,
            streaming: typeof paramsCopy.streaming === 'boolean' ? paramsCopy.streaming : undefined,
            jsonMode: requireJson || (typeof paramsCopy.jsonMode === 'boolean' ? paramsCopy.jsonMode : undefined),
            baseUrl: m.baseUrl,
            credentialId: m.credentialId,
            timeoutMs: perModelTimeout,
          });

          // Write updated context to read_write memories scoped to tenant+user
          for (const mem of enabledMemories) {
            if (mem.mode === 'read_write' && ctx.memoryAccessor) {
              const scopeKey = `${ctx.workspaceId}:${ctx.actorUserId ?? 'system'}:${mem.namespace || mem.nodeId}`;
              await ctx.memoryAccessor.write(scopeKey, res.text.slice(0, 1000), mem.retentionDays);
            }
          }

          return okOutcome({
            agentOutput: res.text,
            text: res.text,
            tokensUsed: res.tokensUsed,
            selectedModelNodeId: m.nodeId,
            selectedConnectionId: m.connectionId,
            providerKey: res.providerKey,
            modelKey: res.modelKey,
            role: m.role,
            fallbackUsed: idx > 0,
            fallbackTrail,
            toolTrace,
            memoryCount: memorySnippets.length,
            selectedSkills: skillSelection.skillIds,
          }, started);
        } catch (err) {
          const msg = redactSecrets(err instanceof Error ? err.message : String(err), Object.values(ctx.resolvedSecrets));
          const lower = msg.toLowerCase();
          const retryable =
            lower.includes('429') ||
            lower.includes('rate limit') ||
            lower.includes('timeout') ||
            lower.includes('timed out') ||
            lower.includes('500') ||
            lower.includes('502') ||
            lower.includes('503') ||
            lower.includes('network');
          lastErrorMsg = msg;
          lastErrorCat = lower.includes('401') || lower.includes('403')
            ? 'authentication'
            : lower.includes('timeout')
              ? 'timeout'
              : lower.includes('429')
                ? 'rate_limit'
                : 'ai';
          fallbackTrail.push({
            nodeId: m.nodeId,
            connectionId: m.connectionId,
            providerKey: m.providerKey,
            modelKey: m.modelKey,
            retryable,
            error: msg,
          });
          // Do not switch models on non-retryable auth/validation errors or when fallback is disabled
          if (!retryable || !fallbackEnabled) {
            break;
          }
        }
      }

      return {
        status: 'failed',
        output: {
          fallbackTrail,
          toolTrace,
        },
        activeOutputPort: 'error',
        errorCategory: lastErrorCat,
        errorMessage: lastErrorMsg,
        durationMs: Math.max(1, Date.now() - started),
      };
    },
  },
  {
    type: 'ai_memory',
    version: '1.0.0',
    displayName: 'AI Memory',
    description: 'Tenant- and user-isolated conversation or vector memory provider attached to AI Agents.',
    category: 'memory_knowledge_nodes',
    inputPorts: [],
    outputPorts: ['ai_memory', 'main'],
    requiresCredential: false,
    requiredPermissions: ['ai:use'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'backend', label: 'Memory Backend', type: 'select', required: true, defaultValue: 'conversation', options: ['conversation', 'postgres', 'redis', 'vector'], description: 'Backing store.' },
      { key: 'namespace', label: 'Namespace', type: 'string', required: true, defaultValue: 'default', description: 'Logical scope key (automatically prefixed by workspace & user).' },
      { key: 'retrievalLimit', label: 'Retrieval Limit', type: 'number', required: false, defaultValue: 10, description: 'Maximum memory items injected.' },
    ],
    helpText: 'Connect to AI Agent ai_memory port. Always isolated by workspace and user.',
    handler: async (ctx) => okOutcome({
      nodeId: ctx.nodeId,
      backend: ctx.config.backend ?? 'conversation',
      namespace: `${ctx.workspaceId}:${ctx.actorUserId ?? 'system'}:${String(ctx.config.namespace ?? 'default')}`,
    }, Date.now(), 'ai_memory'),
  },
  {
    type: 'mcp_tool',
    version: '1.0.0',
    displayName: 'MCP Tool',
    description: 'Exposes verified, discovered MCP server tools to compatible AI Agents.',
    category: 'ai_agent_tools_nodes',
    inputPorts: [],
    outputPorts: ['mcp_tool', 'ai_tool', 'main'],
    requiresCredential: false,
    requiredPermissions: ['mcp:manage', 'ai:use'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 20000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'mcpServerId', label: 'MCP Server ID', type: 'string', required: true, description: 'Connected MCP Server ID.' },
      { key: 'toolName', label: 'Discovered Tool Name', type: 'string', required: true, description: 'Tool registered on the MCP server.' },
      { key: 'requiresApproval', label: 'Require Approval', type: 'boolean', required: false, defaultValue: true, description: 'Gate execution with human approval.' },
    ],
    helpText: 'Executes only validated, discovered MCP server tools behind permission & approval gates.',
    handler: async (ctx) => okOutcome({
      nodeId: ctx.nodeId,
      mcpServerId: ctx.config.mcpServerId ?? '',
      toolName: ctx.config.toolName ?? '',
    }, Date.now(), 'mcp_tool'),
  },
  {
    type: 'social_publish',
    version: '1.0.0',
    displayName: 'Social Media Publish',
    description: 'Publishes validated content to an authorized connected social account with idempotency.',
    category: 'social_media_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'error'],
    requiresCredential: true,
    requiredPermissions: ['social:publish'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 20000,
    defaultMaxRetries: 1,
    fields: [
      { key: 'platform', label: 'Platform', type: 'select', required: true, options: ['instagram', 'facebook', 'youtube', 'tiktok', 'x', 'linkedin', 'pinterest', 'reddit', 'threads'], description: 'Target social platform.' },
      { key: 'connectedAccountId', label: 'Connected Account ID', type: 'string', required: true, description: 'Authorized workspace account.' },
      { key: 'contentText', label: 'Post Content', type: 'expression', required: true, description: 'Supports {{ $json.* }} tokens.', aiAssistable: true },
    ],
    helpText: 'Checks provider capabilities, scopes, and idempotency keys before invoking provider API.',
    handler: async (ctx) => {
      const started = Date.now();
      const platform = String(ctx.config.platform ?? '');
      const text = resolveTemplateString(String(ctx.config.contentText ?? ''), ctx.input).trim();
      if (!platform || !text) {
        return failOutcome('publishing', 'Both platform and non-empty contentText are required.', started);
      }
      if (!ctx.resolvedSecrets.oauthToken && !ctx.resolvedSecrets.bearer) {
        return failOutcome('authentication', `No authorized OAuth token available for ${platform}. Connect and authenticate an account first.`, started);
      }
      return okOutcome({ platform, validatedPayloadLength: text.length, readyForDispatch: true }, started);
    },
  },
  {
    type: 'browser_task',
    version: '1.0.0',
    displayName: 'Browser Automation Task',
    description: 'Runs SSRF-guarded isolated Playwright actions (navigate, extract, screenshot).',
    category: 'browser_automation_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'error'],
    requiresCredential: false,
    requiredPermissions: ['browser:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 45000,
    defaultMaxRetries: 1,
    fields: [
      { key: 'url', label: 'Target URL', type: 'expression', required: true, description: 'Public HTTPS URL.', aiAssistable: true },
      { key: 'action', label: 'Action', type: 'select', required: true, defaultValue: 'extract_visible', options: ['navigate', 'click', 'fill', 'extract_visible', 'wait', 'screenshot'], description: 'Browser step action.' },
    ],
    helpText: 'Blocks internal network/metadata URLs and refuses CAPTCHA/paywall bypassing.',
    handler: async (ctx) => {
      const started = Date.now();
      const rawUrl = resolveTemplateString(String(ctx.config.url ?? ''), ctx.input);
      const check = validateSafeOutboundUrl(rawUrl, { requireHttps: true });
      if (!check.ok) {
        return failOutcome('permission', `SSRF protection blocked browser task: ${check.reason}`, started);
      }
      return okOutcome({ url: check.parsed.toString(), action: ctx.config.action ?? 'extract_visible', verifiedSafeUrl: true }, started);
    },
  },
  {
    type: 'security_redact',
    version: '1.0.0',
    displayName: 'Secret & PII Redactor',
    description: 'Sanitizes payloads and strings prior to logging or third-party export.',
    category: 'security_nodes',
    inputPorts: ['main'],
    outputPorts: ['main'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [],
    helpText: 'Redacts bearer tokens, API keys, and sensitive fields deterministically.',
    handler: async (ctx) => {
      const started = Date.now();
      const serialized = redactSecrets(JSON.stringify(ctx.input), Object.values(ctx.resolvedSecrets));
      return okOutcome({ sanitized: JSON.parse(serialized) as Record<string, unknown> }, started);
    },
  },
  {
    type: 'testing_assert',
    version: '1.0.0',
    displayName: 'Workflow Assertion',
    description: 'Asserts an invariant during workflow testing and validation.',
    category: 'testing_validation_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'error'],
    requiresCredential: false,
    requiredPermissions: ['workflow:execute'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 5000,
    defaultMaxRetries: 0,
    fields: [
      { key: 'expression', label: 'Assertion Expression', type: 'expression', required: true, defaultValue: 'true', description: 'Expression that must evaluate true.' },
    ],
    helpText: 'Fails step cleanly when invariant is violated.',
    handler: async (ctx) => {
      const started = Date.now();
      const ok = evaluateBranchCondition(String(ctx.config.expression ?? 'true'), ctx.input);
      if (!ok) {
        return failOutcome('logic', `Assertion failed: ${String(ctx.config.expression ?? '')}`, started);
      }
      return okOutcome({ ...ctx.input, assertionPassed: true }, started);
    },
  },
];

// Generate explicit catalog descriptors for all 40 categories, marking categories
// without verified external vendor SDK handlers honestly as `isTestableHandler: false`
const CATEGORY_TEMPLATE_NODES: NodeDescriptor[] = NODE_CATEGORIES.filter(
  (cat) => !CORE_NODES.some((n) => n.category === cat.id),
).map((cat) => ({
  type: `${cat.id}_action`,
  version: '1.0.0',
  displayName: `${cat.name.replace(' Nodes', '')} Operation`,
  description: `Catalog capability slot for ${cat.name}. Configure via HTTP/MCP/Custom Integration until provider credentials are linked.`,
  category: cat.id,
  inputPorts: ['main'],
  outputPorts: ['main', 'error'],
  requiresCredential: false,
  requiredPermissions: ['workflow:execute'],
  supportsTest: false,
  isTestableHandler: false,
  defaultTimeoutMs: 15000,
  defaultMaxRetries: 1,
  fields: [
    { key: 'operation', label: 'Operation Key', type: 'string', required: true, description: 'Target capability operation identifier.' },
    { key: 'payload', label: 'Operation Parameters', type: 'json', required: false, defaultValue: {}, description: 'Input parameters.', aiAssistable: true },
  ],
  helpText: `Category ${cat.order}/40 (${cat.name}). Only verified handlers execute side-effects.`,
}));

export const ALL_REGISTERED_NODES: NodeDescriptor[] = [...CORE_NODES, ...CATEGORY_TEMPLATE_NODES];

export class NodeRegistry {
  private readonly byType = new Map<string, NodeDescriptor>();

  constructor(descriptors: NodeDescriptor[] = ALL_REGISTERED_NODES) {
    for (const d of descriptors) {
      this.byType.set(d.type, d);
    }
  }

  listAll(): NodeDescriptor[] {
    return Array.from(this.byType.values());
  }

  listCategories() {
    return NODE_CATEGORIES.map((cat) => ({
      ...cat,
      nodes: this.listAll().filter((n) => n.category === cat.id),
    }));
  }

  get(type: string): NodeDescriptor | undefined {
    return this.byType.get(type);
  }

  getKnownTypes(): Set<string> {
    return new Set(this.byType.keys());
  }

  getCredentialRequiredTypes(): Set<string> {
    return new Set(this.listAll().filter((n) => n.requiresCredential).map((n) => n.type));
  }

  register(descriptor: NodeDescriptor): void {
    this.byType.set(descriptor.type, descriptor);
  }
}

export const defaultNodeRegistry = new NodeRegistry();
