// Canonical Shared Types across LWflow Backend API, Workers, and SDKs

export type ApiResponseEnvelope<T> = {
  success: true;
  data: T;
  meta?: {
    requestId: string;
    timestamp: string;
    pagination?: PaginationMeta;
  };
};

export type ApiErrorEnvelope = {
  success: false;
  error: {
    code: ErrorCode;
    message: string;
    category: ErrorCategory;
    details?: unknown;
    requestId?: string;
  };
};

export type PaginationMeta = {
  page: number;
  limit: number;
  total: number;
  totalPages: number;
};

export type ErrorCode =
  | 'VALIDATION_ERROR'
  | 'UNAUTHORIZED'
  | 'FORBIDDEN'
  | 'NOT_FOUND'
  | 'CONFLICT'
  | 'RATE_LIMITED'
  | 'SSRF_BLOCKED'
  | 'APPROVAL_REQUIRED'
  | 'CREDENTIAL_ERROR'
  | 'GRAPH_INVALID'
  | 'PROVIDER_ERROR'
  | 'TIMEOUT_ERROR'
  | 'INTERNAL_ERROR';

export type ErrorCategory =
  | 'authentication'
  | 'connections'
  | 'missing_information'
  | 'invalid_data'
  | 'api_failure'
  | 'timeout'
  | 'permission'
  | 'logic'
  | 'mapping'
  | 'rate_limit'
  | 'server_failure'
  | 'code_execution'
  | 'trigger'
  | 'ai'
  | 'publishing';

export const SYSTEM_ROLES = [
  'OWNER',
  'ADMIN',
  'MANAGER',
  'EDITOR',
  'OPERATOR',
  'VIEWER',
  'CUSTOM',
] as const;
export type SystemRole = (typeof SYSTEM_ROLES)[number];

export const PERMISSION_KEYS = [
  'workspace:read',
  'workspace:manage',
  'workspace:billing',
  'member:invite',
  'member:manage',
  'role:manage',
  'workflow:read',
  'workflow:create',
  'workflow:edit',
  'workflow:delete',
  'workflow:activate',
  'workflow:execute',
  'execution:read',
  'execution:cancel',
  'execution:recover',
  'integration:read',
  'integration:connect',
  'integration:disconnect',
  'credential:read',
  'credential:create',
  'credential:rotate',
  'credential:delete',
  'approval:read',
  'approval:decide',
  'approval:policy_manage',
  'ai:use',
  'ai:agent_manage',
  'social:publish',
  'social:insights',
  'browser:execute',
  'mcp:manage',
  'webhook:manage',
  'schedule:manage',
  'file:upload',
  'file:read',
  'file:delete',
  'audit:read',
  'analytics:read',
  'terminal:read',
  'terminal:write',
  'terminal:execute',
] as const;
export type PermissionKey = (typeof PERMISSION_KEYS)[number];

export const ROLE_PERMISSION_MATRIX: Record<Exclude<SystemRole, 'CUSTOM'>, PermissionKey[]> = {
  OWNER: [...PERMISSION_KEYS],
  ADMIN: PERMISSION_KEYS.filter((p) => p !== 'workspace:billing'),
  MANAGER: [
    'workspace:read',
    'member:invite',
    'workflow:read',
    'workflow:create',
    'workflow:edit',
    'workflow:activate',
    'workflow:execute',
    'execution:read',
    'execution:cancel',
    'execution:recover',
    'integration:read',
    'integration:connect',
    'credential:read',
    'credential:create',
    'approval:read',
    'approval:decide',
    'approval:policy_manage',
    'ai:use',
    'ai:agent_manage',
    'social:publish',
    'social:insights',
    'browser:execute',
    'mcp:manage',
    'webhook:manage',
    'schedule:manage',
    'file:upload',
    'file:read',
    'audit:read',
    'analytics:read',
    'terminal:read',
    'terminal:write',
    'terminal:execute',
  ],
  EDITOR: [
    'workspace:read',
    'workflow:read',
    'workflow:create',
    'workflow:edit',
    'workflow:execute',
    'execution:read',
    'integration:read',
    'approval:read',
    'ai:use',
    'ai:agent_manage',
    'file:upload',
    'file:read',
    'analytics:read',
    'terminal:read',
    'terminal:write',
    'terminal:execute',
  ],
  OPERATOR: [
    'workspace:read',
    'workflow:read',
    'workflow:execute',
    'execution:read',
    'execution:cancel',
    'execution:recover',
    'integration:read',
    'approval:read',
    'approval:decide',
    'ai:use',
    'social:publish',
    'social:insights',
    'file:read',
    'analytics:read',
    'terminal:read',
    'terminal:execute',
  ],
  VIEWER: [
    'workspace:read',
    'workflow:read',
    'execution:read',
    'integration:read',
    'approval:read',
    'social:insights',
    'file:read',
    'analytics:read',
  ],
};

export const WORKFLOW_STATUSES = [
  'draft',
  'ready_to_test',
  'testing',
  'active',
  'paused',
  'turned_off',
  'waiting',
  'failed',
  'completed',
  'archived',
] as const;
export type WorkflowLifecycleStatus = (typeof WORKFLOW_STATUSES)[number];

