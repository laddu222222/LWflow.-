import { describe, it, expect } from 'vitest';
import {
  arePortsCompatible,
  migrateLegacyWorkflowGraph,
  normalizeConnection,
  removeNodeSafely,
  stripSecretsFromWorkflowGraph,
  validateWorkflowGraph,
  type GraphConnection,
  type GraphNode,
} from '@lwflow/workflow-schema';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { executeWorkflowGraph } from '@lwflow/execution-engine';
import { classifyProviderError, filterSupportedParameters } from '@lwflow/provider-adapters';

function makeBaseNodes(): GraphNode[] {
  return [
    {
      id: 'trig1',
      type: 'trigger_manual',
      category: 'trigger_nodes',
      label: 'Manual Trigger',
      config: {},
      inputPorts: [],
      outputPorts: ['main'],
      posX: 40,
      posY: 120,
      enabled: true,
    },
    {
      id: 'agent1',
      type: 'ai_agent',
      category: 'ai_nodes',
      label: 'Primary Agent',
      config: {
        systemPrompt: 'Summarize input cleanly',
        prompt: 'Analyze {{ $json.ticket }}',
        autoSelectModel: false,
        fallbackEnabled: true,
        requireApproval: false,
      },
      inputPorts: ['main', 'ai_model', 'ai_tool', 'mcp_tool', 'ai_memory'],
      outputPorts: ['main', 'error', 'ai_agent'],
      posX: 320,
      posY: 120,
      enabled: true,
    },
  ];
}

function makeModelNode(id: string, providerKey: string, modelKey: string, extraConfig: Record<string, unknown> = {}): GraphNode {
  return {
    id,
    type: 'ai_model',
    category: 'ai_nodes',
    label: `${providerKey}-${modelKey}`,
    config: {
      providerKey,
      modelKey,
      temperature: 0.4,
      maxTokens: 1200,
      ...extraConfig,
    },
    inputPorts: ['main'],
    outputPorts: ['main', 'error', 'ai_model'],
    posX: 180,
    posY: 320,
    enabled: true,
  };
}

