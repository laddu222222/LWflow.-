const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_operator";
const BOB_UID = "bob_operator";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated operator cannot read or write any workspace or workflow", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workflows").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      role: "owner",
      activeWorkspaceId: "ws_default",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Operator profile create, role escalation denial, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Operator",
      email: "alice@example.com",
      role: "owner",
      activeWorkspaceId: "ws_default",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Role escalation must fail on create and update
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Escalator",
      role: "admin",
      activeWorkspaceId: "ws_default",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workflows").get()
  );
});

test("Workflow CRUD, partial update, and @DocumentId / shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const workflowRef = aliceDb.collection("users").doc(ALICE_UID).collection("workflows").doc("wf_sync_orders");
  await assertSucceeds(
    workflowRef.set({
      workflowId: "wf_sync_orders",
      workspaceId: "ws_default",
      name: "Order Sync Automation",
      description: "Sync incoming webhook orders to Slack and Gemini summary",
      status: "draft",
      version: 1,
      triggerType: "webhook",
      nodeCount: 2,
      nodes: [
        { id: "n1", type: "trigger", label: "Webhook Trigger" },
        { id: "n2", type: "action", label: "HTTP Request" },
      ],
      connections: [{ id: "e1", sourceId: "n1", targetId: "n2" }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    workflowRef.update({
      status: "active",
      version: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field `id` and immutable workspaceId changes
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workflows").doc("wf_bad").set({
      id: "wf_bad",
      workflowId: "wf_bad",
      workspaceId: "ws_default",
      name: "Bad Workflow",
      status: "draft",
      version: 1,
      triggerType: "manual",
      nodeCount: 0,
      nodes: [],
      connections: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    workflowRef.update({
      workspaceId: "ws_other",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Connections, MCP servers, Custom Integrations, AI Agents, and Execution terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("connections").doc("conn_slack").set({
      connectionId: "conn_slack",
      workspaceId: "ws_default",
      integrationId: "slack",
      integrationName: "Slack",
      authType: "bearer",
      accountLabel: "Ops Workspace",
      status: "connected",
      scopes: ["chat:write", "channels:read"],
      maskedSecretHint: "••••4a91",
      hasLocalSecret: true,
      lastCheckedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mcpServers").doc("mcp_ops").set({
      serverId: "mcp_ops",
      workspaceId: "ws_default",
      name: "Ops MCP Gateway",
      endpointUrl: "https://mcp.example.com/rpc",
      transport: "streamable_http",
      authMode: "bearer",
      requiresApproval: true,
      status: "connected",
      discoveredTools: [{ name: "create_ticket", description: "Creates support issue" }],
      resourcesCount: 2,
      promptsCount: 1,
      lastSyncedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customIntegrations").doc("custom_crm").set({
      customId: "custom_crm",
      workspaceId: "ws_default",
      name: "Internal CRM API",
      description: "Query customer health",
      connectorType: "rest_api",
      baseUrl: "https://api.example.com/v1/customers",
      httpMethod: "GET",
      authType: "bearer",
      headersSummary: "Accept: application/json",
      samplePayload: "{}",
      published: true,
      version: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiAgents").doc("agent_triage").set({
      agentId: "agent_triage",
      workspaceId: "ws_default",
      name: "Support Triage Agent",
      provider: "gemini",
      modelId: "gemini-3.8-flash",
      systemPrompt: "Classify incoming tickets concisely.",
      allowedTools: ["create_ticket"],
      requireApproval: true,
      temperature: 0.3,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const execRef = aliceDb.collection("users").doc(ALICE_UID).collection("executions").doc("exec_1");
  await assertSucceeds(
    execRef.set({
      executionId: "exec_1",
      workspaceId: "ws_default",
      workflowId: "wf_sync_orders",
      workflowName: "Order Sync Automation",
      triggerType: "manual",
      status: "running",
      mode: "test_preview",
      durationMs: 0,
      nodeResults: [],
      startedAt: ts,
      createdAt: ts,
    })
  );

  // Transition from running -> succeeded succeeds
  await assertSucceeds(
    execRef.update({
      status: "succeeded",
      durationMs: 420,
      nodeResults: [{ nodeId: "n1", status: "succeeded" }],
      finishedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: updating a succeeded execution must fail
  await assertFails(
    execRef.update({
      status: "failed",
      durationMs: 999,
      finishedAt: new Date(Date.now() - 200),
    })
  );
});
