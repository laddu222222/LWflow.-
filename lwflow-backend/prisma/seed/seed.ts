import { PrismaClient, IntegrationAuthMethod, CapabilityStatus } from '@prisma/client';
import { PERMISSION_KEYS, AI_PROVIDER_KEYS } from '@lwflow/shared-types';
import { INTEGRATION_PROVIDER_CATALOG } from '@lwflow/integration-sdk';

const prisma = new PrismaClient();

function mapAuthMethod(method: string): IntegrationAuthMethod {
  switch (method.toLowerCase()) {
    case 'oauth2':
      return IntegrationAuthMethod.OAUTH2;
    case 'bearer':
      return IntegrationAuthMethod.BEARER;
    case 'api_key':
      return IntegrationAuthMethod.API_KEY;
    case 'basic':
      return IntegrationAuthMethod.BASIC;
    case 'bot_token':
      return IntegrationAuthMethod.BOT_TOKEN;
    case 'hmac':
      return IntegrationAuthMethod.HMAC;
    default:
      return IntegrationAuthMethod.NONE;
  }
}

function mapCapabilityStatus(status: string): CapabilityStatus {
  switch (status.toLowerCase()) {
    case 'production_verified':
      return CapabilityStatus.PRODUCTION_VERIFIED;
    case 'sandbox_verified':
      return CapabilityStatus.SANDBOX_VERIFIED;
    case 'policy_gated':
      return CapabilityStatus.POLICY_GATED;
    case 'unavailable':
      return CapabilityStatus.UNAVAILABLE;
    default:
      return CapabilityStatus.IMPLEMENTED;
  }
}

const DEFAULT_AI_CATALOG: Record<string, { displayName: string; models: Array<{ key: string; name: string; vision?: boolean }> }> = {
  openai: {
    displayName: 'OpenAI',
    models: [
      { key: 'gpt-4.1', name: 'GPT-4.1', vision: true },
      { key: 'gpt-4o-mini', name: 'GPT-4o Mini', vision: true },
    ],
  },
  gemini: {
    displayName: 'Google Gemini',
    models: [
      { key: 'gemini-2.5-pro', name: 'Gemini 2.5 Pro', vision: true },
      { key: 'gemini-2.5-flash', name: 'Gemini 2.5 Flash', vision: true },
    ],
  },
  anthropic: {
    displayName: 'Anthropic Claude',
    models: [
      { key: 'claude-3-7-sonnet', name: 'Claude 3.7 Sonnet', vision: true },
    ],
  },
  groq: {
    displayName: 'Groq',
    models: [{ key: 'llama-3.3-70b-versatile', name: 'Llama 3.3 70B Versatile' }],
  },
  deepseek: {
    displayName: 'DeepSeek',
    models: [{ key: 'deepseek-chat', name: 'DeepSeek Chat' }],
  },
  ollama: {
    displayName: 'Ollama (Local)',
    models: [{ key: 'llama3.2', name: 'Llama 3.2' }],
  },
  custom_openai: {
    displayName: 'Custom OpenAI-Compatible',
    models: [{ key: 'custom-model', name: 'Custom Model' }],
  },
};

export async function runSeed(): Promise<void> {
  // 1. Seed system permissions
  for (const key of PERMISSION_KEYS) {
    const [resource, action] = key.split(':');
    await prisma.permission.upsert({
      where: { key },
      update: { resource: resource ?? key, action: action ?? 'manage' },
      create: {
        key,
        resource: resource ?? key,
        action: action ?? 'manage',
        description: `Permission for ${key}`,
      },
    });
  }

  // 2. Seed integration providers, definitions & capability matrices
  for (const provider of INTEGRATION_PROVIDER_CATALOG) {
    const dbProvider = await prisma.integrationProvider.upsert({
      where: { providerKey: provider.providerKey },
      update: {
        displayName: provider.displayName,
        category: provider.category,
        description: provider.description,
        authMethod: mapAuthMethod(provider.authMethod),
        version: provider.version,
        rateLimitRpm: provider.rateLimitRpm,
      },
      create: {
        providerKey: provider.providerKey,
        displayName: provider.displayName,
        category: provider.category,
        description: provider.description,
        authMethod: mapAuthMethod(provider.authMethod),
        version: provider.version,
        rateLimitRpm: provider.rateLimitRpm,
      },
    });

    for (const op of provider.operations) {
      await prisma.integrationDefinition.upsert({
        where: {
          providerId_kind_operationKey: {
            providerId: dbProvider.id,
            kind: op.kind,
            operationKey: op.key,
          },
        },
        update: {
          displayName: op.displayName,
          description: op.description,
          requiredScopes: op.requiredScopes,
          isSupported: op.capabilityStatus !== 'unavailable',
        },
        create: {
          providerId: dbProvider.id,
          kind: op.kind,
          operationKey: op.key,
          displayName: op.displayName,
          description: op.description,
          requiredScopes: op.requiredScopes,
          isSupported: op.capabilityStatus !== 'unavailable',
        },
      });

      await prisma.providerCapability.upsert({
        where: {
          providerId_operationKey: {
            providerId: dbProvider.id,
            operationKey: op.key,
          },
        },
        update: {
          apiVersion: op.apiVersion ?? provider.version,
          accountTypes: op.accountTypes ?? [],
          requiredScopes: op.requiredScopes,
          status: mapCapabilityStatus(op.capabilityStatus),
          limitations: op.limitations ?? null,
        },
        create: {
          providerId: dbProvider.id,
          operationKey: op.key,
          apiVersion: op.apiVersion ?? provider.version,
          accountTypes: op.accountTypes ?? [],
          requiredScopes: op.requiredScopes,
          status: mapCapabilityStatus(op.capabilityStatus),
          limitations: op.limitations ?? null,
        },
      });
    }
  }

  // 3. Seed global AI provider templates & models
  for (const providerKey of AI_PROVIDER_KEYS) {
    const spec = DEFAULT_AI_CATALOG[providerKey];
    if (!spec) continue;
    const existing = await prisma.aIProvider.findFirst({
      where: { workspaceId: null, providerKey },
    });
    const aiProvider =
      existing ??
      (await prisma.aIProvider.create({
        data: {
          workspaceId: null,
          providerKey,
          displayName: spec.displayName,
          isEnabled: true,
        },
      }));

    for (const m of spec.models) {
      await prisma.aIModel.upsert({
        where: {
          providerId_modelKey: {
            providerId: aiProvider.id,
            modelKey: m.key,
          },
        },
        update: {
          displayName: m.name,
          supportsVision: Boolean(m.vision),
          isAvailable: true,
        },
        create: {
          providerId: aiProvider.id,
          modelKey: m.key,
          displayName: m.name,
          supportsVision: Boolean(m.vision),
          isAvailable: true,
        },
      });
    }
  }
}

if (require.main === module) {
  runSeed()
    .then(async () => {
      await prisma.$disconnect();
      console.log('LWflow seed completed successfully.');
    })
    .catch(async (err) => {
      console.error('LWflow seed failed:', err);
      await prisma.$disconnect();
      process.exit(1);
    });
}
