import { describe, it, expect, beforeEach } from 'vitest';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { executeWorkflowGraph } from '@lwflow/execution-engine';
import type { GraphConnection, GraphNode } from '@lwflow/workflow-schema';
import { DataStoreService } from '../apps/api/src/database/store.service';
import { CredentialsService } from '../apps/api/src/modules/credentials/credentials.service';
import { WorkflowsService } from '../apps/api/src/modules/workflows/workflows.service';
import { AiService } from '../apps/api/src/modules/ai/ai.service';

describe('Visual Workflow Canvas, Build with AI Studio & Port-Aware Graph APIs', () => {
  let store: DataStoreService;
  let credentials: CredentialsService;
  let workflows: WorkflowsService;
  let ai: AiService;

  const wsId = 'ws_canvas_test';
  const userId = 'usr_canvas_test';

  beforeEach(() => {
    store = new DataStoreService();
    credentials = new CredentialsService(store);
    workflows = new WorkflowsService(store);
    ai = new AiService(store, credentials, workflows);
  });

  it('1. generates multi-connection typed graphs when prompt includes AI agent + memory + approval', async () => {
    const generated = await ai.generateWorkflow({
      workspaceId: wsId,
      actorUserId: userId,
      prompt: 'When webhook triggers, run an AI agent with memory and Slack approval',
      providerKey: 'gemini',
      saveAsDraft: false,
    });

    expect(generated.preview.nodes.some((n) => n.type === 'ai_agent')).toBe(true);
    expect(generated.preview.nodes.some((n) => n.type === 'ai_model')).toBe(true);
    expect(generated.preview.nodes.some((n) => n.type === 'ai_memory')).toBe(true);
    expect(
      generated.preview.connections.some(
        (c) => c.connectionType === 'ai_model' && c.targetInputPort === 'ai_model',
      ),
    ).toBe(true);
    expect(
      generated.preview.connections.some(
        (c) => c.connectionType === 'ai_memory' && c.targetInputPort === 'ai_memory',
      ),
    ).toBe(true);
  });

  it('2. editWorkflow previewOnly returns structured diff without mutating saved workflow', async () => {
    const wf = await workflows.createWorkflow({
      workspaceId: wsId,
      actorUserId: userId,
      name: 'Support Pipeline',
      nodes: [
        {
          id: 't1',
          type: 'trigger_manual',
          category: 'trigger_nodes',
          label: 'Trigger',
          config: {},
          inputPorts: [],
          outputPorts: ['main'],
          posX: 80,
          posY: 120,
          enabled: true,
        },
        {
          id: 'h1',
          type: 'action_http',
          category: 'action_nodes',
          label: 'Call API',
          config: { method: 'GET', url: 'https://api.example.com/status' },
          inputPorts: ['main'],
          outputPorts: ['main', 'error'],
          posX: 320,
          posY: 120,
          enabled: true,
        },
      ],
      connections: [
        {
          id: 'c1',
          sourceId: 't1',
          targetId: 'h1',
          sourceOutputPort: 'main',
          targetInputPort: 'main',
          connectionType: 'sequential',
        },
      ],
    });

    const preview = await ai.editWorkflow({
      workspaceId: wsId,
      actorUserId: userId,
      workflowId: wf.id,
      instruction: 'Add Slack notification and error handler',
      previewOnly: true,
      providerKey: 'gemini',
      nodes: wf.activeVersion?.nodes ?? [],
      connections: wf.activeVersion?.connections ?? [],
    });

    expect(preview.persisted).toBe(false);
    expect(preview.requiresApproval).toBe(true);
    expect(preview.diff.addedNodes.length).toBeGreaterThan(0);

    // Verify stored workflow on server was NOT mutated by previewOnly call
    const reloaded = workflows.getWorkflow(wsId, wf.id);
    expect(reloaded.activeVersion?.nodes).toHaveLength(2);
  });

  it('3. explainWorkflow and optimizeWorkflow summarize graph and identify resilience improvements', async () => {
    const nodes: GraphNode[] = [
      {
        id: 't1',
        type: 'trigger_manual',
        category: 'trigger_nodes',
        label: 'Start',
        config: {},
        inputPorts: [],
        outputPorts: ['main'],
        posX: 40,
        posY: 80,
        enabled: true,
      },
      {
        id: 'http1',
        type: 'action_http',
        category: 'action_nodes',
        label: 'CRM Lookup',
        config: { url: 'https://api.example.com/crm' },
        inputPorts: ['main'],
        outputPorts: ['main', 'error'],
        posX: 280,
        posY: 80,
        enabled: true,
      },
    ];
    const conns: GraphConnection[] = [
      {
        id: 'e1',
        sourceId: 't1',
        targetId: 'http1',
        sourceOutputPort: 'main',
        targetInputPort: 'main',
        connectionType: 'sequential',
      },
    ];

    const explained = await ai.explainWorkflow({
      workspaceId: wsId,
      nodes,
      connections: conns,
      providerKey: 'gemini',
    });
    expect(explained.stepByStep.length).toBe(2);
    expect(explained.risks.length).toBeGreaterThan(0);

    const optimized = await ai.optimizeWorkflow({
      workspaceId: wsId,
      workflowName: 'CRM Sync',
      nodes,
      connections: conns,
    });
    expect(optimized.recommendations.length).toBeGreaterThan(0);
    expect(optimized.recommendations.some((s) => s.title.toLowerCase().includes('error'))).toBe(true);
  });

  it('4. exports secret-stripped schemaVersion 2 JSON and imports legacy/v2 drafts cleanly', async () => {
    const created = await workflows.createWorkflow({
      workspaceId: wsId,
      actorUserId: userId,
      name: 'Secret Bearing Flow',
      nodes: [
        {
          id: 't1',
          type: 'trigger_manual',
          category: 'trigger_nodes',
          label: 'Trigger',
          config: { apiKey: 'sk-should-be-stripped-on-export', safeFlag: true },
          inputPorts: [],
          outputPorts: ['main'],
          posX: 80,
          posY: 120,
          enabled: true,
        },
      ],
      connections: [],
    });

    const exported = workflows.exportWorkflow(wsId, created.id);
    expect(exported.schemaVersion).toBe(2);
    expect(JSON.stringify(exported)).not.toContain('sk-should-be-stripped-on-export');
    expect(exported.workflow.nodes[0].config.safeFlag).toBe(true);

    const imported = await workflows.importWorkflow({
      workspaceId: wsId,
      actorUserId: userId,
      payload: { schemaVersion: exported.schemaVersion, ...exported.workflow },
    });
    expect(imported.workflow.status).toBe('draft');
    expect(imported.workflow.name).toContain('Imported');
    expect(imported.workflow.activeVersion?.nodes).toHaveLength(1);
  });

  it('5. execution engine stamps ISO startedAt and finishedAt timestamps on every step', async () => {
    const nodes: GraphNode[] = [
      {
        id: 't1',
        type: 'trigger_manual',
        category: 'trigger_nodes',
        label: 'Start',
        config: {},
        inputPorts: [],
        outputPorts: ['main'],
        posX: 40,
        posY: 80,
        enabled: true,
      },
      {
        id: 'tr1',
        type: 'data_transform',
        category: 'data_nodes',
        label: 'Transform',
        config: { mapping: { ok: true } },
        inputPorts: ['main'],
        outputPorts: ['main'],
        posX: 280,
        posY: 80,
        enabled: true,
      },
    ];
    const conns: GraphConnection[] = [
      {
        id: 'e1',
        sourceId: 't1',
        targetId: 'tr1',
        sourceOutputPort: 'main',
        targetInputPort: 'main',
        connectionType: 'sequential',
      },
    ];

    const exec = await executeWorkflowGraph({
      executionId: 'exec_ts_1',
      workspaceId: wsId,
      nodes,
      connections: conns,
      initialPayload: { hello: 'world' },
      registry: defaultNodeRegistry,
    });

    expect(exec.status).toBe('SUCCEEDED');
    expect(exec.steps).toHaveLength(2);
    for (const step of exec.steps) {
      expect(typeof step.startedAt).toBe('string');
      expect(typeof step.finishedAt).toBe('string');
      expect(Date.parse(step.startedAt!)).not.toBeNaN();
      expect(Date.parse(step.finishedAt!)).not.toBeNaN();
    }
  });
});
