import { validateSafeOutboundUrl, redactSecrets } from '@lwflow/security';
import type { AiProviderKey, SocialPlatform } from '@lwflow/shared-types';

// ============================================================================
// 1. AI MODEL GATEWAY ADAPTERS
// ============================================================================

export interface AiAttachmentInput {
  filename: string;
  mimeType: string;
  dataBase64?: string;
  textContent?: string;
}

export interface AiCompletionRequest {
  providerKey: AiProviderKey;
  modelKey: string;
  systemPrompt?: string;
  prompt: string;
  attachments?: AiAttachmentInput[];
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

export interface AiImageGenerationRequest {
  providerKey: AiProviderKey;
  modelKey: string;
  prompt: string;
  aspectRatio?: string;
  size?: string;
  apiKey?: string;
  baseUrl?: string;
  timeoutMs?: number;
}

export interface AiImageGenerationResponse {
  providerKey: AiProviderKey;
  modelKey: string;
  mimeType: string;
  imageBase64?: string;
  imageUrl?: string;
  revisedPrompt?: string;
}

export interface AiVideoGenerationRequest {
  providerKey: AiProviderKey;
  modelKey: string;
  prompt: string;
  aspectRatio?: string;
  durationSeconds?: number;
  apiKey?: string;
  baseUrl?: string;
  timeoutMs?: number;
}

export interface AiVideoOperationStatus {
  providerKey: AiProviderKey;
  modelKey: string;
  operationName: string;
  status: 'queued' | 'running' | 'succeeded' | 'failed';
  videoUrl?: string;
  videoBase64?: string;
  mimeType?: string;
  errorMessage?: string;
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
  const attachments = req.attachments ?? [];

