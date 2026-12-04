import type {
  WorkflowConnectionSettings,
  WorkflowConnectionType,
  WorkflowPortType,
} from '@lwflow/shared-types';

export interface GraphNode {
  id: string;
  type: string;
  version?: string;
  category: string;
  label: string;
  config: Record<string, unknown>;
  inputPorts: string[];
  outputPorts: string[];
  posX: number;
  posY: number;
  credentialId?: string | null;
  enabled: boolean;
  executionSettings?: {
    timeoutMs?: number;
    maxRetries?: number;
    continueOnFail?: boolean;
  };
  [extraKey: string]: unknown;
}

export interface GraphConnection {
  id: string;
  workflowId?: string;
  sourceId: string;
  targetId: string;
  sourceOutputPort: string;
  targetInputPort: string;
  sourcePortId?: string;
  targetPortId?: string;
  connectionType: WorkflowConnectionType;
  displayOrder?: number;
  enabled?: boolean;
  settings?: WorkflowConnectionSettings;
  dataMapping?: Record<string, string>;
  createdAt?: string;
  updatedAt?: string;
  [extraKey: string]: unknown;
}

export interface GraphValidationIssue {
  nodeId: string | null;
  connectionId?: string;
  code: string;
  message: string;
  severity: 'error' | 'warning';
}

export interface GraphValidationResult {
  valid: boolean;
  issues: GraphValidationIssue[];
}

export const AI_RESOURCE_PORT_NAMES = new Set([
  'ai_model',
  'ai_agent',
  'ai_tool',
  'mcp_tool',
  'ai_memory',
  'memory',
  'ai_knowledge',
]);

export const AI_RESOURCE_CONNECTION_TYPES = new Set<WorkflowConnectionType>([
  'ai_model',
  'ai_agent',
  'ai_tool',
  'mcp_tool',
  'ai_memory',
  'memory',
  'ai_knowledge',
]);

export const PORT_COMPATIBILITY_RULES: Record<WorkflowPortType, WorkflowPortType[]> = {
  TRIGGER: ['MAIN', 'INPUT', 'AI_AGENT'],
  MAIN: ['MAIN', 'INPUT', 'AI_AGENT'],
  OUTPUT: ['MAIN', 'INPUT'],
  INPUT: ['OUTPUT', 'MAIN'],
  AI_MODEL: ['AI_AGENT', 'AI_MODEL'],
  AI_AGENT: ['AI_MODEL', 'MAIN', 'OUTPUT'],
  AI_TOOL: ['AI_AGENT'],
  MCP_TOOL: ['AI_AGENT', 'AI_TOOL'],
  MEMORY: ['AI_AGENT'],
};

export function inferPortType(portName: string, nodeType?: string): WorkflowPortType {
  const clean = portName.trim().toLowerCase();
  if (clean === 'ai_model') return 'AI_MODEL';
  if (clean === 'ai_agent') return 'AI_AGENT';
  if (clean === 'mcp_tool') return 'MCP_TOOL';
  if (clean === 'ai_tool') return 'AI_TOOL';
  if (clean === 'ai_memory' || clean === 'memory' || clean === 'ai_knowledge') return 'MEMORY';
  if (clean === 'trigger' || (clean === 'main' && nodeType?.startsWith('trigger_'))) return 'TRIGGER';
  if (clean === 'input') return 'INPUT';
  if (clean === 'output') return 'OUTPUT';
  return 'MAIN';
}

export function normalizePortAlias(portName: string): string {
  const clean = portName.trim().toLowerCase();
  if (clean === 'memory') return 'ai_memory';
  if (clean === 'input' || clean === 'output') return 'main';
  return clean || 'main';
}

