import { describe, it, expect, beforeEach } from 'vitest';
import { DataStoreService } from '../apps/api/src/database/store.service';
import { CredentialsService } from '../apps/api/src/modules/credentials/credentials.service';
import { IntegrationsService } from '../apps/api/src/modules/integrations/integrations.service';

describe('Plugin Mention System & Action Resolution Backend Tests', () => {
  let store: DataStoreService;
  let credentials: CredentialsService;
  let integrations: IntegrationsService;

  beforeEach(() => {
    store = new DataStoreService();
    credentials = new CredentialsService(store);
    integrations = new IntegrationsService(store, credentials);
  });

  it('correctly resolves @plugin and @plugin:action mentions from text', () => {
    const wsId = 'ws_mentions_test';
    const text = 'Forward webhook alert to @slack:send_message and check issues on @github';

    const result = integrations.resolveMentions(wsId, text);

    expect(result.totalMentions).toBe(2);
    expect(result.resolvedMentions).toHaveLength(2);

    const slackMention = result.resolvedMentions.find((m) => m.providerKey === 'slack');
    expect(slackMention).toBeDefined();
    expect(slackMention?.displayName).toBe('Slack');
    expect(slackMention?.actionKey).toBe('send_message');
    expect(slackMention?.actionName).toBe('Send Channel Message');
    expect(slackMention?.requiresApproval).toBe(true);
    expect(slackMention?.isConnected).toBe(false);

    const githubMention = result.resolvedMentions.find((m) => m.providerKey === 'github');
    expect(githubMention).toBeDefined();
    expect(githubMention?.displayName).toBe('GitHub');
    expect(githubMention?.actionKey).toBeNull();
    expect(githubMention?.isConnected).toBe(false);

    expect(result.allConnected).toBe(false);
    expect(result.missingConnections).toHaveLength(2);
  });

  it('marks isConnected = true when a workspace account is connected and not expired', () => {
    const wsId = 'ws_conn_test';
    const actorId = 'usr_admin';

    // Connect Slack account
    integrations.connectDirectCredentialAccount({
      workspaceId: wsId,
      actorUserId: actorId,
      providerKey: 'slack',
      accountLabel: 'Dev Slack Bot',
      authType: 'bot_token',
      rawSecret: 'xoxb-test-token-12345',
      scopes: ['chat:write', 'channels:read'],
    });

    const result = integrations.resolveMentions(wsId, 'Please notify @slack:send_message');
    expect(result.totalMentions).toBe(1);

    const slackMention = result.resolvedMentions[0];
    expect(slackMention.isConnected).toBe(true);
    expect(slackMention.connectedAccountId).toBeDefined();
    expect(result.allConnected).toBe(true);
    expect(result.missingConnections).toHaveLength(0);
  });

  it('lists registered actions across all providers with schemas and approval requirements', () => {
    const wsId = 'ws_actions_test';
    const actions = integrations.listRegisteredActions(wsId);

    expect(actions.length).toBeGreaterThan(5);
    const slackActions = actions.filter((a) => a.providerKey === 'slack');
    expect(slackActions.some((a) => a.actionKey === 'send_message')).toBe(true);
    expect(slackActions.find((a) => a.actionKey === 'send_message')?.requiresApproval).toBe(true);
  });

  it('validates action execution and rejects unconnected providers safely', () => {
    const wsId = 'ws_val_test';

    // Slack not connected yet -> should throw BadRequestException
    expect(() =>
      integrations.validateActionExecution(wsId, {
        providerKey: 'slack',
        actionKey: 'send_message',
      }),
    ).toThrow(/not connected/);

    // Connect Slack
    integrations.connectDirectCredentialAccount({
      workspaceId: wsId,
      actorUserId: 'usr_val',
      providerKey: 'slack',
      accountLabel: 'Ops Bot',
      authType: 'bot_token',
      rawSecret: 'xoxb-safe-secret',
      scopes: ['chat:write'],
    });

    // Now validation succeeds
    const val = integrations.validateActionExecution(wsId, {
      providerKey: 'slack',
      actionKey: 'send_message',
    });
    expect(val.valid).toBe(true);
    expect(val.requiresApproval).toBe(true);
  });
});
