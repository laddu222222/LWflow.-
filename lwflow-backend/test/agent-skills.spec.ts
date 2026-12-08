import { describe, expect, it } from 'vitest';
import {
  buildSkillSystemPrompt,
  getSkill,
  getSkillPackInfo,
  listSkills,
  selectSkillsForTask,
} from '@lwflow/agent-skills';

describe('LWflow runtime skill registry', () => {
  it('loads the complete, unique 30-skill pack', () => {
    const pack = getSkillPackInfo();
    const skills = listSkills();
    expect(pack.total).toBe(30);
    expect(skills).toHaveLength(30);
    expect(new Set(skills.map((skill) => skill.id)).size).toBe(30);
    expect(getSkill('lwflow-master')?.category).toBe('master');
  });

  it('always activates the master skill and keeps AI Chat separate from Workflow AI', () => {
    const chat = selectSkillsForTask('Read my Gmail messages using the selected plugin', 'ai_chat');
    const workflow = selectSkillsForTask('Create a workflow that sends an email every day', 'workflow_ai');

    expect(chat.skillIds).toContain('lwflow-master');
    expect(chat.skillIds).toContain('ai-chat');
    expect(chat.skillIds).not.toContain('workflow-ai');
    expect(workflow.skillIds).toContain('workflow-ai');
    expect(workflow.skillIds).not.toContain('ai-chat');
  });

  it('selects relevant specialized skills from task intent', () => {
    const selection = selectSkillsForTask(
      'Schedule a recurring webhook trigger and send a notification after human approval',
      'workflow_ai',
      [],
      9,
    );
    expect(selection.skillIds).toContain('trigger-management');
    expect(selection.skillIds).toContain('workflow-scheduling');
    expect(selection.skillIds).toContain('notification-management');
    expect(selection.skillIds).toContain('human-in-the-loop');
  });

  it('allows only known explicit skill IDs and respects the selection bound', () => {
    const selection = selectSkillsForTask(
      'Build an API and add tests',
      'engineering',
      ['api-development', 'not-a-real-skill'],
      4,
    );
    expect(selection.skillIds).toContain('api-development');
    expect(selection.skillIds).not.toContain('not-a-real-skill');
    expect(selection.skillIds.length).toBeLessThanOrEqual(4);
  });

  it('builds a guarded system prompt with active skill instructions', () => {
    const result = buildSkillSystemPrompt('Base system prompt', 'Delete a file after approval', 'agent');
    expect(result.instructions).toContain('# Active LWflow Skills');
    expect(result.instructions).toContain('# Mandatory Skill Guardrails');
    expect(result.instructions).toContain('security-approval');
    expect(result.instructions).toContain('Base system prompt');
  });
});