export function arePortsCompatible(
  sourcePortName: string,
  targetPortName: string,
  sourceNodeType?: string,
  targetNodeType?: string,
  connectionType?: WorkflowConnectionType,
): boolean {
  const srcType = inferPortType(sourcePortName, sourceNodeType);
  const dstType = inferPortType(targetPortName, targetNodeType);

  if (
    srcType === 'AI_MODEL' &&
    dstType === 'AI_MODEL' &&
    sourceNodeType === 'ai_model' &&
    targetNodeType === 'ai_agent'
  ) {
    return true;
  }
  if (srcType === 'AI_MODEL' && targetNodeType === 'ai_agent' && dstType === 'AI_AGENT') {
    return true;
  }
  if (srcType === 'AI_TOOL' && dstType === 'AI_TOOL' && targetNodeType === 'ai_agent') {
    return true;
  }
  if (
    (srcType === 'MCP_TOOL' || srcType === 'AI_TOOL') &&
    (dstType === 'MCP_TOOL' || dstType === 'AI_TOOL') &&
    targetNodeType === 'ai_agent'
  ) {
    return true;
  }
  if (srcType === 'MEMORY' && dstType === 'MEMORY' && targetNodeType === 'ai_agent') {
    return true;
  }

  // Generic compatibility rules from typed matrix
  if (srcType === 'MAIN' || srcType === 'TRIGGER' || srcType === 'OUTPUT') {
    const allowedTargets = PORT_COMPATIBILITY_RULES[srcType];
    if (allowedTargets.includes(dstType)) {
      return !connectionType || !AI_RESOURCE_CONNECTION_TYPES.has(connectionType);
    }
    return false;
  }

  return PORT_COMPATIBILITY_RULES[srcType].includes(dstType);
}

export function isTriggerNodeType(nodeType: string): boolean {
  return nodeType.startsWith('trigger_');
}

export function isResourceConnection(conn: GraphConnection): boolean {
  return (
    AI_RESOURCE_CONNECTION_TYPES.has(conn.connectionType) ||
    AI_RESOURCE_PORT_NAMES.has(normalizePortAlias(conn.sourceOutputPort)) ||
    AI_RESOURCE_PORT_NAMES.has(normalizePortAlias(conn.targetInputPort))
  );
}

export function normalizeConnection(
  conn: GraphConnection,
  workflowId?: string,
  index = 0,
): GraphConnection {
  const nowIso = new Date().toISOString();
  const sourceOutputPort = conn.sourcePortId || conn.sourceOutputPort || 'main';
  const targetInputPort = conn.targetPortId || conn.targetInputPort || 'main';
  return {
    ...conn,
    workflowId: conn.workflowId ?? workflowId,
    sourceOutputPort,
    targetInputPort,
    sourcePortId: conn.sourcePortId ?? sourceOutputPort,
    targetPortId: conn.targetPortId ?? targetInputPort,
    displayOrder: conn.displayOrder ?? index,
    enabled: conn.enabled ?? true,
    settings: conn.settings ?? {},
    dataMapping: conn.dataMapping ?? {},
    createdAt: conn.createdAt ?? nowIso,
    updatedAt: conn.updatedAt ?? nowIso,
  };
}

export function removeNodeSafely(
  nodes: GraphNode[],
  connections: GraphConnection[],
  nodeId: string,
): { nodes: GraphNode[]; connections: GraphConnection[]; removedConnectionIds: string[] } {
  const removedConnectionIds = connections
    .filter((c) => c.sourceId === nodeId || c.targetId === nodeId)
    .map((c) => c.id);
  return {
    nodes: nodes.filter((n) => n.id !== nodeId),
    connections: connections.filter((c) => c.sourceId !== nodeId && c.targetId !== nodeId),
    removedConnectionIds,
  };
}

