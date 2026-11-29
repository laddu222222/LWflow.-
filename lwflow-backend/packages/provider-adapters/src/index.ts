import { validateSafeOutboundUrl, redactSecrets } from '@lwflow/security';
import type { AiProviderKey, SocialPlatform } from '@lwflow/shared-types';

// ============================================================================
// 1. AI MODEL GATEWAY ADAPTERS
// ============================================================================

export interface AiCompletionRequest {
  providerKey: AiProviderKey;
  modelKey: string;
  systemPrompt?: string;
  prompt: string;
  temperature?: number;
  jsonMode?: boolean;
  apiKey?: string;
  baseUrl?: string;
  timeoutMs?: number;
}

export interface AiCompletionResponse {
  providerKey: AiProviderKey;
  modelKey: string;
  text: string;
  promptTokens: number;
  completionTokens: number;
  totalTokens: number;
  estimatedCostUsd: number | null;
}

export interface AiModelCatalogEntry {
  providerKey: AiProviderKey;
  modelKey: string;
  displayName: string;
  contextWindow: number;
  inputCostPer1M: number | null;
  outputCostPer1M: number | null;
  requiresApiKey: boolean;
}

export const DEFAULT_AI_MODELS: AiModelCatalogEntry[] = [
  { providerKey: 'gemini', modelKey: 'gemini-2.5-flash', displayName: 'Gemini 2.5 Flash', contextWindow: 1000000, inputCostPer1M: 0.15, outputCostPer1M: 0.6, requiresApiKey: true },
  { providerKey: 'gemini', modelKey: 'gemini-2.5-pro', displayName: 'Gemini 2.5 Pro', contextWindow: 1000000, inputCostPer1M: 1.25, outputCostPer1M: 5.0, requiresApiKey: true },
  { providerKey: 'openai', modelKey: 'gpt-4.1-mini', displayName: 'GPT-4.1 Mini', contextWindow: 128000, inputCostPer1M: 0.4, outputCostPer1M: 1.6, requiresApiKey: true },
  { providerKey: 'openai', modelKey: 'gpt-4.1', displayName: 'GPT-4.1', contextWindow: 128000, inputCostPer1M: 2.0, outputCostPer1M: 8.0, requiresApiKey: true },
  { providerKey: 'anthropic', modelKey: 'claude-sonnet-4-20250514', displayName: 'Claude Sonnet 4', contextWindow: 200000, inputCostPer1M: 3.0, outputCostPer1M: 15.0, requiresApiKey: true },
  { providerKey: 'groq', modelKey: 'llama-3.3-70b-versatile', displayName: 'Llama 3.3 70B (Groq)', contextWindow: 128000, inputCostPer1M: 0.59, outputCostPer1M: 0.79, requiresApiKey: true },
  { providerKey: 'deepseek', modelKey: 'deepseek-chat', displayName: 'DeepSeek Chat', contextWindow: 64000, inputCostPer1M: 0.27, outputCostPer1M: 1.1, requiresApiKey: true },
  { providerKey: 'ollama', modelKey: 'llama3.2', displayName: 'Ollama Llama 3.2 (Local)', contextWindow: 128000, inputCostPer1M: 0, outputCostPer1M: 0, requiresApiKey: false },
];

