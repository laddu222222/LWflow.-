import { describe, it, expect, beforeEach } from 'vitest';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { validateWorkflowGraph } from '@lwflow/workflow-schema';
import { SOCIAL_PLATFORM_RULES, validateSocialPayload } from '@lwflow/provider-adapters';
import { DataStoreService } from '../apps/api/src/database/store.service';
import { ApprovalsService } from '../apps/api/src/modules/approvals/approvals.service';
import { CredentialsService } from '../apps/api/src/modules/credentials/credentials.service';
import { WorkflowsService } from '../apps/api/src/modules/workflows/workflows.service';
import { AiService } from '../apps/api/src/modules/ai/ai.service';

describe('Approval Governance, AI Gateway Services & Social Media Validation', () => {
  let store: DataStoreService;
  let approvals: ApprovalsService;
  let credentials: CredentialsService;
  let workflows: WorkflowsService;
  let ai: AiService;

  beforeEach(() => {
    store = new DataStoreService();
    approvals = new ApprovalsService(store);
    credentials = new CredentialsService(store);
    workflows = new WorkflowsService(store);
    ai = new AiService(store, credentials, workflows);
  });

  it('enforces Human, Auto, Conditional policies, critical action protection, and edit-and-approve resumption', async () => {
    const wsId = 'ws_test';
    const userId = 'usr_test';

    const policy = approvals.createPolicy({
      workspaceId: wsId,
      actorUserId: userId,
      name: 'Smart Conditional Guardrail',
      mode: 'conditional',
      rules: [
        {
          name: 'Auto low risk',
          priority: 10,
          condition: {
            actionTypes: ['social.publish', 'data.sync'],
            maxRiskLevel: 'low',
            contentMustNotMatch: ['confidential'],
          },
          outcome: 'auto',
          requireCriticalExplicit: true,
        },
      ],
    });

    // Low risk safe payload -> auto-approved
    const lowSafe = approvals.evaluateApprovalGate({
      workspaceId: wsId,
      policyId: policy.id,
      title: 'Weekly Update',
      actionType: 'social.publish',
      riskLevel: 'low',
      payload: { text: 'Weekly update is live!' },
    });
    expect(lowSafe.status).toBe('AUTO_APPROVED');

    // Low risk containing forbidden content word -> downgraded to pending human approval
    const blockedKeyword = approvals.evaluateApprovalGate({
      workspaceId: wsId,
      policyId: policy.id,
      title: 'Confidential Post',
      actionType: 'social.publish',
      riskLevel: 'low',
      payload: { text: 'Internal confidential launch numbers' },
    });
    expect(blockedKeyword.status).toBe('PENDING_HUMAN');

    // Critical risk or payment/delete even under pure AUTO policy -> always requires explicit human sign-off
    const autoPolicy = approvals.createPolicy({
      workspaceId: wsId,
      actorUserId: userId,
      name: 'Aggressive Auto',
      mode: 'auto',
      rules: [],
    });
    const criticalAction = approvals.evaluateApprovalGate({
      workspaceId: wsId,
      policyId: autoPolicy.id,
      title: 'Charge Customer Card',
      actionType: 'payment.charge',
      riskLevel: 'critical',
      payload: { amountUsd: 5000 },
    });
    expect(criticalAction.status).toBe('PENDING_HUMAN');

    // Request creation, idempotent edited_and_approved, and resume hook
    let resumedWith: { executionId: string; approved: boolean; editedPayload?: Record<string, unknown> } | null = null;
    approvals.registerExecutionResumeHandler(async (executionId, approved, editedPayload) => {
      resumedWith = { executionId, approved, editedPayload };
    });

    const gate = approvals.evaluateApprovalGate({
      workspaceId: wsId,
      policyId: null,
      executionId: 'exec_pause_1',
      stepNodeKey: 'n2',
      title: 'Publish Announcement',
      actionType: 'social.publish',
      riskLevel: 'medium',
      payload: { contentText: 'Draft text', apiKey: 'sk-should-be-redacted' },
    });
    expect(gate.status).toBe('PENDING_HUMAN');
    expect(JSON.stringify(gate.request.payload)).not.toContain('sk-should-be-redacted');

    const decided = await approvals.decideRequest({
      workspaceId: wsId,
      requestId: gate.request.id,
      actorUserId: userId,
      decision: 'edited_and_approved',
      editedPayload: { contentText: 'Edited approved text!' },
      idempotencyKey: 'dec_idem_1',
    });
    expect(decided.request.status).toBe('EDITED_AND_APPROVED');
    expect(resumedWith).toEqual({
      executionId: 'exec_pause_1',
      approved: true,
      editedPayload: { contentText: 'Edited approved text!' },
    });

    // Replaying identical idempotency key returns cleanly without re-triggering
    const replayed = await approvals.decideRequest({
      workspaceId: wsId,
      requestId: gate.request.id,
      actorUserId: userId,
      decision: 'edited_and_approved',
      idempotencyKey: 'dec_idem_1',
    });
    expect(replayed.deduplicated).toBe(true);
  });

  it('enhances prompts without erasing user intent, generates valid Draft workflows, and assists field values safely', async () => {
    const wsId = 'ws_ai';
    const userId = 'usr_ai';

    const original = 'Post weekly product update to X after approval';
    const enhanced = await ai.enhancePrompt(wsId, original);
    expect(enhanced.originalPrompt).toBe(original);
    expect(enhanced.structuredPrompt).toContain(original);

    const generated = await ai.generateWorkflow({
      workspaceId: wsId,
      actorUserId: userId,
      prompt: 'When webhook triggers, use AI summary, require human approval, then publish to Instagram',
      providerKey: 'gemini',
      saveAsDraft: true,
    });
    expect(generated.workflow).not.toBeNull();
    expect(generated.workflow?.status).toBe('draft');

    const validation = validateWorkflowGraph(
      generated.preview.nodes,
      generated.preview.connections,
      defaultNodeRegistry.getKnownTypes(),
    );
    expect(validation.valid).toBe(true);
    for (const node of generated.preview.nodes) {
      expect(defaultNodeRegistry.get(node.type)).toBeDefined();
    }

    const assistCron = ai.assistField({
      workspaceId: wsId,
      nodeType: 'trigger_schedule',
      operation: 'default',
      fieldId: 'cronExpression',
      fieldDescription: '5-field cron expression',
      currentValue: '',
      workflowContext: {},
    });
    expect(assistCron.suggestedValue).toBe('0 9 * * 1-5');

    const assistSecret = ai.assistField({
      workspaceId: wsId,
      nodeType: 'action_http',
      operation: 'default',
      fieldId: 'apiKey',
      fieldDescription: 'Secret token',
      currentValue: '',
      workflowContext: {},
    });
    expect(assistSecret.suggestedValue).not.toMatch(/^sk-/);
    expect(assistSecret.explanation.toLowerCase()).toContain('workspace credentials');
  });

  it('validates all 9 social media platforms including text length, media requirements, scopes, and HTTPS safety', () => {
    expect(Object.keys(SOCIAL_PLATFORM_RULES)).toHaveLength(9);

    expect(
      validateSocialPayload('x', 'A'.repeat(281), [], ['tweet.write']).valid,
    ).toBe(false);
    expect(
      validateSocialPayload('instagram', 'Photo caption', [], ['instagram_content_publish']).valid,
    ).toBe(false);
    expect(
      validateSocialPayload('instagram', 'Photo caption', ['http://127.0.0.1/img.jpg'], ['instagram_content_publish']).valid,
    ).toBe(false);
    expect(
      validateSocialPayload('instagram', 'Photo caption', ['https://cdn.example.com/launch.jpg'], ['instagram_content_publish']).valid,
    ).toBe(true);
  });
});