export function migrateLegacyWorkflowGraph(input: {
  workflowId?: string;
  nodes: GraphNode[];
  connections: GraphConnection[];
}): {
  nodes: GraphNode[];
  connections: GraphConnection[];
  migratedCount: number;
} {
  const nodes: GraphNode[] = input.nodes.map((n) => ({
    ...n,
    config: { ...(n.config ?? {}) },
    inputPorts: [...(n.inputPorts ?? ['main'])],
    outputPorts: [...(n.outputPorts ?? ['main'])],
  }));
  const connections: GraphConnection[] = input.connections.map((c, idx) =>
    normalizeConnection(c, input.workflowId, idx),
  );
  let migratedCount = 0;

  for (const agentNode of nodes) {
    if (agentNode.type !== 'ai_agent') continue;
    if (!agentNode.inputPorts.includes('ai_model')) agentNode.inputPorts.push('ai_model');
    if (!agentNode.inputPorts.includes('ai_tool')) agentNode.inputPorts.push('ai_tool');
    if (!agentNode.inputPorts.includes('mcp_tool')) agentNode.inputPorts.push('mcp_tool');
    if (!agentNode.inputPorts.includes('ai_memory')) agentNode.inputPorts.push('ai_memory');

    const alreadyHasModelEdge = connections.some(
      (c) =>
        c.targetId === agentNode.id &&
        (c.connectionType === 'ai_model' ||
          normalizePortAlias(c.targetInputPort) === 'ai_model'),
    );
    if (alreadyHasModelEdge) continue;

    const legacyModelNodeId =
      typeof agentNode.config.modelId === 'string' && agentNode.config.modelId.trim()
        ? agentNode.config.modelId.trim()
        : typeof agentNode.config.legacyModelNodeId === 'string' &&
            agentNode.config.legacyModelNodeId.trim()
          ? agentNode.config.legacyModelNodeId.trim()
          : '';
    const legacyProvider =
      typeof agentNode.config.providerKey === 'string' && agentNode.config.providerKey.trim()
        ? agentNode.config.providerKey.trim()
        : '';
    const legacyModelKey =
      typeof agentNode.config.modelKey === 'string' && agentNode.config.modelKey.trim()
        ? agentNode.config.modelKey.trim()
        : '';

    if (legacyModelNodeId) {
      const targetModelNode = nodes.find(
        (n) => n.id === legacyModelNodeId && n.type === 'ai_model',
      );
      if (targetModelNode) {
        if (!targetModelNode.outputPorts.includes('ai_model')) {
          targetModelNode.outputPorts.push('ai_model');
        }
        connections.push(
          normalizeConnection(
            {
              id: `mig_edge_${agentNode.id}_${targetModelNode.id}`,
              workflowId: input.workflowId,
              sourceId: targetModelNode.id,
              targetId: agentNode.id,
              sourceOutputPort: 'ai_model',
              targetInputPort: 'ai_model',
              connectionType: 'ai_model',
              displayOrder: 0,
              enabled: true,
              settings: { role: 'primary', priority: 0 },
            },
            input.workflowId,
            connections.length,
          ),
        );
        migratedCount += 1;
        continue;
      }
    }

    if (legacyProvider || legacyModelKey) {
      const generatedModelId = `mig_model_${agentNode.id}`;
      if (!nodes.some((n) => n.id === generatedModelId)) {
        nodes.push({
          id: generatedModelId,
          type: 'ai_model',
          category: 'ai_nodes',
          label: `${legacyProvider || 'gemini'} (${legacyModelKey || 'gemini-2.5-flash'})`,
          config: {
            providerKey: legacyProvider || 'gemini',
            modelKey: legacyModelKey || 'gemini-2.5-flash',
            temperature:
              typeof agentNode.config.temperature === 'number'
                ? agentNode.config.temperature
                : 0.3,
          },
          inputPorts: ['main'],
          outputPorts: ['main', 'error', 'ai_model'],
          posX: Math.max(40, agentNode.posX - 180),
          posY: agentNode.posY + 140,
          credentialId: agentNode.credentialId ?? null,
          enabled: true,
        });
      }
      connections.push(
        normalizeConnection(
          {
            id: `mig_edge_${agentNode.id}_${generatedModelId}`,
            workflowId: input.workflowId,
            sourceId: generatedModelId,
            targetId: agentNode.id,
            sourceOutputPort: 'ai_model',
            targetInputPort: 'ai_model',
            connectionType: 'ai_model',
            displayOrder: 0,
            enabled: true,
            settings: { role: 'primary', priority: 0 },
          },
          input.workflowId,
          connections.length,
        ),
      );
      migratedCount += 1;
    }
  }

  return { nodes, connections, migratedCount };
}