export async function invokeAiProvider(req: AiCompletionRequest): Promise<AiCompletionResponse> {
  const timeoutMs = Math.min(120000, Math.max(2000, req.timeoutMs ?? 45000));
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  const apiKey = req.apiKey?.trim();
  const secrets = apiKey ? [apiKey] : [];

  try {
    if (req.providerKey !== 'ollama' && !apiKey) {
      throw new Error(
        `AI provider "${req.providerKey}" is not configured: supply an API key in environment secrets or workspace credentials.`,
      );
    }

    if (req.providerKey === 'gemini') {
      const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(req.modelKey)}:generateContent`;
      const res = await fetch(endpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-goog-api-key': apiKey!,
        },
        body: JSON.stringify({
          ...(req.systemPrompt ? { systemInstruction: { parts: [{ text: req.systemPrompt }] } } : {}),
          contents: [{ role: 'user', parts: [{ text: req.prompt }] }],
          generationConfig: {
            temperature: req.temperature ?? 0.3,
            ...(req.jsonMode ? { responseMimeType: 'application/json' } : {}),
          },
        }),
        signal: controller.signal,
      });
      if (!res.ok) {
        const body = redactSecrets(await res.text(), secrets);
        throw new Error(`Gemini API HTTP ${res.status}: ${body.slice(0, 300)}`);
      }
      const data = (await res.json()) as {
        candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
        usageMetadata?: { promptTokenCount?: number; candidatesTokenCount?: number; totalTokenCount?: number };
      };
      const text = data.candidates?.[0]?.content?.parts?.[0]?.text ?? '';
      const promptTokens = data.usageMetadata?.promptTokenCount ?? 0;
      const completionTokens = data.usageMetadata?.candidatesTokenCount ?? 0;
      return {
        providerKey: 'gemini',
        modelKey: req.modelKey,
        text,
        promptTokens,
        completionTokens,
        totalTokens: data.usageMetadata?.totalTokenCount ?? promptTokens + completionTokens,
        estimatedCostUsd: estimateCost(req.providerKey, req.modelKey, promptTokens, completionTokens),
      };
    }

    if (req.providerKey === 'anthropic') {
      const res = await fetch('https://api.anthropic.com/v1/messages', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-api-key': apiKey!,
          'anthropic-version': '2023-06-01',
        },
        body: JSON.stringify({
          model: req.modelKey,
          max_tokens: 2048,
          temperature: req.temperature ?? 0.3,
          ...(req.systemPrompt ? { system: req.systemPrompt } : {}),
          messages: [{ role: 'user', content: req.prompt }],
        }),
        signal: controller.signal,
      });
      if (!res.ok) {
        throw new Error(`Anthropic HTTP ${res.status}: ${redactSecrets(await res.text(), secrets).slice(0, 300)}`);
      }
      const data = (await res.json()) as {
        content?: Array<{ text?: string }>;
        usage?: { input_tokens?: number; output_tokens?: number };
      };
      const promptTokens = data.usage?.input_tokens ?? 0;
      const completionTokens = data.usage?.output_tokens ?? 0;
      return {
        providerKey: 'anthropic',
        modelKey: req.modelKey,
        text: data.content?.[0]?.text ?? '',
        promptTokens,
        completionTokens,
        totalTokens: promptTokens + completionTokens,
        estimatedCostUsd: estimateCost('anthropic', req.modelKey, promptTokens, completionTokens),
      };
    }

    if (req.providerKey === 'ollama') {
      const base = (req.baseUrl || process.env.OLLAMA_BASE_URL || 'http://localhost:11434').replace(/\/$/, '');
      const check = validateSafeOutboundUrl(base, { allowPrivateInDev: true });
      if (!check.ok) throw new Error(check.reason);
      const res = await fetch(`${base}/api/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          model: req.modelKey,
          stream: false,
          messages: [
            ...(req.systemPrompt ? [{ role: 'system', content: req.systemPrompt }] : []),
            { role: 'user', content: req.prompt },
          ],
        }),
        signal: controller.signal,
      });
      if (!res.ok) throw new Error(`Ollama HTTP ${res.status}`);
      const data = (await res.json()) as { message?: { content?: string } };
      return {
        providerKey: 'ollama',
        modelKey: req.modelKey,
        text: data.message?.content ?? '',
        promptTokens: 0,
        completionTokens: 0,
        totalTokens: 0,
        estimatedCostUsd: 0,
      };
    }

    // OpenAI / Groq / DeepSeek / Custom OpenAI-compatible
    const baseUrls: Record<string, string> = {
      openai: 'https://api.openai.com/v1',
      groq: 'https://api.groq.com/openai/v1',
      deepseek: 'https://api.deepseek.com/v1',
      custom_openai: req.baseUrl || '',
    };
    const resolvedBase = (req.baseUrl || baseUrls[req.providerKey] || '').replace(/\/$/, '');
    const check = validateSafeOutboundUrl(resolvedBase, { requireHttps: req.providerKey !== 'custom_openai' });
    if (!check.ok) throw new Error(`Invalid AI endpoint URL: ${check.reason}`);

    const res = await fetch(`${check.parsed.toString().replace(/\/$/, '')}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${apiKey!}`,
      },
      body: JSON.stringify({
        model: req.modelKey,
        temperature: req.temperature ?? 0.3,
        ...(req.jsonMode ? { response_format: { type: 'json_object' } } : {}),
        messages: [
          ...(req.systemPrompt ? [{ role: 'system', content: req.systemPrompt }] : []),
          { role: 'user', content: req.prompt },
        ],
      }),
      signal: controller.signal,
    });
    if (!res.ok) {
      throw new Error(`${req.providerKey} HTTP ${res.status}: ${redactSecrets(await res.text(), secrets).slice(0, 300)}`);
    }
    const data = (await res.json()) as {
      choices?: Array<{ message?: { content?: string } }>;
      usage?: { prompt_tokens?: number; completion_tokens?: number; total_tokens?: number };
    };
    const pTok = data.usage?.prompt_tokens ?? 0;
    const cTok = data.usage?.completion_tokens ?? 0;
    return {
      providerKey: req.providerKey,
      modelKey: req.modelKey,
      text: data.choices?.[0]?.message?.content ?? '',
      promptTokens: pTok,
      completionTokens: cTok,
      totalTokens: data.usage?.total_tokens ?? pTok + cTok,
      estimatedCostUsd: estimateCost(req.providerKey, req.modelKey, pTok, cTok),
    };
  } finally {
    clearTimeout(timer);
  }
}

