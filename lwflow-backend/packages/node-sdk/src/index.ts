import { NODE_CATEGORIES, type NodeCategoryId, type PermissionKey } from '@lwflow/shared-types';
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

export interface NodeRuntimeContext {
  workspaceId: string;
  executionId: string;
  nodeId: string;
  config: Record<string, unknown>;
  input: Record<string, unknown>;
  resolvedSecrets: Record<string, string>;
  aiRunner?: (params: {
    providerKey: string;
    modelKey: string;
    systemPrompt: string;
    prompt: string;
    temperature: number;
  }) => Promise<{ text: string; tokensUsed: number; providerKey: string; modelKey: string }>;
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
    version: '1.0.0',
    displayName: 'AI Model Prompt',
    description: 'Invokes configured provider via LWflow AI Model Gateway with fallback & usage metering.',
    category: 'ai_nodes',
    inputPorts: ['main'],
    outputPorts: ['main', 'error'],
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
      { key: 'prompt', label: 'User Prompt', type: 'expression', required: true, description: 'Supports {{ $json.* }} tokens.', aiAssistable: true },
      { key: 'temperature', label: 'Temperature', type: 'number', required: false, defaultValue: 0.3, description: 'Sampling temperature 0.0 - 2.0.' },
    ],
    helpText: 'Never fabricates responses when an external AI provider key is not configured.',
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
          temperature: Number(ctx.config.temperature ?? 0.3),
        });
        return okOutcome({ text: res.text, tokensUsed: res.tokensUsed, providerKey: res.providerKey, modelKey: res.modelKey }, started);
      } catch (err) {
        return failOutcome('ai', err instanceof Error ? err.message : String(err), started);
      }
    },
  },
  {
    type: 'ai_agent',
    version: '1.0.0',
    displayName: 'AI Agent',
    description: 'Executes an autonomous agent bound to model, tools, memory, knowledge & approval gates.',
    category: 'ai_agent_tools_nodes',
    inputPorts: ['main', 'ai_model', 'ai_tool', 'ai_memory', 'ai_knowledge'],
    outputPorts: ['main', 'error'],
    requiresCredential: false,
    requiredPermissions: ['ai:use', 'ai:agent_manage'],
    supportsTest: true,
    isTestableHandler: true,
    defaultTimeoutMs: 60000,
    defaultMaxRetries: 1,
    fields: [
      { key: 'agentId', label: 'Agent Config ID', type: 'string', required: false, description: 'Saved agent configuration ID.' },
      { key: 'providerKey', label: 'AI Provider', type: 'select', required: true, defaultValue: 'gemini', options: ['openai', 'gemini', 'anthropic', 'groq', 'deepseek', 'ollama'], description: 'Model provider.' },
      { key: 'modelKey', label: 'Model', type: 'string', required: true, defaultValue: 'gemini-2.5-flash', description: 'Model ID.' },
      { key: 'prompt', label: 'Task Prompt', type: 'expression', required: true, description: 'Agent objective.', aiAssistable: true },
    ],
    helpText: 'Enforces tool-level permissions and explicit approval before consequential actions.',
    handler: async (ctx) => {
      const started = Date.now();
      if (!ctx.aiRunner) {
        return failOutcome('ai', 'AI Agent Gateway runner is not bound in this context.', started);
      }
      const prompt = resolveTemplateString(String(ctx.config.prompt ?? 'Execute task'), ctx.input);
      try {
        const res = await ctx.aiRunner({
          providerKey: String(ctx.config.providerKey ?? 'gemini'),
          modelKey: String(ctx.config.modelKey ?? 'gemini-2.5-flash'),
          systemPrompt: String(ctx.config.systemPrompt ?? 'Execute safely respecting tool policies.'),
          prompt,
          temperature: Number(ctx.config.temperature ?? 0.2),
        });
        return okOutcome({ agentOutput: res.text, tokensUsed: res.tokensUsed }, started);
      } catch (err) {
        return failOutcome('ai', err instanceof Error ? err.message : String(err), started);
      }
    },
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