const SECRET_KEY_PATTERN =
  /^(api[-_]?key|raw[-_]?secret|secret[-_]?key|access[-_]?token|refresh[-_]?token|private[-_]?key|password|authorization|bearer[-_]?token|client[-_]?secret)$/i;

export function stripSecretsFromValue(value: unknown): unknown {
  if (Array.isArray(value)) {
    return value.map((item) => stripSecretsFromValue(item));
  }
  if (value && typeof value === 'object') {
    const out: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(value as Record<string, unknown>)) {
      if (SECRET_KEY_PATTERN.test(k)) {
        continue;
      }
      out[k] = stripSecretsFromValue(v);
    }
    return out;
  }
  return value;
}

export function stripSecretsFromWorkflowGraph<
  T extends { nodes: GraphNode[]; connections: GraphConnection[] },
>(graph: T): T {
  return {
    ...graph,
    nodes: graph.nodes.map((n) => ({
      ...n,
      config: stripSecretsFromValue(n.config ?? {}) as Record<string, unknown>,
    })),
    connections: graph.connections.map((c) => ({
      ...c,
      settings: stripSecretsFromValue(c.settings ?? {}) as WorkflowConnectionSettings,
    })),
  };
}

export function validateWorkflowGraph(
  nodes: GraphNode[],
  connections: GraphConnection[],
  knownNodeTypes?: Set<string>,
  requiresCredentialTypes?: Set<string>,
): GraphValidationResult {
  const issues: GraphValidationIssue[] = [];

  if (nodes.length === 0) {
    issues.push({
      nodeId: null,
      code: 'EMPTY_GRAPH',
      message: 'Workflow must contain at least one node.',
      severity: 'error',
    });
    return { valid: false, issues };
  }

  const nodeMap = new Map<string, GraphNode>();
  for (const node of nodes) {
    if (nodeMap.has(node.id)) {
      issues.push({
        nodeId: node.id,
        code: 'DUPLICATE_NODE_ID',
        message: `Duplicate node ID "${node.id}".`,
        severity: 'error',
      });
    }
    nodeMap.set(node.id, node);

    if (!node.label.trim()) {
      issues.push({
        nodeId: node.id,
        code: 'BLANK_LABEL',
        message: `Node "${node.id}" must have a non-empty label.`,
        severity: 'error',
      });
    }

    if (knownNodeTypes && !knownNodeTypes.has(node.type)) {
      issues.push({
        nodeId: node.id,
        code: 'UNSUPPORTED_NODE_TYPE',
        message: `Node type "${node.type}" is not registered in the backend Node Registry.`,
        severity: 'error',
      });
    }

    if (requiresCredentialTypes?.has(node.type) && !node.credentialId) {
      issues.push({
        nodeId: node.id,
        code: 'MISSING_CREDENTIAL',
        message: `Node "${node.label}" requires an attached workspace credential.`,
        severity: 'warning',
      });
    }
  }

  const triggers = nodes.filter((n) => n.enabled && isTriggerNodeType(n.type));
  if (triggers.length === 0) {
    issues.push({
      nodeId: null,
      code: 'MISSING_TRIGGER',
      message: 'Workflow needs at least one enabled Trigger node.',
      severity: 'error',
    });
  }

  const adjacency = new Map<string, string[]>();
  const connectedNodeIds = new Set<string>();
  const seenEdgeSignatures = new Set<string>();

  for (const rawConn of connections) {
    const conn = normalizeConnection(rawConn);
    const src = nodeMap.get(conn.sourceId);
    const dst = nodeMap.get(conn.targetId);

    if (!src || !dst) {
      issues.push({
        nodeId: null,
        connectionId: conn.id,
        code: 'BROKEN_CONNECTION',
        message: `Connection "${conn.id}" references a missing source or target node.`,
        severity: 'error',
      });
      continue;
    }

    if (conn.sourceId === conn.targetId && conn.connectionType !== 'loop') {
      issues.push({
        nodeId: conn.sourceId,
        connectionId: conn.id,
        code: 'SELF_LOOP',
        message: `Self-loop connection detected on node "${src.label}".`,
        severity: 'error',
      });
    }

    const srcNormalizedPorts = src.outputPorts.map(normalizePortAlias);
    const dstNormalizedPorts = dst.inputPorts.map(normalizePortAlias);
    const srcPortNorm = normalizePortAlias(conn.sourceOutputPort);
    const dstPortNorm = normalizePortAlias(conn.targetInputPort);

    if (src.outputPorts.length > 0 && !srcNormalizedPorts.includes(srcPortNorm)) {
      issues.push({
        nodeId: src.id,
        connectionId: conn.id,
        code: 'INVALID_SOURCE_PORT',
        message: `Output port "${conn.sourceOutputPort}" does not exist on node "${src.label}".`,
        severity: 'error',
      });
    }

    if (dst.inputPorts.length > 0 && !dstNormalizedPorts.includes(dstPortNorm)) {
      issues.push({
        nodeId: dst.id,
        connectionId: conn.id,
        code: 'INVALID_TARGET_PORT',
        message: `Input port "${conn.targetInputPort}" does not exist on node "${dst.label}".`,
        severity: 'error',
      });
    }

    if (
      !arePortsCompatible(
        conn.sourceOutputPort,
        conn.targetInputPort,
        src.type,
        dst.type,
        conn.connectionType,
      )
    ) {
      issues.push({
        nodeId: src.id,
        connectionId: conn.id,
        code: 'INCOMPATIBLE_PORTS',
        message: `Port "${conn.sourceOutputPort}" on "${src.label}" is incompatible with port "${conn.targetInputPort}" on "${dst.label}".`,
        severity: 'error',
      });
    }

    const sig = `${conn.sourceId}:${srcPortNorm}->${conn.targetId}:${dstPortNorm}:${conn.connectionType}`;
    if (seenEdgeSignatures.has(sig)) {
      issues.push({
        nodeId: src.id,
        connectionId: conn.id,
        code: 'DUPLICATE_CONNECTION',
        message: `Duplicate connection between "${src.label}" (${conn.sourceOutputPort}) and "${dst.label}" (${conn.targetInputPort}).`,
        severity: 'error',
      });
    } else {
      seenEdgeSignatures.add(sig);
    }

    if (conn.connectionType !== 'loop') {
      const list = adjacency.get(conn.sourceId) ?? [];
      list.push(conn.targetId);
      adjacency.set(conn.sourceId, list);
    }

    connectedNodeIds.add(conn.sourceId);
    connectedNodeIds.add(conn.targetId);
  }

  // Unreachable / orphan warning
  if (nodes.length > 1) {
    for (const node of nodes) {
      if (!connectedNodeIds.has(node.id)) {
        issues.push({
          nodeId: node.id,
          code: 'ORPHAN_NODE',
          message: `Node "${node.label}" is disconnected from the execution graph.`,
          severity: 'warning',
        });
      }
    }
  }

  // DFS cycle detection across non-loop edges
  const state = new Map<string, 'visiting' | 'visited'>();
  let cycleFound = false;
  const dfs = (id: string): void => {
    if (cycleFound) return;
    const cur = state.get(id);
    if (cur === 'visiting') {
      cycleFound = true;
      return;
    }
    if (cur === 'visited') return;
    state.set(id, 'visiting');
    for (const next of adjacency.get(id) ?? []) {
      dfs(next);
    }
    state.set(id, 'visited');
  };

  for (const node of nodes) {
    if (!state.has(node.id)) dfs(node.id);
  }

  if (cycleFound) {
    issues.push({
      nodeId: null,
      code: 'CYCLE_DETECTED',
      message: 'Workflow contains a cycle on non-loop edges; use explicit loop connections.',
      severity: 'error',
    });
  }

  return {
    valid: issues.every((i) => i.severity !== 'error'),
    issues,
  };
}