export const NODE_CATEGORIES = [
  { id: 'trigger_nodes', order: 1, name: 'Trigger Nodes' },
  { id: 'app_action_nodes', order: 2, name: 'App Action Nodes' },
  { id: 'ai_nodes', order: 3, name: 'AI Nodes' },
  { id: 'logic_nodes', order: 4, name: 'Logic Nodes' },
  { id: 'data_transformation_nodes', order: 5, name: 'Data Transformation Nodes' },
  { id: 'api_http_nodes', order: 6, name: 'API & HTTP Nodes' },
  { id: 'database_nodes', order: 7, name: 'Database Nodes' },
  { id: 'file_document_nodes', order: 8, name: 'File & Document Nodes' },
  { id: 'browser_automation_nodes', order: 9, name: 'Browser Automation Nodes' },
  { id: 'communication_nodes', order: 10, name: 'Communication Nodes' },
  { id: 'developer_nodes', order: 11, name: 'Developer Nodes' },
  { id: 'workflow_control_nodes', order: 12, name: 'Workflow Control Nodes' },
  { id: 'security_nodes', order: 13, name: 'Security Nodes' },
  { id: 'utility_nodes', order: 14, name: 'Utility Nodes' },
  { id: 'human_approval_nodes', order: 15, name: 'Human Approval Nodes' },
  { id: 'ai_agent_tools_nodes', order: 16, name: 'AI Agent Tools Nodes' },
  { id: 'memory_knowledge_nodes', order: 17, name: 'Memory & Knowledge Nodes' },
  { id: 'search_web_research_nodes', order: 18, name: 'Search & Web Research Nodes' },
  { id: 'vector_database_nodes', order: 19, name: 'Vector Database Nodes' },
  { id: 'cloud_services_nodes', order: 20, name: 'Cloud Services Nodes' },
  { id: 'ecommerce_nodes', order: 21, name: 'E-commerce Nodes' },
  { id: 'payment_nodes', order: 22, name: 'Payment Nodes' },
  { id: 'marketing_nodes', order: 23, name: 'Marketing Nodes' },
  { id: 'social_media_nodes', order: 24, name: 'Social Media Nodes' },
  { id: 'crm_nodes', order: 25, name: 'CRM Nodes' },
  { id: 'calendar_booking_nodes', order: 26, name: 'Calendar & Booking Nodes' },
  { id: 'maps_location_nodes', order: 27, name: 'Maps & Location Nodes' },
  { id: 'ocr_scanning_nodes', order: 28, name: 'OCR & Scanning Nodes' },
  { id: 'voice_speech_nodes', order: 29, name: 'Voice & Speech Nodes' },
  { id: 'video_creation_nodes', order: 30, name: 'Video Creation Nodes' },
  { id: 'data_analytics_nodes', order: 31, name: 'Data Analytics Nodes' },
  { id: 'monitoring_nodes', order: 32, name: 'Monitoring Nodes' },
  { id: 'notification_nodes', order: 33, name: 'Notification Nodes' },
  { id: 'iot_smart_devices_nodes', order: 34, name: 'IoT & Smart Devices Nodes' },
  { id: 'machine_learning_nodes', order: 35, name: 'Machine Learning Nodes' },
  { id: 'security_compliance_nodes', order: 36, name: 'Security & Compliance Nodes' },
  { id: 'localization_nodes', order: 37, name: 'Localization Nodes' },
  { id: 'queue_message_broker_nodes', order: 38, name: 'Queue & Message Broker Nodes' },
  { id: 'testing_validation_nodes', order: 39, name: 'Testing & Validation Nodes' },
  { id: 'custom_integration_nodes', order: 40, name: 'Custom Integration Nodes' },
] as const;

export type NodeCategoryId = (typeof NODE_CATEGORIES)[number]['id'];

export const SOCIAL_PLATFORMS = [
  'instagram',
  'facebook',
  'youtube',
  'tiktok',
  'x',
  'linkedin',
  'pinterest',
  'reddit',
  'threads',
] as const;
export type SocialPlatform = (typeof SOCIAL_PLATFORMS)[number];

export const AI_PROVIDER_KEYS = [
  'openai',
  'gemini',
  'anthropic',
  'groq',
  'deepseek',
  'ollama',
  'custom_openai',
] as const;
export type AiProviderKey = (typeof AI_PROVIDER_KEYS)[number];

export const WORKFLOW_PORT_TYPES = [
  'AI_MODEL',
  'AI_AGENT',
  'AI_TOOL',
  'MCP_TOOL',
  'MEMORY',
  'INPUT',
  'OUTPUT',
  'MAIN',
  'TRIGGER',
] as const;
export type WorkflowPortType = (typeof WORKFLOW_PORT_TYPES)[number];

export const WORKFLOW_CONNECTION_TYPES = [
  'sequential',
  'branch',
  'error',
  'loop',
  'ai_model',
  'ai_agent',
  'ai_tool',
  'mcp_tool',
  'ai_memory',
  'memory',
  'ai_knowledge',
] as const;
export type WorkflowConnectionType = (typeof WORKFLOW_CONNECTION_TYPES)[number];

export const AI_MODEL_ROLES = [
  'primary',
  'fallback',
  'reasoning',
  'fast',
  'vision',
  'embedding',
  'structured_output',
] as const;
export type AiModelRole = (typeof AI_MODEL_ROLES)[number];

export interface AiModelParameters {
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
  providerOptions?: Record<string, unknown>;
}

export interface AiModelCapabilities {
  supportsChat: boolean;
  supportsTools: boolean;
  supportsJson: boolean;
  supportsVision: boolean;
  supportsStreaming: boolean;
  supportsReasoning: boolean;
  supportsEmbeddings: boolean;
  supportedParameters: Array<keyof AiModelParameters>;
}

export interface WorkflowConnectionSettings {
  role?: AiModelRole;
  priority?: number;
  timeoutMs?: number;
  requiresApproval?: boolean;
  permissionScope?: string;
  parameterOverrides?: AiModelParameters;
  memoryMode?: 'read_only' | 'read_write';
  memoryNamespace?: string;
  retrievalLimit?: number;
  retentionDays?: number;
  custom?: Record<string, unknown>;
}

