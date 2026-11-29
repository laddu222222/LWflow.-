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
}

export interface GraphConnection {
  id: string;
  sourceId: string;
  targetId: string;
  sourceOutputPort: string;
  targetInputPort: string;
  connectionType:
    | 'sequential'
    | 'branch'
    | 'error'
    | 'loop'
    | 'ai_model'
    | 'ai_tool'
    | 'ai_memory'
    | 'ai_knowledge';
  dataMapping?: Record<string, string>;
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

export function isTriggerNodeType(nodeType: string): boolean {
  return nodeType.startsWith('trigger_');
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

  for (const conn of connections) {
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

    if (src.outputPorts.length > 0 && !src.outputPorts.includes(conn.sourceOutputPort)) {
      issues.push({
        nodeId: src.id,
        connectionId: conn.id,
        code: 'INVALID_SOURCE_PORT',
        message: `Output port "${conn.sourceOutputPort}" does not exist on node "${src.label}".`,
        severity: 'error',
      });
    }

    if (dst.inputPorts.length > 0 && !dst.inputPorts.includes(conn.targetInputPort)) {
      issues.push({
        nodeId: dst.id,
        connectionId: conn.id,
        code: 'INVALID_TARGET_PORT',
        message: `Input port "${conn.targetInputPort}" does not exist on node "${dst.label}".`,
        severity: 'error',
      });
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
