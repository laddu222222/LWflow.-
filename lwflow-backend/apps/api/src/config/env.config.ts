import crypto from 'node:crypto';
import { z } from 'zod';

const EnvSchema = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().int().min(1).max(65535).default(3000),
  API_PREFIX: z.string().default('/api/v1'),
  CORS_ALLOWED_ORIGINS: z.string().default('http://localhost:3000,http://localhost:5173'),
  STORAGE_BACKEND: z.enum(['memory', 'postgres']).default('memory'),
  DATABASE_URL: z.string().optional(),
  REDIS_URL: z.string().optional(),
  TEMPORAL_ADDRESS: z.string().default('localhost:7233'),
  TEMPORAL_NAMESPACE: z.string().default('default'),
  TEMPORAL_TASK_QUEUE: z.string().default('lwflow-workflow-tasks'),
  JWT_ACCESS_SECRET: z.string().optional(),
  JWT_REFRESH_SECRET: z.string().optional(),
  CREDENTIAL_VAULT_MASTER_KEY: z.string().optional(),
  CREDENTIAL_VAULT_KEY_VERSION: z.string().default('v1'),
  WEBHOOK_SIGNING_MASTER_SECRET: z.string().optional(),
  S3_ENDPOINT: z.string().default('http://localhost:9000'),
  S3_BUCKET: z.string().default('lwflow-artifacts'),
  S3_REGION: z.string().default('us-east-1'),
  OPENAI_API_KEY: z.string().optional(),
  GEMINI_API_KEY: z.string().optional(),
  ANTHROPIC_API_KEY: z.string().optional(),
  GROQ_API_KEY: z.string().optional(),
  DEEPSEEK_API_KEY: z.string().optional(),
  OLLAMA_BASE_URL: z.string().default('http://localhost:11434'),
  OTEL_EXPORTER_OTLP_ENDPOINT: z.string().optional(),
  OTEL_SERVICE_NAME: z.string().default('lwflow-api'),
});

export type AppConfig = z.infer<typeof EnvSchema> & {
  jwtAccessSecret: string;
  jwtRefreshSecret: string;
  vaultMasterKey: string;
  webhookMasterSecret: string;
  corsOrigins: string[];
};

let cachedConfig: AppConfig | null = null;
const ephemeralKeys = {
  access: crypto.randomBytes(32).toString('hex'),
  refresh: crypto.randomBytes(32).toString('hex'),
  vault: crypto.randomBytes(32).toString('hex'),
  webhook: crypto.randomBytes(32).toString('hex'),
};

export function loadAppConfig(override?: Partial<NodeJS.ProcessEnv>): AppConfig {
  if (cachedConfig && !override) return cachedConfig;
  const parsed = EnvSchema.parse({ ...process.env, ...override });

  if (parsed.NODE_ENV === 'production') {
    if (!parsed.JWT_ACCESS_SECRET || !parsed.JWT_REFRESH_SECRET || !parsed.CREDENTIAL_VAULT_MASTER_KEY) {
      throw new Error('Production deployment requires JWT_ACCESS_SECRET, JWT_REFRESH_SECRET, and CREDENTIAL_VAULT_MASTER_KEY.');
    }
  }

  const config: AppConfig = {
    ...parsed,
    jwtAccessSecret: parsed.JWT_ACCESS_SECRET?.trim() || ephemeralKeys.access,
    jwtRefreshSecret: parsed.JWT_REFRESH_SECRET?.trim() || ephemeralKeys.refresh,
    vaultMasterKey: parsed.CREDENTIAL_VAULT_MASTER_KEY?.trim() || ephemeralKeys.vault,
    webhookMasterSecret: parsed.WEBHOOK_SIGNING_MASTER_SECRET?.trim() || ephemeralKeys.webhook,
    corsOrigins: parsed.CORS_ALLOWED_ORIGINS.split(',').map((s) => s.trim()).filter(Boolean),
  };

  if (!override) cachedConfig = config;
  return config;
}