function estimateCost(
  providerKey: AiProviderKey,
  modelKey: string,
  promptTokens: number,
  completionTokens: number,
): number | null {
  const entry = DEFAULT_AI_MODELS.find((m) => m.providerKey === providerKey && m.modelKey === modelKey);
  if (!entry || entry.inputCostPer1M === null || entry.outputCostPer1M === null) return null;
  const cost =
    (promptTokens / 1_000_000) * entry.inputCostPer1M +
    (completionTokens / 1_000_000) * entry.outputCostPer1M;
  return Number(cost.toFixed(6));
}

// ============================================================================
// 2. SOCIAL MEDIA PROVIDER ADAPTERS
// ============================================================================

export interface SocialPlatformRules {
  maxTextLength: number;
  requiresMedia: boolean;
  requiredWriteScope: string;
  apiBaseUrl: string;
  permanentErrorCodes: number[];
}

export const SOCIAL_PLATFORM_RULES: Record<SocialPlatform, SocialPlatformRules> = {
  instagram: {
    maxTextLength: 2200,
    requiresMedia: true,
    requiredWriteScope: 'instagram_content_publish',
    apiBaseUrl: 'https://graph.facebook.com/v21.0',
    permanentErrorCodes: [400, 401, 403],
  },
  facebook: {
    maxTextLength: 63206,
    requiresMedia: false,
    requiredWriteScope: 'pages_manage_posts',
    apiBaseUrl: 'https://graph.facebook.com/v21.0',
    permanentErrorCodes: [400, 401, 403],
  },
  youtube: {
    maxTextLength: 5000,
    requiresMedia: true,
    requiredWriteScope: 'https://www.googleapis.com/auth/youtube.upload',
    apiBaseUrl: 'https://www.googleapis.com/upload/youtube/v3',
    permanentErrorCodes: [400, 401, 403],
  },
  tiktok: {
    maxTextLength: 2200,
    requiresMedia: true,
    requiredWriteScope: 'video.publish',
    apiBaseUrl: 'https://open.tiktokapis.com/v2',
    permanentErrorCodes: [400, 401, 403],
  },
  x: {
    maxTextLength: 280,
    requiresMedia: false,
    requiredWriteScope: 'tweet.write',
    apiBaseUrl: 'https://api.twitter.com/2',
    permanentErrorCodes: [400, 401, 403, 422],
  },
  linkedin: {
    maxTextLength: 3000,
    requiresMedia: false,
    requiredWriteScope: 'w_member_social',
    apiBaseUrl: 'https://api.linkedin.com/rest',
    permanentErrorCodes: [400, 401, 403, 422],
  },
  pinterest: {
    maxTextLength: 500,
    requiresMedia: true,
    requiredWriteScope: 'pins:write',
    apiBaseUrl: 'https://api.pinterest.com/v5',
    permanentErrorCodes: [400, 401, 403],
  },
  reddit: {
    maxTextLength: 40000,
    requiresMedia: false,
    requiredWriteScope: 'submit',
    apiBaseUrl: 'https://oauth.reddit.com',
    permanentErrorCodes: [400, 401, 403],
  },
  threads: {
    maxTextLength: 500,
    requiresMedia: false,
    requiredWriteScope: 'threads_content_publish',
    apiBaseUrl: 'https://graph.threads.net/v1.0',
    permanentErrorCodes: [400, 401, 403],
  },
};

