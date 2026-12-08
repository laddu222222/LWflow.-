import registry from '../../../agent-skills/skills.registry.json';

export type SkillMode = 'ai_chat' | 'workflow_ai' | 'workflow_builder' | 'agent' | 'engineering';

export interface LwflowSkill {
  id: string;
  name: string;
  category: string;
  version: string;
  activation: string;
  inputs: string[];
  outputs: string[];
  instructions: string;
  guardrails: string[];
}

interface SkillPack {
  schemaVersion: string;
  product: string;
  packId: string;
  packVersion: string;
  counts: { total: number; [key: string]: number };
  skills: LwflowSkill[];
}

export interface SkillSelection {
  mode: SkillMode;
  skillIds: string[];
  skills: Array<Pick<LwflowSkill, 'id' | 'name' | 'category'>>;
  instructions: string;
  guardrails: string[];
}

const pack = registry as unknown as SkillPack;
const byId = new Map<string, LwflowSkill>();

for (const skill of pack.skills ?? []) {
  if (!skill.id || byId.has(skill.id)) {
    throw new Error(`Invalid LWflow skill registry: missing or duplicate skill id "${skill.id}".`);
  }
  if (!skill.name || !skill.instructions || !Array.isArray(skill.guardrails)) {
    throw new Error(`Invalid LWflow skill definition "${skill.id}".`);
  }
  byId.set(skill.id, skill);
}

if (byId.size !== pack.counts.total) {
  throw new Error(`LWflow skill registry count mismatch: expected ${pack.counts.total}, loaded ${byId.size}.`);
}

const MODE_SKILLS: Record<SkillMode, string> = {
  ai_chat: 'ai-chat',
  workflow_ai: 'workflow-ai',
  workflow_builder: 'workflow-builder',
  agent: 'ai-agent',
  engineering: 'lwflow-master',
};

const KEYWORDS: Record<string, string[]> = {
  'plugin-management': ['plugin', 'integration', 'connect app', 'oauth', 'install app'],
  'plugin-actions': ['plugin action', 'send email', 'create record', 'update record', 'delete record', 'upload', 'download'],
  'ai-model-management': ['model', 'api key', 'provider', 'llm', 'model connection'],
  'mcp': ['mcp', 'mcp server', 'tool server'],
  'chrome-automation': ['chrome', 'browser', 'web page', 'website automation'],
  terminal: ['terminal', 'shell', 'command line', 'cli'],
  'memory-knowledge': ['memory', 'knowledge base', 'vector', 'embedding', 'document retrieval'],
  'security-approval': ['approve', 'approval', 'permission', 'sensitive', 'publish', 'send', 'delete', 'payment'],
  'api-development': ['api', 'endpoint', 'http request', 'webhook'],
  'database-management': ['database', 'sql', 'postgres', 'redis', 'schema'],
  'error-recovery': ['error', 'failure', 'retry', 'recover', 'bug'],
  'testing-qa': ['test', 'testing', 'qa', 'unit test', 'integration test'],
  performance: ['performance', 'latency', 'optimize', 'slow', 'throughput'],
  'deployment-devops': ['deploy', 'deployment', 'ci', 'cd', 'build', 'release'],
  documentation: ['documentation', 'readme', 'docs'],
  'project-audit': ['audit', 'review code', 'inspect repository', 'project review'],
  'trigger-management': ['trigger', 'webhook event', 'polling', 'app event'],
  'data-transformation': ['transform', 'mapping', 'filter', 'normalize', 'convert data'],
  'workflow-scheduling': ['schedule', 'cron', 'recurring', 'timezone', 'delay'],
  'queue-background-jobs': ['queue', 'background job', 'async job', 'parallel job'],
  'human-in-the-loop': ['human approval', 'review step', 'manual approval', 'human input'],
  'notification-management': ['notification', 'notify', 'alert'],
  'file-processing': ['file', 'pdf', 'csv', 'xlsx', 'document parsing', 'file upload'],
  'observability-logs': ['logs', 'logging', 'trace', 'metrics', 'monitoring', 'observability'],
  'billing-usage': ['billing', 'usage', 'quota', 'cost', 'token usage', 'subscription'],
};

function tokenize(value: string): string[] {
  return value.toLowerCase().match(/[a-z0-9_-]+/g) ?? [];
}

export function getSkillPackInfo() {
  return {
    product: pack.product,
    packId: pack.packId,
    version: pack.packVersion,
    total: byId.size,
    counts: pack.counts,
  };
}

export function listSkills(): Array<Pick<LwflowSkill, 'id' | 'name' | 'category' | 'version' | 'activation'>> {
  return [...byId.values()].map(({ id, name, category, version, activation }) => ({
    id, name, category, version, activation,
  }));
}

export function getSkill(id: string): LwflowSkill | undefined {
  return byId.get(id);
}

export function selectSkillsForTask(
  task: string,
  mode: SkillMode,
  explicitSkillIds: string[] = [],
  maxSkills = 7,
): SkillSelection {
  const normalizedTask = task.toLowerCase();
  const chosen = new Set<string>(['lwflow-master', MODE_SKILLS[mode]]);
  for (const id of explicitSkillIds) {
    if (byId.has(id)) chosen.add(id);
  }

  const ranked = Object.entries(KEYWORDS)
    .map(([id, terms]) => ({
      id,
      score: terms.reduce((score, term) => score + (normalizedTask.includes(term) ? Math.max(1, term.split(' ').length) : 0), 0),
    }))
    .filter((entry) => entry.score > 0)
    .sort((a, b) => b.score - a.score || a.id.localeCompare(b.id));

  for (const entry of ranked) {
    if (chosen.size >= Math.max(2, maxSkills)) break;
    chosen.add(entry.id);
  }

  const selected = [...chosen].map((id) => byId.get(id)).filter((skill): skill is LwflowSkill => Boolean(skill));
  const guardrails = [...new Set(selected.flatMap((skill) => skill.guardrails))];
  const instructions = selected
    .map((skill) => `## ${skill.name} [${skill.id}]\nActivation: ${skill.activation}\nInstructions: ${skill.instructions}`)
    .join('\n\n');

  return {
    mode,
    skillIds: selected.map((skill) => skill.id),
    skills: selected.map(({ id, name, category }) => ({ id, name, category })),
    instructions,
    guardrails,
  };
}

export function buildSkillSystemPrompt(
  basePrompt: string,
  task: string,
  mode: SkillMode,
  explicitSkillIds: string[] = [],
): SkillSelection {
  const selection = selectSkillsForTask(task, mode, explicitSkillIds);
  const guardrails = selection.guardrails.map((rule) => `- ${rule}`).join('\n');
  return {
    ...selection,
    instructions: `${basePrompt.trim()}\n\n# Active LWflow Skills\n${selection.instructions}\n\n# Mandatory Skill Guardrails\n${guardrails}`,
  };
}