export function topologicalSort(nodes: GraphNode[], connections: GraphConnection[]): GraphNode[] {
  const nodeMap = new Map(nodes.map((n) => [n.id, n]));
  const inDegree = new Map<string, number>();
  const outgoing = new Map<string, string[]>();

  for (const node of nodes) inDegree.set(node.id, 0);
  for (const conn of connections) {
    if (
      conn.connectionType === 'loop' ||
      !nodeMap.has(conn.sourceId) ||
      !nodeMap.has(conn.targetId) ||
      conn.sourceId === conn.targetId
    ) {
      continue;
    }
    const list = outgoing.get(conn.sourceId) ?? [];
    list.push(conn.targetId);
    outgoing.set(conn.sourceId, list);
    inDegree.set(conn.targetId, (inDegree.get(conn.targetId) ?? 0) + 1);
  }

  const queue = nodes
    .filter((n) => (inDegree.get(n.id) ?? 0) === 0)
    .sort((a, b) => Number(isTriggerNodeType(b.type)) - Number(isTriggerNodeType(a.type)))
    .map((n) => n.id);

  const ordered: GraphNode[] = [];
  const seen = new Set<string>();

  while (queue.length > 0) {
    const id = queue.shift()!;
    if (seen.has(id)) continue;
    seen.add(id);
    const node = nodeMap.get(id);
    if (node) ordered.push(node);

    for (const nextId of outgoing.get(id) ?? []) {
      const nextDeg = (inDegree.get(nextId) ?? 1) - 1;
      inDegree.set(nextId, nextDeg);
      if (nextDeg <= 0) queue.push(nextId);
    }
  }

  for (const node of nodes) {
    if (!seen.has(node.id)) ordered.push(node);
  }
  return ordered;
}

