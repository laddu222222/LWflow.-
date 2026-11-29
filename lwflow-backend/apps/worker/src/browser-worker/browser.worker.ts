import { validateSafeOutboundUrl } from '@lwflow/security';

export interface BrowserJobPayload {
  taskId: string;
  workspaceId: string;
  url: string;
  actions: Array<{ type: string; selector?: string; value?: string; waitMs?: number; consequential?: boolean }>;
  approvalGranted: boolean;
}

export interface BrowserJobResult {
  taskId: string;
  status: 'completed' | 'blocked' | 'waiting_approval' | 'failed';
  errorCode?: string;
  errorMessage?: string;
  extractedText?: string;
  pageTitle?: string;
}

export async function processBrowserJob(job: BrowserJobPayload): Promise<BrowserJobResult> {
  const ssrf = validateSafeOutboundUrl(job.url, { requireHttps: true });
  if (!ssrf.ok) {
    return {
      taskId: job.taskId,
      status: 'blocked',
      errorCode: 'SSRF_BLOCKED',
      errorMessage: ssrf.reason,
    };
  }

  const rawActions = JSON.stringify(job.actions).toLowerCase();
  if (rawActions.includes('captcha') || rawActions.includes('paywall')) {
    return {
      taskId: job.taskId,
      status: 'blocked',
      errorCode: 'POLICY_VIOLATION',
      errorMessage: 'CAPTCHA and paywall bypassing are strictly forbidden.',
    };
  }

  if (job.actions.some((a) => a.consequential) && !job.approvalGranted) {
    return {
      taskId: job.taskId,
      status: 'waiting_approval',
      errorCode: 'APPROVAL_REQUIRED',
      errorMessage: 'Consequential browser actions require explicit operator approval.',
    };
  }

  // Attempt genuine dynamic Playwright execution without faking DOM output if Chromium is unavailable
  try {
    const playwrightModuleName = 'playwright';
    const pw = (await import(playwrightModuleName)) as {
      chromium?: { launch: (opts: Record<string, unknown>) => Promise<{ newContext: () => Promise<unknown>; close: () => Promise<void> }> };
    };
    if (!pw.chromium) {
      return {
        taskId: job.taskId,
        status: 'failed',
        errorCode: 'BROWSER_BINARY_UNAVAILABLE',
        errorMessage: 'Playwright Chromium engine is not installed in this container.',
      };
    }

    const browser = await pw.chromium.launch({ headless: true });
    try {
      const ctx = (await browser.newContext()) as {
        newPage: () => Promise<{
          goto: (url: string, opts: Record<string, unknown>) => Promise<void>;
          title: () => Promise<string>;
          innerText: (sel: string) => Promise<string>;
        }>;
      };
      const page = await ctx.newPage();
      await page.goto(ssrf.parsed.toString(), { waitUntil: 'domcontentloaded', timeout: 20000 });
      const title = await page.title();
      const extractedText = (await page.innerText('body')).slice(0, 4000);
      return {
        taskId: job.taskId,
        status: 'completed',
        pageTitle: title,
        extractedText,
      };
    } finally {
      await browser.close();
    }
  } catch (err) {
    return {
      taskId: job.taskId,
      status: 'failed',
      errorCode: 'BROWSER_BINARY_UNAVAILABLE',
      errorMessage: err instanceof Error ? err.message : 'Playwright runtime is not installed locally.',
    };
  }
}
