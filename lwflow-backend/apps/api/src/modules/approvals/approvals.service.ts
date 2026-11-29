import { Injectable, Inject, NotFoundException, BadRequestException } from '@nestjs/common';
import { createId } from '@lwflow/utilities';
import { redactObjectSecrets } from '@lwflow/security';
import {
  DataStoreService,
  type ApprovalPolicyEntity,
  type ApprovalPolicyRuleEntity,
  type ApprovalRequestEntity,
} from '../../database/store.service';

const RISK_ORDER: Record<'low' | 'medium' | 'high' | 'critical', number> = {
  low: 1,
  medium: 2,
  high: 3,
  critical: 4,
};

const CRITICAL_KEYWORDS = ['payment', 'charge', 'refund', 'delete', 'purge', 'bulk'];

@Injectable()
export class ApprovalsService {
  // Optional callback set by ExecutionsService so approvals cleanly resume paused workflows without circular DI
  private onExecutionResumed?: (executionId: string, approved: boolean, editedPayload?: Record<string, unknown>) => Promise<void>;

  constructor(@Inject(DataStoreService) private readonly store: DataStoreService) {}

  registerExecutionResumeHandler(
    handler: (executionId: string, approved: boolean, editedPayload?: Record<string, unknown>) => Promise<void>,
  ) {
    this.onExecutionResumed = handler;
  }

  listPolicies(workspaceId: string) {
    return Array.from(this.store.approvalPolicies.values()).filter((p) => p.workspaceId === workspaceId);
  }