const EXPR_REGEX = /\{\{\s*\$json\.([a-zA-Z0-9_.\-]+)\s*\}\}/g;

function getNestedValue(obj: Record<string, unknown>, dotPath: string): unknown {
  return dotPath.split('.').reduce<unknown>((acc, key) => {
    if (acc && typeof acc === 'object' && key in (acc as Record<string, unknown>)) {
      return (acc as Record<string, unknown>)[key];
    }
    return undefined;
  }, obj);
}

export function resolveTemplateString(template: string, context: Record<string, unknown>): string {
  if (!template) return template;
  return template.replace(EXPR_REGEX, (raw, path: string) => {
    const val = getNestedValue(context, path);
    if (val === undefined || val === null) return raw;
    return typeof val === 'string' ? val : JSON.stringify(val);
  });
}

export function evaluateBranchCondition(
  expression: string,
  context: Record<string, unknown>,
): boolean {
  const resolved = resolveTemplateString(expression, context).trim();
  if (!resolved) return true;
  if (resolved.toLowerCase() === 'false' || resolved === '0') return false;
  if (resolved.toLowerCase() === 'true') return true;

  for (const op of ['!=', '==', '>=', '<=', '>', '<'] as const) {
    const idx = resolved.indexOf(op);
    if (idx > 0) {
      const lhs = resolved.slice(0, idx).trim().replace(/^['"]|['"]$/g, '');
      const rhs = resolved.slice(idx + op.length).trim().replace(/^['"]|['"]$/g, '');
      const lhsNum = Number(lhs);
      const rhsNum = Number(rhs);
      switch (op) {
        case '!=':
          return lhs !== rhs;
        case '==':
          return lhs === rhs;
        case '>':
          return !Number.isNaN(lhsNum) && !Number.isNaN(rhsNum) ? lhsNum > rhsNum : lhs > rhs;
        case '<':
          return !Number.isNaN(lhsNum) && !Number.isNaN(rhsNum) ? lhsNum < rhsNum : lhs < rhs;
        case '>=':
          return !Number.isNaN(lhsNum) && !Number.isNaN(rhsNum) ? lhsNum >= rhsNum : lhs >= rhs;
        case '<=':
          return !Number.isNaN(lhsNum) && !Number.isNaN(rhsNum) ? lhsNum <= rhsNum : lhs <= rhs;
      }
    }
  }

  const containsMatch = /^(.*?)\s+contains\s+(.*)$/i.exec(resolved);
  if (containsMatch) {
    const lhs = containsMatch[1].trim().replace(/^['"]|['"]$/g, '').toLowerCase();
    const rhs = containsMatch[2].trim().replace(/^['"]|['"]$/g, '').toLowerCase();
    return lhs.includes(rhs);
  }

  return true;
}
