import { Injectable, Inject, NotFoundException, BadRequestException, OnModuleInit, Optional } from '@nestjs/common';
import { executeWorkflowGraph } from '@lwflow/execution-engine';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { validateWorkflowGraph } from '@lwflow/workflow-schema';
import { createId } from '@lwflow/utilities';
import { telemetry } from '../../common/telemetry';
import { DataStoreService, type ExecutionEntity } from '../../database/store.service';
import { PrismaPersistenceService } from '../../database/prisma-persistence.service';
import { CredentialsService } from '../credentials/credentials.service';
import { ApprovalsService } from '../approvals/approvals.service';
import { AiService } from '../ai/ai.service';

@Injectable()
export class ExecutionsService implements OnModuleInit {
  private readonly cancelledSet = new Set<string>();

  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(CredentialsService) private readonly credentials: CredentialsService,
    @Inject(ApprovalsService) private readonly approvals: ApprovalsService,
    @Inject(AiService) private readonly ai: AiService,
    @Optional() @Inject(PrismaPersistenceService) private readonly prisma?: PrismaPersistenceService,
  ) {}

  onModuleInit() {
    this.approvals.registerExecutionResumeHandler(async (executionId, approved, editedPayload) => {
      await this.resumePausedExecution(executionId, approved, editedPayload);
    });
  }

  listExecutions(workspaceId: string, status?: string, workflowId?: string, page?: number, pageSize?: number) {
    const items = Array.from(this.store.executions.values())
      .filter((e) => e.workspaceId === workspaceId)
      .filter((e) => !status || e.status === status)
      .filter((e) => !workflowId || e.workflowId === workflowId)
      .sort((a, b) => b.startedAt.getTime() - a.startedAt.getTime());
    if (page && pageSize) {
      const start = Math.max(0, (page - 1) * pageSize);
      return items.slice(start, start + pageSize);
    }
    return items;
  }

  getExecution(workspaceId: string, executionId: string) {
    const exec = this.store.executions.get(executionId);
    if (!exec || exec.workspaceId !== workspaceId) {
      throw new NotFoundException('Workflow execution not found.');
    }
    return exec;
  }

  getExecutionLogs(workspaceId: string, executionId: string) {
    const exec = this.getExecution(workspaceId, executionId);
    return exec.logs;
  }

  async startExecution(input: {
    workspaceId: string;
    workflowId: string;
    actorUserId: string;
    triggerType: string;
    mode: string;
    payload: Record<string, unknown>;
    idempotencyKey?: string;
  }) {
    if (input.idempotencyKey) {
      const existing = Array.from(this.store.executions.values()).find(
        (e) => e.workspaceId === input.workspaceId && e.idempotencyKey === input.idempotencyKey,
      );
      if (existing) return existing;
    }

    const wf = this.store.workflows.get(input.workflowId);
    if (!wf || wf.workspaceId !== input.workspaceId) {
      throw new NotFoundException('Workflow not found in workspace.');
    }
    const ver = wf.activeVersionId ? this.store.workflowVersions.get(wf.activeVersionId) : undefined;
    if (!ver) throw new BadRequestException('Workflow has no active version snapshot.');

    const validation = validateWorkflowGraph(
      ver.nodes,
      ver.connections,
      defaultNodeRegistry.getKnownTypes(),
      defaultNodeRegistry.getCredentialRequiredTypes(),
    );
    if (!validation.valid) {
      throw new BadRequestException({
        message: 'Workflow graph failed validation prior to execution.',
        details: validation.issues,
      });
    }

    const execId = createId('exec');
    const entity: ExecutionEntity = {
      id: execId,
      workspaceId: input.workspaceId,
      workflowId: wf.id,
      workflowVersionId: ver.id,
      temporalWorkflowId: `lwflow-wf-${execId}`,
      idempotencyKey: input.idempotencyKey ?? null,
      triggerType: input.triggerType,
      mode: input.mode,
      status: 'RUNNING',
      triggerPayload: input.payload,
      outputPayload: null,
      steps: [],
      logs: [{ level: 'INFO', message: `Starting execution of "${wf.name}" v${ver.versionNumber}`, timestamp: new Date().toISOString() }],
      errorCategory: null,
      errorSummary: null,
      durationMs: null,
      pausedAtNodeKey: null,
      startedAt: new Date(),
      finishedAt: null,
    };
    this.store.executions.set(execId, entity);

    const agentMemoryStore = new Map<string, string[]>();
    const memoryAccessor = {
      read: async (scopeKey: string, limit: number) => {
        const prefix = `${input.workspaceId}:${input.actorUserId}:`;
        if (!scopeKey.startsWith(prefix)) return [];
        const list = agentMemoryStore.get(scopeKey) ?? [];
        return list.slice(-limit);
      },
      write: async (scopeKey: string, entry: string) => {
        const prefix = `${input.workspaceId}:${input.actorUserId}:`;
        if (!scopeKey.startsWith(prefix)) {
          throw new BadRequestException('Tenant/user isolation violation on Agent memory write.');
        }
        const list = agentMemoryStore.get(scopeKey) ?? [];
        list.push(entry);
        agentMemoryStore.set(scopeKey, list.slice(-50));
      },
    };

    const runResult = await executeWorkflowGraph({
      executionId: execId,
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      nodes: ver.nodes,
      connections: ver.connections,
      initialPayload: input.payload,
      registry: defaultNodeRegistry,
      secretResolver: async (credId) => this.credentials.resolveSecretForWorker(input.workspaceId, credId),
      aiRunner: async (params) => {
        const res = await this.ai.runCompletion({
          workspaceId: input.workspaceId,
          feature: 'node_ai',
          providerKey: params.providerKey as never,
          modelKey: params.modelKey,
          systemPrompt: params.systemPrompt,
          prompt: params.prompt,
          temperature: params.temperature,
          maxTokens: params.maxTokens,
          topP: params.topP,
          topK: params.topK,
          frequencyPenalty: params.frequencyPenalty,
          presencePenalty: params.presencePenalty,
          stopSequences: params.stopSequences,
          seed: params.seed,
          streaming: params.streaming,
          jsonMode: params.jsonMode,
          baseUrl: params.baseUrl,
          credentialId: params.credentialId,
          timeoutMs: params.timeoutMs,
          providerOptions: params.providerOptions,
        });
        return { text: res.text, tokensUsed: res.totalTokens, providerKey: res.providerKey, modelKey: res.modelKey };
      },
      toolExecutor: async (binding, args) => {
        if (binding.nodeType === 'mcp_tool' && binding.mcpServerId) {
          const mcp = this.store.mcpServers.get(binding.mcpServerId);
          if (!mcp || mcp.workspaceId !== input.workspaceId || mcp.status !== 'connected') {
            throw new BadRequestException(`MCP server "${binding.mcpServerId}" is not connected in workspace.`);
          }
          const discovered = mcp.discoveredTools.find((t) => t.name === binding.toolName);
          if (!discovered) {
            throw new BadRequestException(`MCP tool "${binding.toolName}" was not discovered on server "${mcp.name}".`);
          }
          return { mcpServer: mcp.name, toolName: discovered.name, argsChecked: args, status: 'verified_ready' };
        }
        const desc = defaultNodeRegistry.get(binding.nodeType);
        if (!desc?.handler) {
          throw new BadRequestException(`Tool node type "${binding.nodeType}" has no executable handler.`);
        }
        const outcome = await desc.handler({
          workspaceId: input.workspaceId,
          actorUserId: input.actorUserId,
          executionId: execId,
          nodeId: binding.nodeId,
          config: binding.config,
          input: args,
          resolvedSecrets: {},
        });
        if (outcome.status === 'failed') {
          throw new BadRequestException(outcome.errorMessage || `Tool "${binding.toolName}" failed.`);
        }
        return outcome.output;
      },
      memoryAccessor,
      approvalHook: async ({ executionId, node, input: stepInput }) => {
        const evalResult = this.approvals.evaluateApprovalGate({
          workspaceId: input.workspaceId,
          policyId: (node.config.policyId as string | undefined) ?? null,
          executionId,
          stepNodeKey: node.id,
          title: `Approval required for step "${node.label}"`,
          actionType: String(node.config.actionType ?? (node.type === 'ai_agent' ? 'ai.agent_run' : 'workflow.step')),
          riskLevel: (node.config.riskLevel as 'low' | 'medium' | 'high' | 'critical') ?? 'medium',
          payload: stepInput,
          requestedById: input.actorUserId,
        });
        return {
          approved: evalResult.status === 'AUTO_APPROVED',
          pauseRequired: evalResult.status === 'PENDING_HUMAN',
        };
      },
      isCancelled: async () => this.cancelledSet.has(execId),
    });

    this.applyRunResult(entity, runResult);
    this.recordExecutionNotification(entity, input.actorUserId);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: `execution.${entity.status.toLowerCase()}`,
      resourceType: 'execution',
      resourceId: execId,
      metadata: { workflowId: wf.id, status: entity.status },
    });

    return entity;
  }

  async resumePausedExecution(executionId: string, approved: boolean, editedPayload?: Record<string, unknown>) {
    const exec = this.store.executions.get(executionId);
    if (!exec || exec.status !== 'WAITING_APPROVAL' || !exec.pausedAtNodeKey) return exec;
    const ver = this.store.workflowVersions.get(exec.workflowVersionId);
    if (!ver) return exec;

    const priorOutputs: Record<string, Record<string, unknown>> = {};
    for (const s of exec.steps) {
      if (s.status === 'succeeded' && typeof s.nodeKey === 'string') {
        priorOutputs[s.nodeKey] = (s.output as Record<string, unknown>) ?? {};
      }
    }

    const res = await executeWorkflowGraph({
      executionId: exec.id,
      workspaceId: exec.workspaceId,
      nodes: ver.nodes,
      connections: ver.connections,
      initialPayload: { ...exec.triggerPayload, ...(editedPayload ?? {}) },
      resumeFromNodeKey: exec.pausedAtNodeKey,
      resumeApproved: approved,
      priorStepOutputs: priorOutputs,
      registry: defaultNodeRegistry,
      secretResolver: async (credId) => this.credentials.resolveSecretForWorker(exec.workspaceId, credId),
      aiRunner: async (params) => {
        const aiRes = await this.ai.runCompletion({
          workspaceId: exec.workspaceId,
          feature: 'node_ai',
          providerKey: params.providerKey as never,
          modelKey: params.modelKey,
          systemPrompt: params.systemPrompt,
          prompt: params.prompt,
          temperature: params.temperature,
          maxTokens: params.maxTokens,
          topP: params.topP,
          topK: params.topK,
          frequencyPenalty: params.frequencyPenalty,
          presencePenalty: params.presencePenalty,
          stopSequences: params.stopSequences,
          seed: params.seed,
          streaming: params.streaming,
          jsonMode: params.jsonMode,
          baseUrl: params.baseUrl,
          credentialId: params.credentialId,
          timeoutMs: params.timeoutMs,
        });
        return { text: aiRes.text, tokensUsed: aiRes.totalTokens, providerKey: aiRes.providerKey, modelKey: aiRes.modelKey };
      },
      isCancelled: async () => this.cancelledSet.has(exec.id),
    });

    this.applyRunResult(exec, res, true);
    return exec;
  }

  cancelExecution(workspaceId: string, executionId: string, actorUserId: string) {
    const exec = this.getExecution(workspaceId, executionId);
    this.cancelledSet.add(executionId);
    if (exec.status === 'RUNNING' || exec.status === 'WAITING_APPROVAL' || exec.status === 'PENDING') {
      exec.status = 'CANCELLED';
      exec.finishedAt = new Date();
      exec.logs.push({ level: 'WARN', message: 'Execution cancelled by user.', timestamp: new Date().toISOString() });
    }
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'execution.cancelled',
      resourceType: 'execution',
      resourceId: executionId,
      metadata: {},
    });
    return exec;
  }

  diagnoseFailure(workspaceId: string, executionId: string) {
    const exec = this.getExecution(workspaceId, executionId);
    const failedStep = exec.steps.find((s) => s.status === 'failed');
    const errMsg = String(failedStep?.errorMessage ?? exec.errorSummary ?? 'No error recorded');
    const category = String(failedStep?.errorCategory ?? exec.errorCategory ?? 'server_failure');

    let plainLanguage = 'An operation inside this workflow encountered an error.';
    let proposedFix = 'Inspect failing node configuration and retry.';
    let requiresApprovalForPatch = false;

    if (category === 'connections' || errMsg.toLowerCase().includes('ssrf') || errMsg.toLowerCase().includes('url')) {
      plainLanguage = 'The HTTP or browser node URL was blocked or malformed.';
      proposedFix = 'Update the node URL to a valid public HTTPS endpoint.';
    } else if (category === 'authentication' || errMsg.toLowerCase().includes('token')) {
      plainLanguage = 'A connected integration credential or OAuth token is missing or expired.';
      proposedFix = 'Reconnect or rotate the credential in Credential Vault before retrying.';
      requiresApprovalForPatch = true;
    } else if (category === 'rate_limit') {
      plainLanguage = 'The external provider rate-limited requests.';
      proposedFix = 'Increase retry backoff or reduce request frequency.';
    } else if (category === 'ai') {
      plainLanguage = 'AI Model invocation failed or provider key is missing.';
      proposedFix = 'Select an available configured AI provider/model in AI Model Gateway.';
    }

    return {
      executionId: exec.id,
      workflowId: exec.workflowId,
      failedNodeKey: failedStep?.nodeKey ?? null,
      errorCategory: category,
      sanitizedError: errMsg,
      plainLanguageSummary: plainLanguage,
      recoveryOptions: ['fix_automatically_with_ai', 'fix_manually'],
      proposedPatch: {
        description: proposedFix,
        preservesOriginalVersion: true,
        requiresApproval: requiresApprovalForPatch,
        suggestedNodeSettingsPatch:
          category === 'rate_limit' ? { maxRetries: 3, timeoutMs: 45000 } : null,
      },
    };
  }

  async recoverExecution(
    workspaceId: string,
    executionId: string,
    actorUserId: string,
    mode: 'fix_automatically_with_ai' | 'fix_manually',
    manualNodeConfigPatch?: Record<string, unknown>,
  ) {
    const exec = this.getExecution(workspaceId, executionId);
    const wf = this.store.workflows.get(exec.workflowId);
    if (!wf) throw new NotFoundException('Parent workflow not found.');

    if (mode === 'fix_manually' && manualNodeConfigPatch) {
      const activeVer = wf.activeVersionId ? this.store.workflowVersions.get(wf.activeVersionId) : undefined;
      const failedStep = exec.steps.find((s) => s.status === 'failed');
      if (activeVer && failedStep) {
        const nextNum = wf.currentVersionNo + 1;
        const verId = createId('wfv');
        const patchedNodes = activeVer.nodes.map((n) =>
          n.id === failedStep.nodeKey ? { ...n, config: { ...n.config, ...manualNodeConfigPatch } } : n,
        );
        this.store.workflowVersions.set(verId, {
          ...activeVer,
          id: verId,
          versionNumber: nextNum,
          changelog: `Manual failure recovery patch from execution ${exec.id}`,
          nodes: patchedNodes,
          isPublished: true,
          createdById: actorUserId,
          createdAt: new Date(),
        });
        wf.currentVersionNo = nextNum;
        wf.activeVersionId = verId;
        wf.updatedAt = new Date();
      }
    }

    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: `execution.recovery_${mode}`,
      resourceType: 'execution',
      resourceId: executionId,
      metadata: { hasManualPatch: Boolean(manualNodeConfigPatch) },
    });

    const retried = await this.startExecution({
      workspaceId,
      workflowId: wf.id,
      actorUserId,
      triggerType: 'manual',
      mode: 'RECOVERY_RETRY',
      payload: { ...exec.triggerPayload, recoveredFromExecutionId: exec.id, recoveryMode: mode },
    });
    return { recoveryMode: mode, retriedExecution: retried };
  }

  private applyRunResult(
    entity: ExecutionEntity,
    res: Awaited<ReturnType<typeof executeWorkflowGraph>>,
    appendSteps = false,
  ) {
    entity.status = res.status;
    const mappedSteps = res.steps as unknown as Array<Record<string, unknown>>;
    entity.steps = appendSteps ? [...entity.steps, ...mappedSteps] : mappedSteps;
    entity.logs = [...entity.logs, ...res.logs];
    entity.outputPayload = res.finalOutput;
    entity.errorCategory = res.errorCategory ?? null;
    entity.errorSummary = res.errorSummary ?? null;
    entity.durationMs = res.totalDurationMs;
    entity.pausedAtNodeKey = res.pausedAtNodeKey ?? null;
    if (res.status !== 'WAITING_APPROVAL') {
      entity.finishedAt = new Date();
    }
    telemetry.recordExecutionOutcome(entity.status);
    void this.prisma?.persistExecutionRecord(entity);
  }

  private recordExecutionNotification(exec: ExecutionEntity, userId: string) {
    if (exec.status !== 'FAILED' && exec.status !== 'WAITING_APPROVAL') return;
    const dedupeKey = `exec:${exec.id}:${exec.status}`;
    if (Array.from(this.store.notifications.values()).some((n) => n.dedupeKey === dedupeKey)) return;
    const id = createId('ntf');
    this.store.notifications.set(id, {
      id,
      workspaceId: exec.workspaceId,
      userId,
      dedupeKey,
      channel: 'in_app',
      severity: exec.status === 'FAILED' ? 'error' : 'warning',
      title: exec.status === 'FAILED' ? 'Workflow Execution Failed' : 'Approval Required to Continue',
      message: exec.errorSummary || `Execution ${exec.id} is awaiting human review.`,
      targetRoute: `execution/${exec.id}`,
      readAt: null,
      createdAt: new Date(),
    });
  }
}