  createPolicy(input: {
    workspaceId: string;
    actorUserId: string;
    name: string;
    description?: string;
    mode: 'human' | 'auto' | 'conditional';
    rules: Array<Omit<ApprovalPolicyRuleEntity, 'id'>>;
  }) {
    const existingMax = Math.max(
      0,
      ...Array.from(this.store.approvalPolicies.values())
        .filter((p) => p.workspaceId === input.workspaceId && p.name === input.name.trim())
        .map((p) => p.version),
    );
    const id = createId('pol');
    const policy: ApprovalPolicyEntity = {
      id,
      workspaceId: input.workspaceId,
      name: input.name.trim(),
      description: input.description?.trim() ?? '',
      mode: input.mode,
      version: existingMax + 1,
      isActive: true,
      rules: [...input.rules]
        .sort((a, b) => a.priority - b.priority)
        .map((r) => ({ ...r, id: createId('rule') })),
      createdAt: new Date(),
    };
    this.store.approvalPolicies.set(id, policy);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'approval_policy.created',
      resourceType: 'approval_policy',
      resourceId: id,
      metadata: { mode: input.mode, version: policy.version, ruleCount: policy.rules.length },
    });
    return policy;
  }

  evaluateApprovalGate(input: {
    workspaceId: string;
    policyId?: string | null;
    executionId?: string | null;
    stepNodeKey?: string | null;
    title: string;
    actionType: string;
    appKey?: string;
    accountId?: string;
    riskLevel?: 'low' | 'medium' | 'high' | 'critical';
    payload: Record<string, unknown>;
    requestedById?: string | null;
  }): { status: 'AUTO_APPROVED' | 'PENDING_HUMAN'; request: ApprovalRequestEntity } {
    const policy = input.policyId ? this.store.approvalPolicies.get(input.policyId) : undefined;
    const isCriticalAction =
      input.riskLevel === 'critical' ||
      CRITICAL_KEYWORDS.some((kw) => input.actionType.toLowerCase().includes(kw));
    const effectiveRisk: 'low' | 'medium' | 'high' | 'critical' = isCriticalAction
      ? 'critical'
      : input.riskLevel ?? 'medium';

    let outcomeMode: 'human' | 'auto' | 'conditional' = policy?.mode ?? 'human';
    let autoEligible = false;

    if (policy && policy.isActive && policy.workspaceId === input.workspaceId) {
      if (policy.mode === 'auto') {
        autoEligible = !isCriticalAction; // Critical operations (payments, deletion, bulk) always require explicit human authorization
      } else if (policy.mode === 'conditional') {
        const sortedRules = [...policy.rules].sort((a, b) => a.priority - b.priority);
        const nowHourUtc = new Date().getUTCHours();
        const serializedPayload = JSON.stringify(input.payload).toLowerCase();

        for (const rule of sortedRules) {
          const cond = rule.condition;
          if (cond.actionTypes?.length && !cond.actionTypes.includes(input.actionType)) continue;
          if (cond.appKeys?.length && (!input.appKey || !cond.appKeys.includes(input.appKey))) continue;
          if (cond.accountIds?.length && (!input.accountId || !cond.accountIds.includes(input.accountId))) continue;
          if (cond.maxRiskLevel && RISK_ORDER[effectiveRisk] > RISK_ORDER[cond.maxRiskLevel]) continue;
          if (cond.allowedHoursUtc) {
            const [startH, endH] = cond.allowedHoursUtc;
            const inWindow = startH <= endH ? nowHourUtc >= startH && nowHourUtc <= endH : nowHourUtc >= startH || nowHourUtc <= endH;
            if (!inWindow) continue;
          }
          if (cond.contentMustNotMatch?.some((pat) => serializedPayload.includes(pat.toLowerCase()))) continue;

          if (rule.outcome === 'auto' && !(rule.requireCriticalExplicit && isCriticalAction)) {
            autoEligible = true;
          }
          break;
        }
      }
    }

    const reqId = createId('apr');
    const redactedPayload = redactObjectSecrets(input.payload);
    const now = new Date();

    if (autoEligible) {
      const req: ApprovalRequestEntity = {
        id: reqId,
        workspaceId: input.workspaceId,
        policyId: policy?.id ?? null,
        executionId: input.executionId ?? null,
        stepNodeKey: input.stepNodeKey ?? null,
        title: input.title,
        actionType: input.actionType,
        riskLevel: effectiveRisk,
        modeEvaluated: outcomeMode,
        status: 'APPROVED',
        payload: redactedPayload,
        editedPayload: null,
        requestedById: input.requestedById ?? null,
        delegatedToId: null,
        expiresAt: null,
        decisions: [
          {
            id: createId('dec'),
            decidedById: null,
            decision: 'APPROVED',
            comment: `Auto-approved by policy "${policy?.name}" v${policy?.version}.`,
            createdAt: now,
          },
        ],
        history: [
          {
            eventType: 'auto_approved',
            actorId: null,
            detail: { policyId: policy?.id, policyVersion: policy?.version, actionType: input.actionType },
            createdAt: now,
          },
        ],
        createdAt: now,
        resolvedAt: now,
      };
      this.store.approvalRequests.set(reqId, req);
      return { status: 'AUTO_APPROVED', request: req };
    }

    const req: ApprovalRequestEntity = {
      id: reqId,
      workspaceId: input.workspaceId,
      policyId: policy?.id ?? null,
      executionId: input.executionId ?? null,
      stepNodeKey: input.stepNodeKey ?? null,
      title: input.title,
      actionType: input.actionType,
      riskLevel: effectiveRisk,
      modeEvaluated: outcomeMode,
      status: 'PENDING',
      payload: redactedPayload,
      editedPayload: null,
      requestedById: input.requestedById ?? null,
      delegatedToId: null,
      expiresAt: new Date(now.getTime() + 48 * 3600 * 1000),
      decisions: [],
      history: [
        {
          eventType: 'created',
          actorId: input.requestedById ?? null,
          detail: { policyId: policy?.id ?? null, riskLevel: effectiveRisk },
          createdAt: now,
        },
      ],
      createdAt: now,
      resolvedAt: null,
    };
    this.store.approvalRequests.set(reqId, req);
    return { status: 'PENDING_HUMAN', request: req };
  }

  listRequests(workspaceId: string, status?: string) {
    return Array.from(this.store.approvalRequests.values())
      .filter((r) => r.workspaceId === workspaceId && (!status || r.status === status))
      .sort((a, b) => b.createdAt.getTime() - a.createdAt.getTime());
  }

  getRequest(workspaceId: string, requestId: string) {
    const req = this.store.approvalRequests.get(requestId);
    if (!req || req.workspaceId !== workspaceId) throw new NotFoundException('Approval request not found.');
    return req;
  }

  async decideRequest(input: {
    workspaceId: string;
    requestId: string;
    actorUserId: string;
    decision: 'approved' | 'edited_and_approved' | 'rejected' | 'changes_requested';
    comment?: string;
    editedPayload?: Record<string, unknown>;
    idempotencyKey?: string;
  }) {
    const req = this.getRequest(input.workspaceId, input.requestId);

    if (input.idempotencyKey) {
      const prior = req.decisions.find((d) => d.idempotencyKey === input.idempotencyKey);
      if (prior) return { deduplicated: true, request: req };
    }

    if (req.status !== 'PENDING' && req.status !== 'CHANGES_REQUESTED') {
      throw new BadRequestException(`Approval request is already resolved (${req.status}).`);
    }

    if (req.expiresAt && req.expiresAt.getTime() <= Date.now()) {
      req.status = 'EXPIRED';
      throw new BadRequestException('Approval request has expired.');
    }

    const statusMap = {
      approved: 'APPROVED',
      edited_and_approved: 'EDITED_AND_APPROVED',
      rejected: 'REJECTED',
      changes_requested: 'CHANGES_REQUESTED',
    } as const;

    const now = new Date();
    const nextStatus = statusMap[input.decision];
    req.status = nextStatus;
    if (input.editedPayload && input.decision === 'edited_and_approved') {
      req.editedPayload = redactObjectSecrets(input.editedPayload);
    }
    if (nextStatus !== 'CHANGES_REQUESTED') {
      req.resolvedAt = now;
    }

    req.decisions.push({
      id: createId('dec'),
      decidedById: input.actorUserId,
      decision: nextStatus,
      comment: input.comment,
      idempotencyKey: input.idempotencyKey,
      createdAt: now,
    });
    req.history.push({
      eventType: input.decision,
      actorId: input.actorUserId,
      detail: { comment: input.comment ?? null, hasEditedPayload: Boolean(input.editedPayload) },
      createdAt: now,
    });

    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: `approval.${input.decision}`,
      resourceType: 'approval_request',
      resourceId: req.id,
      metadata: { executionId: req.executionId, actionType: req.actionType },
    });

    if (req.executionId && this.onExecutionResumed && nextStatus !== 'CHANGES_REQUESTED') {
      const approved = nextStatus === 'APPROVED' || nextStatus === 'EDITED_AND_APPROVED';
      await this.onExecutionResumed(req.executionId, approved, req.editedPayload ?? undefined);
    }

    return { deduplicated: false, request: req };
  }

  delegateRequest(workspaceId: string, requestId: string, actorUserId: string, delegateUserId: string) {
    const req = this.getRequest(workspaceId, requestId);
    if (!this.store.getMembership(delegateUserId, workspaceId)) {
      throw new BadRequestException('Delegate user must be a member of the same workspace.');
    }
    req.delegatedToId = delegateUserId;
    req.history.push({
      eventType: 'delegated',
      actorId: actorUserId,
      detail: { delegatedToId: delegateUserId },
      createdAt: new Date(),
    });
    return req;
  }
}