export function validateSocialPayload(
  platform: SocialPlatform,
  contentText: string,
  mediaUrls: string[],
  grantedScopes: string[],
): { valid: boolean; errors: string[] } {
  const rules = SOCIAL_PLATFORM_RULES[platform];
  const errors: string[] = [];
  if (!contentText.trim()) errors.push('Post content cannot be empty.');
  if (contentText.length > rules.maxTextLength) {
    errors.push(`Content exceeds ${platform} maximum length of ${rules.maxTextLength} characters.`);
  }
  if (rules.requiresMedia && mediaUrls.length === 0) {
    errors.push(`${platform} requires at least one verified HTTPS media URL.`);
  }
  for (const m of mediaUrls) {
    const check = validateSafeOutboundUrl(m, { requireHttps: true });
    if (!check.ok) errors.push(`Unsafe media URL "${m}": ${check.reason}`);
  }
  if (grantedScopes.length > 0 && !grantedScopes.includes(rules.requiredWriteScope)) {
    errors.push(`Connected ${platform} account lacks required scope "${rules.requiredWriteScope}".`);
  }
  return { valid: errors.length === 0, errors };
}

export function buildSocialPublishPayload(
  platform: SocialPlatform,
  contentText: string,
  mediaUrls: string[],
  externalAccountId?: string,
): { endpoint: string; body: Record<string, unknown> } {
  const rules = SOCIAL_PLATFORM_RULES[platform];
  switch (platform) {
    case 'x':
      return { endpoint: `${rules.apiBaseUrl}/tweets`, body: { text: contentText } };
    case 'threads':
      return {
        endpoint: `${rules.apiBaseUrl}/${externalAccountId || 'me'}/threads`,
        body: { media_type: mediaUrls.length ? 'IMAGE' : 'TEXT', text: contentText, ...(mediaUrls[0] ? { image_url: mediaUrls[0] } : {}) },
      };
    case 'instagram':
      return {
        endpoint: `${rules.apiBaseUrl}/${externalAccountId || 'me'}/media`,
        body: { caption: contentText, image_url: mediaUrls[0] },
      };
    case 'facebook':
      return {
        endpoint: `${rules.apiBaseUrl}/${externalAccountId || 'me'}/feed`,
        body: { message: contentText, ...(mediaUrls[0] ? { link: mediaUrls[0] } : {}) },
      };
    case 'linkedin':
      return {
        endpoint: `${rules.apiBaseUrl}/posts`,
        body: {
          author: externalAccountId || 'urn:li:person:me',
          commentary: contentText,
          visibility: 'PUBLIC',
          lifecycleState: 'PUBLISHED',
        },
      };
    case 'pinterest':
      return {
        endpoint: `${rules.apiBaseUrl}/pins`,
        body: { description: contentText, media_source: { source_type: 'image_url', url: mediaUrls[0] } },
      };
    case 'reddit':
      return {
        endpoint: `${rules.apiBaseUrl}/api/submit`,
        body: { kind: 'self', title: contentText.slice(0, 120), text: contentText },
      };
    case 'tiktok':
      return {
        endpoint: `${rules.apiBaseUrl}/post/publish/video/init/`,
        body: { post_info: { title: contentText }, source_info: { source: 'PULL_FROM_URL', video_url: mediaUrls[0] } },
      };
    case 'youtube':
      return {
        endpoint: `${rules.apiBaseUrl}/videos?part=snippet,status`,
        body: { snippet: { title: contentText.slice(0, 95), description: contentText }, status: { privacyStatus: 'private' } },
      };
  }
}
