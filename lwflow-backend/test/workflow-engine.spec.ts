import { describe, it, expect } from 'vitest';
import { NODE_CATEGORIES } from '@lwflow/shared-types';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import {
  evaluateBranchCondition,
  resolveTemplateString,
  topologicalSort,
  validateWorkflowGraph,
  type GraphConnection,
  type GraphNode,
} from '@lwflow/workflow-schema';
import { executeWorkflowGraph } from '@lwflow/execution-engine';
import { computeNextRunAt, evaluateScheduleDue } from '../apps/worker/src/scheduler-worker/scheduler.worker';
import { evaluateRetryPolicy } from '../apps/worker/src/retry-worker/retry.policy';

describe('Workflow Graph, Execution Engine, 40 Node Categories & Workers', () => {
  it('registers all 40 requested node categories in NodeRegistry', () => {
    expect(NODE_CATEGORIES).toHaveLength(40);
    const categoriesInRegistry = new Set(defaultNodeRegistry.listAll().map((d) => d.category));
    for (const cat of NODE_CATEGORIES) {
      expect(categoriesInRegistry.has(cat.id)).toBe(true);
    }
  });

  it('validates DAG errors including missing triggers, cycles, broken connections, invalid ports, and orphans', () => {
    const cyclicNodes: GraphNode[] = [
      { id: 'n1', type: 'data_transform', category: 'data_transformation_nodes', label: 'A', config: {}, inputPorts: ['main'], outputPorts: ['main'], posX: 0, posY: 0, enabled: true },
      { id: 'n2', type: 'data_transform', category: 'data_transformation_nodes', label: 'B', config: {}, inputPorts: ['main'], outputPorts: ['main'], posX: 100, posY: 0, enabled: true },
      { id: 'n3', type: 'logic_wait', category: 'logic_nodes', label: 'Orphan', config: {}, inputPorts: ['main'], outputPorts: ['main'], posX: 200, posY: 0, enabled: true },
    ];
    const cyclicEdges: GraphConnection[] = [
      { id: 'c1', sourceId: 'n1', targetId: 'n2', sourceOutputPort: 'nonexistent_port', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'c2', sourceId: 'n2', targetId: 'n1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'c3', sourceId: 'n2', targetId: 'missing_node', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
    ];
    const res = validateWorkflowGraph(cyclicNodes, cyclicEdges, defaultNodeRegistry.getKnownTypes());
    expect(res.valid).toBe(false);
    const codes = new Set(res.issues.map((i) => i.code));
    expect(codes.has('MISSING_TRIGGER')).toBe(true);
    expect(codes.has('CYCLE_DETECTED')).toBe(true);
    expect(codes.has('BROKEN_CONNECTION')).toBe(true);
    expect(codes.has('INVALID_SOURCE_PORT')).toBe(true);
    expect(codes.has('ORPHAN_NODE')).toBe(true);
  });

  it('executes topological graph with IF branching, expression mapping, and error-branch routing', async () => {
    const nodes: GraphNode[] = [
      { id: 't1', type: 'trigger_manual', category: 'trigger_nodes', label: 'Start', config: {}, inputPorts: [], outputPorts: ['main'], posX: 0, posY: 0, enabled: true },
      { id: 'd1', type: 'data_transform', category: 'data_transformation_nodes', label: 'Enrich', config: { mapping: { greeting: 'Hi {{ $json.name }}', priority: '{{ $json.priority }}' } }, inputPorts: ['main'], outputPorts: ['main'], posX: 120, posY: 0, enabled: true },
      { id: 'if1', type: 'logic_if', category: 'logic_nodes', label: 'High Priority?', config: { expression: '{{ $json.priority }} == high' }, inputPorts: ['main'], outputPorts: ['true', 'false'], posX: 240, posY: 0, enabled: true },
      { id: 'ok1', type: 'testing_assert', category: 'testing_debugging_nodes', label: 'Assert High Branch', config: { expression: '{{ $json.greeting }} == Hi Aria' }, inputPorts: ['main'], outputPorts: ['main'], posX: 360, posY: 0, enabled: true },
      { id: 'no1', type: 'testing_assert', category: 'testing_debugging_nodes', label: 'Assert Low Branch', config: { expression: 'true' }, inputPorts: ['main'], outputPorts: ['main'], posX: 360, posY: 120, enabled: true },
    ];
    const connections: GraphConnection[] = [
      { id: 'e1', sourceId: 't1', targetId: 'd1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e2', sourceId: 'd1', targetId: 'if1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e3', sourceId: 'if1', targetId: 'ok1', sourceOutputPort: 'true', targetInputPort: 'main', connectionType: 'branch' },
      { id: 'e4', sourceId: 'if1', targetId: 'no1', sourceOutputPort: 'false', targetInputPort: 'main', connectionType: 'branch' },
    ];

    expect(topologicalSort(nodes, connections).map((n) => n.id)[0]).toBe('t1');
    expect(resolveTemplateString('Hi {{ $json.name }}', { name: 'Aria' })).toBe('Hi Aria');
    expect(evaluateBranchCondition('{{ $json.score }} >= 80', { score: 92 })).toBe(true);

    const runResult = await executeWorkflowGraph({
      executionId: 'exec_test_1',
      workspaceId: 'ws_1',
      nodes,
      connections,
      initialPayload: { name: 'Aria', priority: 'high' },
      registry: defaultNodeRegistry,
    });

    expect(runResult.status).toBe('SUCCEEDED');
    const stepMap = new Map(runResult.steps.map((s) => [s.nodeKey, s]));
    expect(stepMap.get('ok1')?.status).toBe('succeeded');
    expect(stepMap.get('no1')?.status).toBe('skipped');
  });

  it('routes failed nodes through explicit error connections and stops non-transient retries immediately', async () => {
    const nodes: GraphNode[] = [
      { id: 't1', type: 'trigger_manual', category: 'trigger_nodes', label: 'Start', config: {}, inputPorts: [], outputPorts: ['main'], posX: 0, posY: 0, enabled: true },
      { id: 'h1', type: 'action_http', category: 'action_nodes', label: 'SSRF Blocked Call', config: { url: 'http://169.254.169.254/latest/meta-data/', method: 'GET' }, inputPorts: ['main'], outputPorts: ['main', 'error'], posX: 120, posY: 0, enabled: true },
      { id: 'fb', type: 'data_transform', category: 'data_transformation_nodes', label: 'Error Recovery', config: { mapping: { recovered: true } }, inputPorts: ['main'], outputPorts: ['main'], posX: 240, posY: 80, enabled: true },
    ];
    const connections: GraphConnection[] = [
      { id: 'e1', sourceId: 't1', targetId: 'h1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' },
      { id: 'e2', sourceId: 'h1', targetId: 'fb', sourceOutputPort: 'error', targetInputPort: 'main', connectionType: 'error' },
    ];

    const res = await executeWorkflowGraph({
      executionId: 'exec_err_route',
      workspaceId: 'ws_1',
      nodes,
      connections,
      initialPayload: {},
      registry: defaultNodeRegistry,
    });

    expect(res.status).toBe('SUCCEEDED');
    const httpStep = res.steps.find((s) => s.nodeKey === 'h1');
    const recoveryStep = res.steps.find((s) => s.nodeKey === 'fb');
    expect(httpStep?.status).toBe('failed');
    expect(httpStep?.attempt).toBe(1); // Non-transient permission/SSRF block stops retries immediately
    expect(recoveryStep?.status).toBe('succeeded');

    const validationRetry = evaluateRetryPolicy({
      attempt: 1,
      maxRetries: 3,
      baseDelayMs: 1000,
      errorCategory: 'invalid_data',
    });
    expect(validationRetry.shouldRetry).toBe(false);

    const transientRetry = evaluateRetryPolicy({
      attempt: 2,
      maxRetries: 3,
      baseDelayMs: 1000,
      errorCategory: 'timeout',
    });
    expect(transientRetry.shouldRetry).toBe(true);
    expect(transientRetry.delayMs).toBeGreaterThanOrEqual(2000);
  });

  it('evaluates timezone-aware cron schedules with misfire policy and duplicate guard', () => {
    const baseTime = new Date('2026-11-29T10:00:00Z');
    const nextRun = computeNextRunAt('0 * * * *', 'America/New_York', baseTime);
    expect(nextRun).not.toBeNull();

    const due = evaluateScheduleDue(
      {
        id: 'sch_1',
        workspaceId: 'ws_1',
        workflowId: 'wf_1',
        cronExpression: '*/15 * * * *',
        timezone: 'UTC',
        misfirePolicy: 'skip',
        enabled: true,
        nextRunAt: new Date(baseTime.getTime() - 5000),
        lastRunAt: null,
      },
      baseTime,
    );
    expect(due.shouldTrigger).toBe(true);
    expect(due.reason).toBe('due');

    const skippedMisfire = evaluateScheduleDue(
      {
        id: 'sch_1',
        workspaceId: 'ws_1',
        workflowId: 'wf_1',
        cronExpression: '*/15 * * * *',
        timezone: 'UTC',
        misfirePolicy: 'skip',
        enabled: true,
        nextRunAt: new Date(baseTime.getTime() - 300_000),
        lastRunAt: null,
      },
      baseTime,
    );
    expect(skippedMisfire.shouldTrigger).toBe(false);
    expect(skippedMisfire.reason).toBe('misfire_skipped');

    const duplicate = evaluateScheduleDue(
      {
        id: 'sch_1',
        workspaceId: 'ws_1',
        workflowId: 'wf_1',
        cronExpression: '*/15 * * * *',
        timezone: 'UTC',
        misfirePolicy: 'run_once',
        enabled: true,
        nextRunAt: baseTime,
        lastRunAt: baseTime,
      },
      baseTime,
    );
    expect(duplicate.shouldTrigger).toBe(false);
    expect(duplicate.reason).toBe('already_dispatched');
  });
});