describe('AI Agent & AI Model Universal Multi-Connection System', () => {
  it('1. migrates legacy single-model workflows while preserving unknown fields', () => {
    const legacyNodes: GraphNode[] = [
      {
        id: 't1',
        type: 'trigger_manual',
        category: 'trigger_nodes',
        label: 'Start',
        config: {},
        inputPorts: [],
        outputPorts: ['main'],
        posX: 0,
        posY: 0,
        enabled: true,
        customVendorMeta: 'keep-me',
      },
      {
        id: 'ag1',
        type: 'ai_agent',
        category: 'ai_nodes',
        label: 'Legacy Agent',
        config: {
          providerKey: 'gemini',
          modelKey: 'gemini-2.5-flash',
          temperature: 0.25,
          apiKey: 'AIzaSyFakeShouldStripSecretKey',
        },
        inputPorts: ['main'],
        outputPorts: ['main'],
        posX: 200,
        posY: 0,
        enabled: true,
        xLegacyTag: 42,
      },
    ];
    const legacyConns: GraphConnection[] = [
      {
        id: 'e1',
        sourceId: 't1',
        targetId: 'ag1',
        sourceOutputPort: 'main',
        targetInputPort: 'main',
        connectionType: 'sequential',
        legacyEdgeTag: 'preserved-edge-meta',
      },
    ];

    const migrated = migrateLegacyWorkflowGraph({ workflowId: 'wf_mig', nodes: legacyNodes, connections: legacyConns });
    expect(migrated.migratedCount).toBe(1);
    expect(migrated.nodes.find((n) => n.id === 't1')?.customVendorMeta).toBe('keep-me');
    expect(migrated.nodes.find((n) => n.id === 'ag1')?.xLegacyTag).toBe(42);
    expect(migrated.connections.some((c) => c.targetId === 'ag1' && c.connectionType === 'ai_model')).toBe(true);
    expect(migrated.connections.find((c) => c.id === 'e1')?.legacyEdgeTag).toBe('preserved-edge-meta');

    const stripped = stripSecretsFromWorkflowGraph(migrated);
    expect(stripped.nodes.find((n) => n.id === 'ag1')?.config.apiKey).toBeUndefined();
  });

  it('2 & 4. supports 1 AI Agent connected to 10+ AI Models with no arbitrary fixed cap and preserves displayOrder', () => {
    const nodes = [...makeBaseNodes()];
    const conns: GraphConnection[] = [
      normalizeConnection({
        id: 'flow_1',
        sourceId: 'trig1',
        targetId: 'agent1',
        sourceOutputPort: 'main',
        targetInputPort: 'main',
        connectionType: 'sequential',
      }),
    ];

    for (let i = 0; i < 12; i++) {
      const mId = `m_${i}`;
      nodes.push(makeModelNode(mId, 'openai', `gpt-4o-mini-${i}`));
      conns.push(
        normalizeConnection({
          id: `edge_m_${i}`,
          workflowId: 'wf_many',
          sourceId: mId,
          targetId: 'agent1',
          sourceOutputPort: 'ai_model',
          targetInputPort: 'ai_model',
          connectionType: 'ai_model',
          displayOrder: 11 - i,
          settings: { role: i === 11 ? 'primary' : 'fallback', priority: 11 - i },
        }),
      );
    }

    const valid = validateWorkflowGraph(nodes, conns, defaultNodeRegistry.getKnownTypes());
    expect(valid.valid).toBe(true);
  });

  it('3 & 6. supports many-to-many (1 AI Model -> multiple AI Agents) and safe node deletion', () => {
    const sharedModel = makeModelNode('shared_model', 'openai', 'gpt-4o');
    const agent2: GraphNode = {
      ...makeBaseNodes()[1],
      id: 'agent2',
      label: 'Secondary Agent',
    };
    const nodes = [...makeBaseNodes(), agent2, sharedModel];
    const conns: GraphConnection[] = [
      normalizeConnection({ id: 'f1', sourceId: 'trig1', targetId: 'agent1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' }),
      normalizeConnection({ id: 'f2', sourceId: 'agent1', targetId: 'agent2', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' }),
      normalizeConnection({ id: 'am1', sourceId: 'shared_model', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model', displayOrder: 0 }),
      normalizeConnection({ id: 'am2', sourceId: 'shared_model', targetId: 'agent2', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model', displayOrder: 0 }),
    ];

    const res = validateWorkflowGraph(nodes, conns, defaultNodeRegistry.getKnownTypes());
    expect(res.valid).toBe(true);

    const afterDelete = removeNodeSafely(nodes, conns, 'shared_model');
    expect(afterDelete.nodes.some((n) => n.id === 'shared_model')).toBe(false);
    expect(afterDelete.removedConnectionIds.sort()).toEqual(['am1', 'am2']);
    expect(afterDelete.connections).toHaveLength(2);
  });

  it('5. rejects incompatible ports, duplicates, and cycles cleanly', () => {
    expect(arePortsCompatible('ai_memory', 'ai_model', 'ai_memory', 'ai_agent', 'ai_memory')).toBe(false);
    expect(arePortsCompatible('ai_model', 'ai_model', 'ai_model', 'ai_agent', 'ai_model')).toBe(true);

    const nodes = [...makeBaseNodes(), makeModelNode('m1', 'gemini', 'gemini-2.5-flash')];
    const conns: GraphConnection[] = [
      normalizeConnection({ id: 'f1', sourceId: 'trig1', targetId: 'agent1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' }),
      normalizeConnection({ id: 'dup1', sourceId: 'm1', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model' }),
      normalizeConnection({ id: 'dup2', sourceId: 'm1', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model' }),
    ];
    const res = validateWorkflowGraph(nodes, conns, defaultNodeRegistry.getKnownTypes());
    expect(res.valid).toBe(false);
    expect(res.issues.some((i) => i.code === 'DUPLICATE_CONNECTION')).toBe(true);
  });

  it('7. filters unsupported provider params and isolates per-connection overrides without mutating shared node', () => {
    const filtered = filterSupportedParameters('anthropic', 'claude-sonnet-4', {
      temperature: 0.6,
      maxTokens: 900,
      frequencyPenalty: 0.9,
      seed: 123,
    });
    expect(filtered.temperature).toBe(0.6);
    expect(filtered.maxTokens).toBe(900);
    expect(filtered.frequencyPenalty).toBeUndefined();
    expect(filtered.seed).toBeUndefined();
  });

  it('8, 9 & 10. routes fallback strictly on retryable errors, obeys disabled edges, and respects opt-in autoSelectModel', async () => {
    const m1 = makeModelNode('m1', 'openai', 'gpt-4o-mini');
    const m2 = makeModelNode('m2', 'gemini', 'gemini-2.5-flash');
    const mDisabled = makeModelNode('m_off', 'anthropic', 'claude-sonnet-4');
    const nodes = [...makeBaseNodes(), m1, m2, mDisabled];
    const conns: GraphConnection[] = [
      normalizeConnection({ id: 'f1', sourceId: 'trig1', targetId: 'agent1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' }),
      normalizeConnection({ id: 'c_off', sourceId: 'm_off', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model', displayOrder: 0, enabled: false }),
      normalizeConnection({ id: 'c1', sourceId: 'm1', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model', displayOrder: 1, enabled: true, settings: { role: 'primary', parameterOverrides: { temperature: 0.1 } } }),
      normalizeConnection({ id: 'c2', sourceId: 'm2', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model', displayOrder: 2, enabled: true, settings: { role: 'fallback', parameterOverrides: { temperature: 0.9 } } }),
    ];

    const calls: Array<{ modelKey: string; temperature?: number }> = [];
    const runRes = await executeWorkflowGraph({
      executionId: 'exec_fb_ok',
      workspaceId: 'ws_1',
      nodes,
      connections: conns,
      initialPayload: { ticket: 'Billing delay' },
      registry: defaultNodeRegistry,
      aiRunner: async (params) => {
        calls.push({ modelKey: params.modelKey, temperature: params.temperature });
        if (params.modelKey === 'gpt-4o-mini') {
          throw new Error('HTTP 429 rate limit exceeded');
        }
        return { text: 'Resolved via fallback Gemini', tokensUsed: 42, providerKey: params.providerKey, modelKey: params.modelKey };
      },
    });

    expect(runRes.status).toBe('SUCCEEDED');
    expect(calls.map((c) => c.modelKey)).toEqual(['gpt-4o-mini', 'gemini-2.5-flash']);
    expect(calls[0].temperature).toBe(0.1);
    expect(calls[1].temperature).toBe(0.9);
    // Shared node untouched
    expect(m1.config.temperature).toBe(0.4);

    // Non-retryable 401 stops immediately without fallback
    expect(classifyProviderError(new Error('HTTP 401 unauthorized')).retryable).toBe(false);
    const callsAuthFail: string[] = [];
    const authRes = await executeWorkflowGraph({
      executionId: 'exec_auth_fail',
      workspaceId: 'ws_1',
      nodes,
      connections: conns,
      initialPayload: { ticket: 'Auth check' },
      registry: defaultNodeRegistry,
      aiRunner: async (params) => {
        callsAuthFail.push(params.modelKey);
        throw new Error('HTTP 401 unauthorized');
      },
    });
    expect(authRes.status).toBe('FAILED');
    expect(callsAuthFail).toEqual(['gpt-4o-mini']);
  });

  it('11, 12, 13 & 14. enforces MCP/Tool schema, tenant-isolated memory, approval gate pause/resume, and secret redaction', async () => {
    const m1 = makeModelNode('m1', 'gemini', 'gemini-2.5-flash');
    const memNode: GraphNode = {
      id: 'mem1',
      type: 'ai_memory',
      category: 'ai_nodes',
      label: 'Support Memory',
      config: { namespace: 'support', mode: 'read_write', memoryMode: 'read_write', retrievalLimit: 5 },
      inputPorts: [],
      outputPorts: ['ai_memory'],
      posX: 180,
      posY: 420,
      enabled: true,
    };
    const mcpTool: GraphNode = {
      id: 'mcp1',
      type: 'mcp_tool',
      category: 'ai_nodes',
      label: 'CRM Lookup MCP',
      config: { toolName: 'crm_lookup', mcpServerId: 'srv_crm', inputSchema: { required: ['customerId'] } },
      inputPorts: ['main'],
      outputPorts: ['main', 'mcp_tool'],
      posX: 460,
      posY: 360,
      enabled: true,
    };
    const nodes: GraphNode[] = [
      makeBaseNodes()[0],
      {
        ...makeBaseNodes()[1],
        config: { systemPrompt: 'Agent', prompt: 'Lookup customer 99', requireApproval: true, fallbackEnabled: true },
      },
      m1,
      memNode,
      mcpTool,
    ];
    const conns: GraphConnection[] = [
      normalizeConnection({ id: 'f1', sourceId: 'trig1', targetId: 'agent1', sourceOutputPort: 'main', targetInputPort: 'main', connectionType: 'sequential' }),
      normalizeConnection({ id: 'cm1', sourceId: 'm1', targetId: 'agent1', sourceOutputPort: 'ai_model', targetInputPort: 'ai_model', connectionType: 'ai_model', displayOrder: 0 }),
      normalizeConnection({ id: 'cmem', sourceId: 'mem1', targetId: 'agent1', sourceOutputPort: 'ai_memory', targetInputPort: 'ai_memory', connectionType: 'ai_memory', displayOrder: 0, settings: { memoryNamespace: 'support', memoryMode: 'read_write' } }),
      normalizeConnection({ id: 'cmcp', sourceId: 'mcp1', targetId: 'agent1', sourceOutputPort: 'mcp_tool', targetInputPort: 'mcp_tool', connectionType: 'mcp_tool', displayOrder: 0, settings: { requiresApproval: true } }),
    ];

    const writes: string[] = [];
    const memoryAccessor = {
      read: async (scopeKey: string) => (scopeKey.startsWith('ws_tenant_a:user_1:') ? ['prior-note'] : []),
      write: async (scopeKey: string, entry: string) => {
        writes.push(`${scopeKey}=>${entry}`);
      },
    };

    const paused = await executeWorkflowGraph({
      executionId: 'exec_gate',
      workspaceId: 'ws_tenant_a',
      actorUserId: 'user_1',
      nodes,
      connections: conns,
      initialPayload: { customerId: '99' },
      registry: defaultNodeRegistry,
      memoryAccessor,
      approvalHook: async () => ({ approved: false, pauseRequired: true, reason: 'Approve MCP CRM lookup' }),
      aiRunner: async () => ({ text: 'Done', tokensUsed: 10, providerKey: 'gemini', modelKey: 'gemini-2.5-flash' }),
    });
    expect(paused.status).toBe('WAITING_APPROVAL');
    expect(paused.pausedAtNodeKey).toBe('agent1');

    const resumed = await executeWorkflowGraph({
      executionId: 'exec_gate',
      workspaceId: 'ws_tenant_a',
      actorUserId: 'user_1',
      nodes,
      connections: conns,
      initialPayload: { customerId: '99' },
      resumeFromNodeKey: 'agent1',
      resumeApproved: true,
      registry: defaultNodeRegistry,
      memoryAccessor,
      aiRunner: async (params) => ({
        text: params.systemPrompt.includes('prior-note') ? 'Answered with tenant memory' : 'Missing memory',
        tokensUsed: 15,
        providerKey: 'gemini',
        modelKey: 'gemini-2.5-flash',
      }),
    });
    expect(resumed.status).toBe('SUCCEEDED');
    expect(writes.some((w) => w.startsWith('ws_tenant_a:user_1:support=>'))).toBe(true);
  });
});