  try {
    if (req.providerKey !== 'ollama' && !apiKey) {
      throw new Error(
        `AI provider "${req.providerKey}" is not configured: supply an API key in environment secrets or workspace credentials.`,
      );
    }

    if (req.providerKey === 'gemini') {
      const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(req.modelKey)}:generateContent`;
      const parts: Array<Record<string, unknown>> = [{ text: req.prompt }];
      for (const att of attachments) {
        if (att.dataBase64) {
          parts.push({
            inlineData: {
              mimeType: att.mimeType || 'application/octet-stream',
              data: att.dataBase64,
            },
          });
        } else if (att.textContent) {
          parts.push({ text: `\n[Attachment ${att.filename} (${att.mimeType})]:\n${att.textContent.slice(0, 24000)}` });
        }
      }
      const res = await fetch(endpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-goog-api-key': apiKey!,
        },
        body: JSON.stringify({
          ...(req.systemPrompt ? { systemInstruction: { parts: [{ text: req.systemPrompt }] } } : {}),
          contents: [{ role: 'user', parts }],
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
      const contentBlocks: Array<Record<string, unknown>> = [];
      for (const att of attachments) {
        if (att.dataBase64 && att.mimeType.startsWith('image/')) {
          contentBlocks.push({
            type: 'image',
            source: { type: 'base64', media_type: att.mimeType, data: att.dataBase64 },
          });
        } else if (att.dataBase64 && att.mimeType === 'application/pdf') {
          contentBlocks.push({
            type: 'document',
            source: { type: 'base64', media_type: 'application/pdf', data: att.dataBase64 },
          });
        } else if (att.textContent) {
          contentBlocks.push({ type: 'text', text: `[Attachment ${att.filename}]:\n${att.textContent.slice(0, 24000)}` });
        } else {
          contentBlocks.push({ type: 'text', text: `[Attached ${att.filename} (${att.mimeType})]` });
        }
      }
      contentBlocks.push({ type: 'text', text: req.prompt });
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
          messages: [{ role: 'user', content: contentBlocks }],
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
      const imageB64 = attachments.filter((a) => a.dataBase64 && a.mimeType.startsWith('image/')).map((a) => a.dataBase64!);
      const docTexts = attachments.filter((a) => a.textContent).map((a) => `[${a.filename}]:\n${a.textContent!.slice(0, 12000)}`).join('\n\n');
      const fullPrompt = docTexts ? `${req.prompt}\n\n${docTexts}` : req.prompt;
      const res = await fetch(`${base}/api/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          model: req.modelKey,
          stream: false,
          messages: [
            ...(req.systemPrompt ? [{ role: 'system', content: req.systemPrompt }] : []),
            { role: 'user', content: fullPrompt, ...(imageB64.length ? { images: imageB64 } : {}) },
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

    const hasImages = attachments.some((a) => a.dataBase64 && a.mimeType.startsWith('image/'));
    const textExtras = attachments
      .filter((a) => !(a.dataBase64 && a.mimeType.startsWith('image/')))
      .map((a) => (a.textContent ? `\n[Attachment ${a.filename}]:\n${a.textContent.slice(0, 20000)}` : `\n[Attached ${a.filename} (${a.mimeType})]`))
      .join('\n');
    const userContent = hasImages
      ? [
          { type: 'text', text: `${req.prompt}${textExtras}` },
          ...attachments
            .filter((a) => a.dataBase64 && a.mimeType.startsWith('image/'))
            .map((a) => ({ type: 'image_url', image_url: { url: `data:${a.mimeType};base64,${a.dataBase64}` } })),
        ]
      : `${req.prompt}${textExtras}`;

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
          { role: 'user', content: userContent },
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

export async function invokeImageGeneration(req: AiImageGenerationRequest): Promise<AiImageGenerationResponse> {
  const timeoutMs = Math.min(120000, Math.max(5000, req.timeoutMs ?? 60000));
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  const apiKey = req.apiKey?.trim();
  const secrets = apiKey ? [apiKey] : [];

  try {
    if (!apiKey) {
      throw new Error(`AI provider "${req.providerKey}" requires an API key to generate images.`);
    }
    if (req.providerKey === 'gemini') {
      const model = req.modelKey.trim() || 'gemini-2.0-flash-preview-image-generation';
      if (model.startsWith('imagen-')) {
        const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:predict`;
        const res = await fetch(endpoint, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', 'x-goog-api-key': apiKey },
          body: JSON.stringify({
            instances: [{ prompt: req.prompt }],
            parameters: { sampleCount: 1, aspectRatio: req.aspectRatio || '1:1' },
          }),
          signal: controller.signal,
        });
        if (!res.ok) throw new Error(`Gemini Imagen HTTP ${res.status}: ${redactSecrets(await res.text(), secrets).slice(0, 300)}`);
        const data = (await res.json()) as { predictions?: Array<{ bytesBase64Encoded?: string; mimeType?: string }> };
        const pred = data.predictions?.[0];
        if (!pred?.bytesBase64Encoded) throw new Error('Gemini Imagen returned no image bytes.');
        return { providerKey: 'gemini', modelKey: model, mimeType: pred.mimeType || 'image/png', imageBase64: pred.bytesBase64Encoded };
      }
      const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;
      const res = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': apiKey },
        body: JSON.stringify({
          contents: [{ role: 'user', parts: [{ text: req.prompt }] }],
          generationConfig: { responseModalities: ['TEXT', 'IMAGE'] },
        }),
        signal: controller.signal,
      });
      if (!res.ok) throw new Error(`Gemini Image HTTP ${res.status}: ${redactSecrets(await res.text(), secrets).slice(0, 300)}`);
      const data = (await res.json()) as {
        candidates?: Array<{ content?: { parts?: Array<{ text?: string; inlineData?: { mimeType?: string; data?: string } }> } }>;
      };
      const parts = data.candidates?.[0]?.content?.parts ?? [];
      const imgPart = parts.find((p) => p.inlineData?.data);
      const txtPart = parts.find((p) => p.text)?.text;
      if (!imgPart?.inlineData?.data) {
        throw new Error(txtPart || `Model "${model}" returned no image payload.`);
      }
      return {
        providerKey: 'gemini',
        modelKey: model,
        mimeType: imgPart.inlineData.mimeType || 'image/png',
        imageBase64: imgPart.inlineData.data,
        revisedPrompt: txtPart,
      };
    }

    if (req.providerKey === 'openai' || req.providerKey === 'custom_openai') {
      const base = (req.baseUrl || 'https://api.openai.com/v1').replace(/\/$/, '');
      const check = validateSafeOutboundUrl(base, { requireHttps: req.providerKey !== 'custom_openai' });
      if (!check.ok) throw new Error(`Invalid image endpoint URL: ${check.reason}`);
      const model = req.modelKey.trim() || 'gpt-image-1';
      const res = await fetch(`${check.parsed.toString().replace(/\/$/, '')}/images/generations`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${apiKey}` },
        body: JSON.stringify({
          model,
          prompt: req.prompt,
          size: req.size || '1024x1024',
          ...(model.startsWith('dall-e') ? { response_format: 'b64_json' } : {}),
        }),
        signal: controller.signal,
      });
      if (!res.ok) throw new Error(`Image API HTTP ${res.status}: ${redactSecrets(await res.text(), secrets).slice(0, 300)}`);
      const data = (await res.json()) as { data?: Array<{ b64_json?: string; url?: string; revised_prompt?: string }> };
      const first = data.data?.[0];
      if (!first?.b64_json && !first?.url) throw new Error('Image API returned empty media result.');
      return {
        providerKey: req.providerKey,
        modelKey: model,
        mimeType: 'image/png',
        imageBase64: first.b64_json,
        imageUrl: first.url,
        revisedPrompt: first.revised_prompt,
      };
    }

    throw new Error(`Image generation is supported on Gemini (Imagen / 2.0 Flash Image) or OpenAI / OpenAI-compatible image models; "${req.providerKey}" does not expose an image generation endpoint.`);
  } finally {
    clearTimeout(timer);
  }
}

export async function invokeVideoGeneration(req: AiVideoGenerationRequest): Promise<AiVideoOperationStatus> {
  const timeoutMs = Math.min(120000, Math.max(5000, req.timeoutMs ?? 45000));
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  const apiKey = req.apiKey?.trim();
  const secrets = apiKey ? [apiKey] : [];

  try {
    if (!apiKey) {
      throw new Error(`AI provider "${req.providerKey}" requires an API key to generate videos.`);
    }
    if (req.providerKey === 'gemini') {
      const model = req.modelKey.trim() || 'veo-2.0-generate-001';
      const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:predictLongRunning`;
      const res = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': apiKey },
        body: JSON.stringify({
          instances: [{ prompt: req.prompt }],
          parameters: {
            aspectRatio: req.aspectRatio || '16:9',
            durationSeconds: req.durationSeconds ?? 5,
          },
        }),
        signal: controller.signal,
      });
      if (!res.ok) throw new Error(`Gemini Veo HTTP ${res.status}: ${redactSecrets(await res.text(), secrets).slice(0, 300)}`);
      const data = (await res.json()) as { name?: string };
      if (!data.name) throw new Error('Video generation API did not return an operation handle.');
      return {
        providerKey: 'gemini',
        modelKey: model,
        operationName: data.name,
        status: 'running',
      };
    }
    throw new Error(`Video generation requires a configured Gemini Veo model (e.g., veo-2.0-generate-001); "${req.providerKey}" does not expose a native video generation endpoint.`);
  } finally {
    clearTimeout(timer);
  }
}

export async function pollVideoGenerationOperation(
  providerKey: AiProviderKey,
  modelKey: string,
  operationName: string,
  apiKey: string,
): Promise<AiVideoOperationStatus> {
  if (providerKey !== 'gemini') {
    return { providerKey, modelKey, operationName, status: 'failed', errorMessage: `Unsupported video provider ${providerKey}` };
  }
  const cleanOp = operationName.replace(/^\/+/, '');
  const res = await fetch(`https://generativelanguage.googleapis.com/v1beta/${cleanOp}`, {
    method: 'GET',
    headers: { 'x-goog-api-key': apiKey },
  });
  if (!res.ok) {
    return { providerKey, modelKey, operationName, status: 'failed', errorMessage: `Veo poll HTTP ${res.status}` };
  }
  const data = (await res.json()) as {
    done?: boolean;
    error?: { message?: string };
    response?: {
      generateVideoResponse?: {
        generatedSamples?: Array<{ video?: { uri?: string; mimeType?: string } }>;
      };
    };
  };
  if (data.error?.message) {
    return { providerKey, modelKey, operationName, status: 'failed', errorMessage: data.error.message };
  }
  if (!data.done) {
    return { providerKey, modelKey, operationName, status: 'running' };
  }
  const sample = data.response?.generateVideoResponse?.generatedSamples?.[0]?.video;
  return {
    providerKey,
    modelKey,
    operationName,
    status: sample?.uri ? 'succeeded' : 'failed',
    videoUrl: sample?.uri,
    mimeType: sample?.mimeType || 'video/mp4',
    errorMessage: sample?.uri ? undefined : 'Operation finished without downloadable video URI.',
  };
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
