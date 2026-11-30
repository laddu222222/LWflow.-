package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject

enum class NodeImplementationStatus(val label: String) {
  IMPLEMENTED("Runnable"),
  PLANNED("Planned / Future"),
}

data class NodeCategorySpec(
  val number: Int,
  val id: String,
  val title: String,
  val subtitle: String,
)

data class NodeCatalogItem(
  val id: String,
  val categoryNumber: Int,
  val categoryTitle: String,
  val name: String,
  val description: String,
  val nodeType: WorkflowNodeType,
  val status: NodeImplementationStatus = NodeImplementationStatus.IMPLEMENTED,
  val defaultConfigSummary: String = "",
  val defaultEndpoint: String = "",
  val defaultPayload: String = "{}",
  val integrationId: String = "",
)

data class NodeHelpGuide(
  val purpose: String,
  val inputs: String,
  val outputs: String,
  val exampleConfig: String,
  val commonErrors: String,
)

object NodeCategoryCatalog {
  val categories: List<NodeCategorySpec> =
    listOf(
      NodeCategorySpec(1, "triggers", "Trigger Nodes", "Manual, webhook, cron schedule, and app events"),
      NodeCategorySpec(2, "app_integrations", "App Integration Nodes", "Connected workspace SaaS actions & sync"),
      NodeCategorySpec(3, "http_webhook", "HTTP / API / Webhook Nodes", "REST requests, GraphQL, outbound webhooks"),
      NodeCategorySpec(4, "logic_flow", "Logic & Flow Control Nodes", "IF branches, switch routers, loops, wait & merge"),
      NodeCategorySpec(5, "data_transform", "Data Transformation & Filtering Nodes", "Filter records, map fields, JSON formatting"),
      NodeCategorySpec(6, "ai_models_agents", "AI Model & Agent Nodes", "Gemini reasoning, structured extraction, autonomous steps"),
      NodeCategorySpec(7, "prompt_memory", "Prompt & Memory Nodes", "Context memory, system templates, session buffers"),
      NodeCategorySpec(8, "mcp_tools", "MCP & Tool Nodes", "Invoke discovered Model Context Protocol tools"),
      NodeCategorySpec(9, "browser_chrome", "Browser & Chrome Automation Nodes", "DOM extraction, snapshots, guarded browser relay"),
      NodeCategorySpec(10, "messaging", "Messaging & Notification Nodes", "Slack, Telegram, Discord, push alerts"),
      NodeCategorySpec(11, "email_comm", "Email & Workspace Communication", "Gmail, Outlook, SMTP digests"),
      NodeCategorySpec(12, "crm_leads", "CRM & Lead Management", "HubSpot, Salesforce, Pipedrive contact sync"),
      NodeCategorySpec(13, "databases_sheets", "Spreadsheets, Databases & Storage", "Google Sheets, Airtable, Postgres, Firestore"),
      NodeCategorySpec(14, "files_docs", "File, PDF & Document Processing", "Drive docs, CSV parsers, PDF text extraction"),
      NodeCategorySpec(15, "ecommerce_payments", "E-Commerce & Payment Nodes", "Stripe events, Shopify orders, checkout hooks"),
      NodeCategorySpec(16, "project_mgmt", "Project Management & Ticketing", "Jira, Linear, Notion, Trello, Asana"),
      NodeCategorySpec(17, "developer_git", "Developer, Git & CI/CD Nodes", "GitHub PRs, GitLab pipelines, release tags"),
      NodeCategorySpec(18, "analytics_reporting", "Analytics & Reporting Nodes", "Daily metrics, telemetry rollups, CSV reports"),
      NodeCategorySpec(19, "calendar_meetings", "Calendar, Scheduling & Meetings", "Google Calendar events, meeting summaries"),
      NodeCategorySpec(20, "forms_intake", "Form, Survey & Intake Nodes", "Typeform, Google Forms, intake webhooks"),
      NodeCategorySpec(21, "social_content", "Social Media & Content Nodes", "YouTube, Discord, X, LinkedIn, Meta (Policy gated)"),
      NodeCategorySpec(22, "support_helpdesk", "Support & Helpdesk Nodes", "Zendesk, Intercom ticket triage & replies"),
      NodeCategorySpec(23, "hr_recruiting", "HR & Recruiting Nodes", "Candidate tracking, onboarding checklists"),
      NodeCategorySpec(24, "security_compliance", "Security, Auth & Compliance", "Secret redaction, HMAC signature verification"),
      NodeCategorySpec(25, "monitoring_alerts", "Monitoring, Logging & Alerting", "Uptime probes, Sentry alerts, escalation hooks"),
      NodeCategorySpec(26, "search_research", "Search, Scraping & Research", "HTTPS page fetch, structured web research"),
      NodeCategorySpec(27, "media_av", "Media, Image, Audio & Video", "Image analysis, audio transcription workflows"),
      NodeCategorySpec(28, "esign_legal", "E-Signature & Legal Ops", "DocuSign envelopes, contract audit logs"),
      NodeCategorySpec(29, "marketing_campaigns", "Marketing & Campaign Automation", "Audience segments, Mailchimp drips"),
      NodeCategorySpec(30, "billing_accounting", "Billing, Invoicing & Accounting", "Invoice sync, receipt parsing, ledger updates"),
      NodeCategorySpec(31, "cloud_devops", "Cloud Infrastructure & DevOps", "Cloud Run triggers, Docker webhooks, health checks"),
      NodeCategorySpec(32, "iot_edge", "IoT & Edge Device Events", "MQTT bridge webhooks, device telemetry alerts"),
      NodeCategorySpec(33, "human_approval", "Human Approval & Review Nodes", "Pause workflow for Human, Auto, or Conditional approval"),
      NodeCategorySpec(34, "cache_queue", "Cache, Queue & Rate Limit Nodes", "Batch throttling, queue dispatch, deduplication"),
      NodeCategorySpec(35, "error_recovery", "Error Handling, Retry & Recovery", "Catch branch errors, backoff retries, fallback alerts"),
      NodeCategorySpec(36, "localization", "Localization & Translation Nodes", "Multilingual copy translation via AI"),
      NodeCategorySpec(37, "moderation", "Validation, Verification & Moderation", "Schema validators, safety & policy classifiers"),
      NodeCategorySpec(38, "rag_vectors", "Knowledge Base & RAG Vector Nodes", "Semantic search, chunking, context grounding"),
      NodeCategorySpec(39, "testing_debug", "Testing, Mock & Debugging Nodes", "Sample JSON injector, assertion checks, trace print"),
      NodeCategorySpec(40, "custom_integration", "Custom Integration Nodes", "User-authored REST, GraphQL & sandboxed JS/JSON blocks"),
    )

  val items: List<NodeCatalogItem> =
    listOf(
      // 1. Triggers
      NodeCatalogItem(
        id = "cat1_manual",
        categoryNumber = 1,
        categoryTitle = "Trigger Nodes",
        name = "Manual Trigger",
        description = "Starts workflow interactively from the editor or dashboard.",
        nodeType = WorkflowNodeType.TRIGGER_MANUAL,
        defaultConfigSummary = "Manual run entry point",
      ),
      NodeCatalogItem(
        id = "cat1_webhook",
        categoryNumber = 1,
        categoryTitle = "Trigger Nodes",
        name = "Incoming Webhook Trigger",
        description = "Receives JSON POST payloads at a workspace webhook route.",
        nodeType = WorkflowNodeType.TRIGGER_WEBHOOK,
        defaultConfigSummary = "POST JSON listener",
        defaultEndpoint = "/hooks/incoming",
      ),
      NodeCatalogItem(
        id = "cat1_schedule",
        categoryNumber = 1,
        categoryTitle = "Trigger Nodes",
        name = "Cron Schedule Trigger",
        description = "Runs automatically on a 5-field cron schedule.",
        nodeType = WorkflowNodeType.TRIGGER_SCHEDULE,
        defaultConfigSummary = "Recurring cron timer",
        defaultEndpoint = "0 9 * * *",
      ),
      NodeCatalogItem(
        id = "cat1_app_event",
        categoryNumber = 1,
        categoryTitle = "Trigger Nodes",
        name = "App Event Trigger",
        description = "Listens for events from Gmail, GitHub, Slack, or Stripe.",
        nodeType = WorkflowNodeType.TRIGGER_APP_EVENT,
        defaultConfigSummary = "Subscribe to linked app webhook",
      ),
      NodeCatalogItem(
        id = "cat1_polling",
        categoryNumber = 1,
        categoryTitle = "Trigger Nodes",
        name = "Interval Polling Trigger",
        description = "Polls an API endpoint periodically for new records.",
        nodeType = WorkflowNodeType.TRIGGER_POLLING,
        defaultConfigSummary = "Poll every 15 minutes",
        defaultEndpoint = "https://httpbin.org/json",
      ),
      // 2. App Integrations
      NodeCatalogItem(
        id = "cat2_app_action",
        categoryNumber = 2,
        categoryTitle = "App Integration Nodes",
        name = "Connected App Action",
        description = "Executes a configured action against a linked workspace integration.",
        nodeType = WorkflowNodeType.ACTION_APP,
        defaultConfigSummary = "Uses encrypted Keystore token for selected integration",
      ),
      // 3. HTTP / API / Webhook
      NodeCatalogItem(
        id = "cat3_http_request",
        categoryNumber = 3,
        categoryTitle = "HTTP / API / Webhook Nodes",
        name = "HTTPS Request",
        description = "Performs a real GET/POST/PUT/PATCH/DELETE call with {{ \$json.* }} bindings.",
        nodeType = WorkflowNodeType.ACTION_HTTP,
        defaultConfigSummary = "GET",
        defaultEndpoint = "https://httpbin.org/json",
      ),
      NodeCatalogItem(
        id = "cat3_outbound_webhook",
        categoryNumber = 3,
        categoryTitle = "HTTP / API / Webhook Nodes",
        name = "Outbound Webhook POST",
        description = "Sends structured JSON events to an external webhook URL.",
        nodeType = WorkflowNodeType.ACTION_HTTP,
        defaultConfigSummary = "POST",
        defaultEndpoint = "https://httpbin.org/post",
        defaultPayload = "{\n  \"event\": \"workflow_completed\"\n}",
      ),
      // 4. Logic & Flow Control
      NodeCatalogItem(
        id = "cat4_if",
        categoryNumber = 4,
        categoryTitle = "Logic & Flow Control Nodes",
        name = "IF Condition Branch",
        description = "Evaluates ==, !=, or contains expressions and routes true/false branches.",
        nodeType = WorkflowNodeType.LOGIC_IF,
        defaultConfigSummary = "Conditional branch check",
        defaultEndpoint = "{{ \$json.status }} == ok",
      ),
      NodeCatalogItem(
        id = "cat4_switch",
        categoryNumber = 4,
        categoryTitle = "Logic & Flow Control Nodes",
        name = "Switch Router",
        description = "Routes execution paths across named branches.",
        nodeType = WorkflowNodeType.LOGIC_SWITCH,
        defaultConfigSummary = "Multi-branch router",
      ),
      NodeCatalogItem(
        id = "cat4_loop",
        categoryNumber = 4,
        categoryTitle = "Logic & Flow Control Nodes",
        name = "Loop / Iterate Items",
        description = "Iterates downstream steps across structured array items.",
        nodeType = WorkflowNodeType.LOGIC_LOOP,
        defaultConfigSummary = "Iterate items[]",
      ),
      NodeCatalogItem(
        id = "cat4_wait",
        categoryNumber = 4,
        categoryTitle = "Logic & Flow Control Nodes",
        name = "Wait / Delay",
        description = "Pauses flow execution cleanly before continuing.",
        nodeType = WorkflowNodeType.LOGIC_WAIT,
        defaultConfigSummary = "Delay 2 seconds",
        defaultEndpoint = "2000",
      ),
      NodeCatalogItem(
        id = "cat4_merge",
        categoryNumber = 4,
        categoryTitle = "Logic & Flow Control Nodes",
        name = "Merge Branches",
        description = "Joins upstream parallel or conditional branches.",
        nodeType = WorkflowNodeType.LOGIC_MERGE,
        defaultConfigSummary = "Combine incoming payloads",
      ),
      // 5. Data Transformation & Filtering
      NodeCatalogItem(
        id = "cat5_filter",
        categoryNumber = 5,
        categoryTitle = "Data Transformation & Filtering Nodes",
        name = "Data Filter",
        description = "Passes payloads forward only when filter predicate holds true.",
        nodeType = WorkflowNodeType.DATA_FILTER,
        defaultConfigSummary = "Filter matching items",
        defaultEndpoint = "{{ \$json.n1 }} contains ok",
      ),
      NodeCatalogItem(
        id = "cat5_transform",
        categoryNumber = 5,
        categoryTitle = "Data Transformation & Filtering Nodes",
        name = "Transform / Map JSON",
        description = "Builds reshaped JSON objects using {{ \$json.* }} template variables.",
        nodeType = WorkflowNodeType.DATA_TRANSFORM,
        defaultConfigSummary = "Map normalized payload",
        defaultPayload = "{\n  \"summary\": \"{{ \$json.n1 }}\"\n}",
      ),
      // 6. AI Model & Agent Nodes
      NodeCatalogItem(
        id = "cat6_gemini_model",
        categoryNumber = 6,
        categoryTitle = "AI Model & Agent Nodes",
        name = "Gemini AI Step",
        description = "Runs summarization, classification, or drafting via Firebase AI Logic.",
        nodeType = WorkflowNodeType.AI_MODEL,
        defaultConfigSummary = "Summarize incoming payload in 3 concise bullet points.",
        defaultEndpoint = "gemini-3.8-flash",
      ),
      NodeCatalogItem(
        id = "cat6_ai_agent",
        categoryNumber = 6,
        categoryTitle = "AI Model & Agent Nodes",
        name = "AI Agent Runner",
        description = "Executes multi-step reasoning with configured workspace tools & approval gates.",
        nodeType = WorkflowNodeType.AI_AGENT,
        defaultConfigSummary = "Triage request and prepare safe structured response.",
        defaultEndpoint = "gemini-3.8-flash",
      ),
      // 7. Prompt & Memory Nodes
      NodeCatalogItem(
        id = "cat7_prompt_template",
        categoryNumber = 7,
        categoryTitle = "Prompt & Memory Nodes",
        name = "Structured Prompt Template",
        description = "Formats reusable system + user instructions before calling an AI node.",
        nodeType = WorkflowNodeType.DATA_TRANSFORM,
        defaultConfigSummary = "Build structured prompt",
      ),
      NodeCatalogItem(
        id = "cat7_memory_buffer",
        categoryNumber = 7,
        categoryTitle = "Prompt & Memory Nodes",
        name = "Conversation Memory Window",
        description = "Persistent multi-turn session memory store (requires backend worker).",
        nodeType = WorkflowNodeType.DATA_TRANSFORM,
        status = NodeImplementationStatus.PLANNED,
        defaultConfigSummary = "Planned: window memory store (k=10)",
      ),
      // 8. MCP & Tool Nodes
      NodeCatalogItem(
        id = "cat8_mcp_tool",
        categoryNumber = 8,
        categoryTitle = "MCP & Tool Nodes",
        name = "MCP Server Tool Call",
        description = "Invokes a discovered tool from your connected Streamable HTTP/SSE MCP server.",
        nodeType = WorkflowNodeType.MCP_TOOL,
        defaultConfigSummary = "Select MCP tool in endpoint field",
      ),
      // 9. Browser & Chrome Automation
      NodeCatalogItem(
        id = "cat9_chrome_relay",
        categoryNumber = 9,
        categoryTitle = "Browser & Chrome Automation Nodes",
        name = "Chrome Relay Browser Step",
        description = "Dispatches guarded DOM extraction or snapshot commands to Chrome Relay.",
        nodeType = WorkflowNodeType.ACTION_HTTP,
        defaultConfigSummary = "POST",
        defaultEndpoint = "https://httpbin.org/post",
        defaultPayload = "{\n  \"source\": \"lwflow_chrome_relay\",\n  \"action\": \"extract_dom\"\n}",
      ),
      // 10-39 domain-specialized nodes mapped cleanly (implemented HTTP/AI/App wrappers + honest Planned specs)
      NodeCatalogItem(10, "cat10_notify", "Messaging & Notification Nodes", "Send Slack / Telegram Message", "Delivers formatted workflow alerts to a messaging channel.", WorkflowNodeType.ACTION_APP, integrationId = "slack"),
      NodeCatalogItem(11, "cat11_email", "Email & Workspace Communication", "Send / Read Gmail", "Triggers or sends email notifications via linked mail provider.", WorkflowNodeType.ACTION_APP, integrationId = "gmail"),
      NodeCatalogItem(12, "cat12_crm", "CRM & Lead Management", "Upsert CRM Contact", "Creates or updates lead records in HubSpot/Salesforce.", WorkflowNodeType.ACTION_APP, integrationId = "hubspot"),
      NodeCatalogItem(13, "cat13_sheets", "Spreadsheets, Databases & Storage", "Append Sheet Row", "Writes structured output rows into Google Sheets or Airtable.", WorkflowNodeType.ACTION_APP, integrationId = "google_sheets"),
      NodeCatalogItem(14, "cat14_docs", "File, PDF & Document Processing", "Extract Document Text", "Extracts text/JSON fields from text/markdown/PDF attachments.", WorkflowNodeType.CUSTOM_CODE, status = NodeImplementationStatus.PLANNED, defaultConfigSummary = "Planned: OCR & PDF parser backend step"),
      NodeCatalogItem(15, "cat15_payments", "E-Commerce & Payment Nodes", "Stripe Payment Action", "Checks invoice or checkout session status via Stripe API.", WorkflowNodeType.ACTION_APP, integrationId = "stripe"),
      NodeCatalogItem(16, "cat16_tickets", "Project Management & Ticketing", "Create Linear / Jira Issue", "Opens tracked issues from workflow alerts.", WorkflowNodeType.ACTION_APP, integrationId = "jira"),
      NodeCatalogItem(17, "cat17_git", "Developer, Git & CI/CD Nodes", "GitHub Issue / PR Action", "Posts comments or creates issues via GitHub REST API.", WorkflowNodeType.ACTION_APP, integrationId = "github"),
      NodeCatalogItem(18, "cat18_analytics", "Analytics & Reporting Nodes", "Generate Daily Digest", "Aggregates execution metrics into a summary report.", WorkflowNodeType.AI_MODEL, defaultConfigSummary = "Compile daily KPI rollup"),
      NodeCatalogItem(19, "cat19_calendar", "Calendar, Scheduling & Meetings", "Schedule Calendar Event", "Creates or updates workspace calendar invites.", WorkflowNodeType.ACTION_APP, integrationId = "google_calendar"),
      NodeCatalogItem(20, "cat20_forms", "Form, Survey & Intake Nodes", "Form Intake Parser", "Validates incoming intake submissions from Typeform or webhooks.", WorkflowNodeType.DATA_FILTER),
      NodeCatalogItem(21, "cat21_social", "Social Media & Content Nodes", "Draft & Queue Social Post", "Prepares content drafts (subject to platform API review & approval).", WorkflowNodeType.ACTION_APP, status = NodeImplementationStatus.PLANNED, integrationId = "youtube"),
      NodeCatalogItem(22, "cat22_support", "Support & Helpdesk Nodes", "AI Ticket Classifier", "Categorizes support tickets by urgency and sentiment.", WorkflowNodeType.AI_MODEL),
      NodeCatalogItem(23, "cat23_hr", "HR & Recruiting Nodes", "Onboarding Provisioner", "Orchestrates team onboarding invites & checklist tasks.", WorkflowNodeType.SUB_WORKFLOW, status = NodeImplementationStatus.PLANNED),
      NodeCatalogItem(24, "cat24_security", "Security, Auth & Compliance", "Redact Sensitive Tokens", "Strips bearer tokens and API keys before logging outputs.", WorkflowNodeType.DATA_TRANSFORM),
      NodeCatalogItem(25, "cat25_monitoring", "Monitoring, Logging & Alerting", "HTTPS Uptime Probe", "Polls endpoint health and alerts on non-2xx responses.", WorkflowNodeType.ACTION_HTTP, defaultConfigSummary = "GET", defaultEndpoint = "https://httpbin.org/status/200"),
      NodeCatalogItem(26, "cat26_research", "Search, Scraping & Research", "Fetch Web Content", "Fetches HTTPS HTML/JSON content for downstream summarization.", WorkflowNodeType.ACTION_HTTP, defaultConfigSummary = "GET", defaultEndpoint = "https://example.com"),
      NodeCatalogItem(27, "cat27_media", "Media, Image, Audio & Video", "Multimodal Media Step", "Analyzes attached photos/audio prompts via Gemini.", WorkflowNodeType.AI_MODEL, status = NodeImplementationStatus.PLANNED),
      NodeCatalogItem(28, "cat28_esign", "E-Signature & Legal Ops", "DocuSign Envelope Check", "Tracks e-signature completion webhooks.", WorkflowNodeType.ACTION_APP, status = NodeImplementationStatus.PLANNED),
      NodeCatalogItem(29, "cat29_marketing", "Marketing & Campaign Automation", "Audience Segment Sync", "Syncs qualified leads to marketing campaigns.", WorkflowNodeType.ACTION_APP, status = NodeImplementationStatus.PLANNED),
      NodeCatalogItem(30, "cat30_billing", "Billing, Invoicing & Accounting", "Invoice Receipt Parser", "Extracts vendor, total, and currency from billing payloads.", WorkflowNodeType.AI_MODEL),
      NodeCatalogItem(31, "cat31_devops", "Cloud Infrastructure & DevOps", "Cloud Deployment Trigger", "Triggers HTTPS deployment hooks or container health checks.", WorkflowNodeType.ACTION_HTTP, defaultConfigSummary = "POST"),
      NodeCatalogItem(32, "cat32_iot", "IoT & Edge Device Events", "IoT Telemetry Webhook", "Ingests threshold events from edge gateway bridges.", WorkflowNodeType.TRIGGER_WEBHOOK),
      NodeCatalogItem(33, "cat33_approval", "Human Approval & Review Nodes", "Approval Gate", "Enforces Human, Auto, or Conditional approval before side effects.", WorkflowNodeType.ERROR_HANDLER, defaultConfigSummary = "Approval Policy Gate: require review on external write"),
      NodeCatalogItem(34, "cat34_queue", "Cache, Queue & Rate Limit Nodes", "Batch & Rate Limiter", "Buffers burst items safely for BullMQ/Temporal workers.", WorkflowNodeType.LOGIC_WAIT, status = NodeImplementationStatus.PLANNED),
      NodeCatalogItem(35, "cat35_error", "Error Handling, Retry & Recovery", "Error Handler Guard", "Captures failed upstream steps and formats fallback diagnostics.", WorkflowNodeType.ERROR_HANDLER),
      NodeCatalogItem(36, "cat36_translate", "Localization & Translation Nodes", "AI Copy Translator", "Translates structured copy into target languages cleanly.", WorkflowNodeType.AI_MODEL, defaultConfigSummary = "Translate input text cleanly while preserving JSON keys."),
      NodeCatalogItem(37, "cat37_moderation", "Validation, Verification & Moderation", "JSON Schema & Safety Check", "Verifies required fields and flags unsafe inputs.", WorkflowNodeType.DATA_FILTER),
      NodeCatalogItem(38, "cat38_rag", "Knowledge Base & RAG Vector Nodes", "Vector Similarity Lookup", "Queries indexed workspace knowledge chunks (requires backend vector DB).", WorkflowNodeType.MCP_TOOL, status = NodeImplementationStatus.PLANNED),
      NodeCatalogItem(39, "cat39_testing", "Testing, Mock & Debugging Nodes", "Sub-Workflow & Test Fixture", "Injects deterministic JSON test fixtures during preview runs.", WorkflowNodeType.SUB_WORKFLOW),
      // 40. Custom Integration Nodes
      NodeCatalogItem(
        id = "cat40_custom_code",
        categoryNumber = 40,
        categoryTitle = "Custom Integration Nodes",
        name = "Custom Expression / Sandboxed Block",
        description = "Runs safe template mappings or user-published custom API connectors.",
        nodeType = WorkflowNodeType.CUSTOM_CODE,
        defaultConfigSummary = "Custom payload mapper",
      ),
    )

  private fun NodeCatalogItem(
    catNumber: Int,
    id: String,
    catTitle: String,
    name: String,
    description: String,
    nodeType: WorkflowNodeType,
    status: NodeImplementationStatus = NodeImplementationStatus.IMPLEMENTED,
    integrationId: String = "",
    defaultConfigSummary: String = "",
    defaultEndpoint: String = "",
  ): NodeCatalogItem =
    NodeCatalogItem(
      id = id,
      categoryNumber = catNumber,
      categoryTitle = catTitle,
      name = name,
      description = description,
      nodeType = nodeType,
      status = status,
      defaultConfigSummary = defaultConfigSummary,
      defaultEndpoint = defaultEndpoint,
      defaultPayload = "{}",
      integrationId = integrationId,
    )

  fun helpGuideFor(type: WorkflowNodeType): NodeHelpGuide =
    when (type) {
      WorkflowNodeType.TRIGGER_MANUAL ->
        NodeHelpGuide(
          purpose = "Entry point started manually from the Workflow Editor Test Run or dashboard.",
          inputs = "None (root trigger).",
          outputs = "{ \"trigger\": \"manual\", \"timestamp\": <epochMs> }",
          exampleConfig = "No endpoint needed; click Test Run to execute.",
          commonErrors = "Add at least one downstream node connected from this trigger.",
        )
      WorkflowNodeType.TRIGGER_WEBHOOK ->
        NodeHelpGuide(
          purpose = "Receives HTTP POST JSON payloads into your workflow pipeline.",
          inputs = "Incoming HTTP JSON body & headers.",
          outputs = "{ \"webhookPath\": \"/hooks/orders\", \"body\": {...} }",
          exampleConfig = "Endpoint: /hooks/orders",
          commonErrors = "Ensure webhook path starts with '/' and downstream nodes reference {{ \$json.n1 }}.",
        )
      WorkflowNodeType.TRIGGER_SCHEDULE ->
        NodeHelpGuide(
          purpose = "Schedules recurring automation runs using a standard 5-field cron expression.",
          inputs = "Scheduled tick timestamp.",
          outputs = "{ \"cron\": \"0 9 * * *\", \"scheduledAt\": <epochMs> }",
          exampleConfig = "0 9 * * * (daily at 09:00 UTC) or */15 * * * * (every 15 mins)",
          commonErrors = "Empty cron expression causes a non-blocking validation warning.",
        )
      WorkflowNodeType.ACTION_HTTP ->
        NodeHelpGuide(
          purpose = "Performs a real HTTPS request during execution and Test Preview.",
          inputs = "Previous step outputs via {{ \$json.nodeId }} placeholders.",
          outputs = "{ \"statusCode\": 200, \"durationMs\": ..., \"body\": ... }",
          exampleConfig = "Method: POST • URL: https://httpbin.org/post • Body: {\"msg\":\"{{ \$json.n1 }}\"}",
          commonErrors = "Plain http:// remote URLs are blocked by security validation; use https:// (or localhost/10.0.2.2 in dev).",
        )
      WorkflowNodeType.LOGIC_IF,
      WorkflowNodeType.DATA_FILTER ->
        NodeHelpGuide(
          purpose = "Evaluates a boolean condition (==, !=, contains) and selects true/false branch.",
          inputs = "Expression referencing upstream node outputs.",
          outputs = "{ \"matched\": true|false, \"expression\": \"...\" }",
          exampleConfig = "{{ \$json.n2 }} contains 200",
          commonErrors = "Always attach 'true' and optional 'false' outgoing branches.",
        )
      WorkflowNodeType.AI_MODEL,
      WorkflowNodeType.AI_AGENT ->
        NodeHelpGuide(
          purpose = "Invokes Google Gemini via Firebase AI Logic with workspace prompt & safety guardrails.",
          inputs = "System instructions / prompt + upstream JSON context.",
          outputs = "{ \"text\": \"...\", \"model\": \"gemini-3.8-flash\" }",
          exampleConfig = "Prompt: Summarize the incoming webhook payload into 3 priority bullets.",
          commonErrors = "Requires internet connectivity and valid Firebase AI Logic configuration.",
        )
      WorkflowNodeType.ERROR_HANDLER ->
        NodeHelpGuide(
          purpose = "Catches upstream failures or acts as a Human/Conditional approval checkpoint.",
          inputs = "Failed step metadata or pending approval summary.",
          outputs = "{ \"recovered\": true, \"policyAction\": \"logged\" }",
          exampleConfig = "Connect via an 'error' branch from critical API or AI steps.",
          commonErrors = "Connect using branch label 'error' so normal runs skip unnecessary error handlers.",
        )
      else ->
        NodeHelpGuide(
          purpose = "Processes, transforms, or dispatches structured data between workflow steps.",
          inputs = "Upstream node outputs accessible via {{ \$json.<nodeId> }}.",
          outputs = "JSON payload passed to connected outgoing nodes.",
          exampleConfig = "Set an explicit label, config summary, and JSON payload template.",
          commonErrors = "Verify outgoing connections exist and required integration credentials are linked.",
        )
    }
}

enum class ApprovalMode(val label: String, val subtitle: String) {
  HUMAN("Human Approval", "Always pause write/external actions until an operator approves."),
  AUTO("Auto Approval", "Automatically approve low-risk or allowlisted operations; block destructive actions."),
  CONDITIONAL("Conditional Policy", "Approve automatically when rule expression matches; otherwise require review.");

  companion object {
    fun fromName(raw: String?): ApprovalMode =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HUMAN
  }
}

data class ApprovalPolicyConfig(
  val mode: ApprovalMode = ApprovalMode.HUMAN,
  val autoApproveReadOnly: Boolean = true,
  val autoApproveTrustedHttps: Boolean = false,
  val conditionalExpression: String = "risk == low",
  val pauseOnMutations: Boolean = true,
) {
  fun toJsonString(): String =
    JSONObject()
      .put("mode", mode.name)
      .put("autoApproveReadOnly", autoApproveReadOnly)
      .put("autoApproveTrustedHttps", autoApproveTrustedHttps)
      .put("conditionalExpression", conditionalExpression)
      .put("pauseOnMutations", pauseOnMutations)
      .toString()

  companion object {
    fun fromJsonString(raw: String): ApprovalPolicyConfig =
      runCatching {
        if (raw.isBlank() || raw == "{}") return ApprovalPolicyConfig()
        val obj = JSONObject(raw)
        ApprovalPolicyConfig(
          mode = ApprovalMode.fromName(obj.optString("mode")),
          autoApproveReadOnly = obj.optBoolean("autoApproveReadOnly", true),
          autoApproveTrustedHttps = obj.optBoolean("autoApproveTrustedHttps", false),
          conditionalExpression = obj.optString("conditionalExpression", "risk == low"),
          pauseOnMutations = obj.optBoolean("pauseOnMutations", true),
        )
      }.getOrDefault(ApprovalPolicyConfig())
  }
}

enum class ApprovalRequestStatus(val label: String) {
  PENDING("Pending"),
  APPROVED("Approved"),
  REJECTED("Rejected"),
}

data class PendingApprovalRequest(
  val id: String,
  val executionId: String,
  val workflowId: String,
  val workflowName: String,
  val nodeId: String,
  val nodeLabel: String,
  val actionSummary: String,
  val payloadPreview: String,
  val policyReason: String,
  val status: ApprovalRequestStatus = ApprovalRequestStatus.PENDING,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class AiProviderConnection(
  val providerId: String,
  val displayName: String,
  val endpointUrl: String,
  val selectedModel: String,
  val availableModels: List<String>,
  val maskedKeyHint: String = "",
  val hasKey: Boolean = false,
  val verified: Boolean = false,
  val lastStatusNote: String = "Not tested",
  val lastCheckedEpochMs: Long = 0L,
) {
  fun toJson(): JSONObject =
    JSONObject()
      .put("providerId", providerId)
      .put("displayName", displayName)
      .put("endpointUrl", endpointUrl)
      .put("selectedModel", selectedModel)
      .put("availableModels", JSONArray(availableModels))
      .put("maskedKeyHint", maskedKeyHint)
      .put("hasKey", hasKey)
      .put("verified", verified)
      .put("lastStatusNote", lastStatusNote)
      .put("lastCheckedEpochMs", lastCheckedEpochMs)

  companion object {
    fun defaultCatalog(): List<AiProviderConnection> =
      listOf(
        AiProviderConnection(
          providerId = "gemini",
          displayName = "Google Gemini (Firebase AI Logic)",
          endpointUrl = "firebase://ai-logic",
          selectedModel = "gemini-3.8-flash",
          availableModels = listOf("gemini-3.8-flash", "gemini-2.5-flash", "gemini-3.5-flash-lite", "gemini-4-argon"),
          hasKey = false,
          verified = false,
          lastStatusNote = "Requires Firebase App Check or configured Gemini client",
        ),
        AiProviderConnection(
          providerId = "openai",
          displayName = "OpenAI API",
          endpointUrl = "https://api.openai.com/v1",
          selectedModel = "gpt-4.1-mini",
          availableModels = listOf("gpt-4.1-mini", "gpt-4o", "o4-mini"),
          lastStatusNote = "Add API key & test HTTPS connection",
        ),
        AiProviderConnection(
          providerId = "anthropic",
          displayName = "Anthropic Claude",
          endpointUrl = "https://api.anthropic.com/v1",
          selectedModel = "claude-sonnet-4",
          availableModels = listOf("claude-sonnet-4", "claude-3-7-sonnet", "claude-3-5-haiku"),
          lastStatusNote = "Add API key & test HTTPS connection",
        ),
        AiProviderConnection(
          providerId = "groq",
          displayName = "Groq Cloud",
          endpointUrl = "https://api.groq.com/openai/v1",
          selectedModel = "llama-3.3-70b-versatile",
          availableModels = listOf("llama-3.3-70b-versatile", "mixtral-8x7b-32768"),
          lastStatusNote = "Add API key & test HTTPS connection",
        ),
        AiProviderConnection(
          providerId = "openrouter",
          displayName = "OpenRouter",
          endpointUrl = "https://openrouter.ai/api/v1",
          selectedModel = "google/gemini-2.5-flash",
          availableModels = listOf("google/gemini-2.5-flash", "anthropic/claude-sonnet-4", "openai/gpt-4.1-mini"),
          lastStatusNote = "Add API key & test HTTPS connection",
        ),
        AiProviderConnection(
          providerId = "ollama",
          displayName = "Ollama / Custom OpenAI-Compatible",
          endpointUrl = "http://10.0.2.2:11434",
          selectedModel = "llama3.2",
          availableModels = listOf("llama3.2", "qwen2.5-coder", "mistral"),
          lastStatusNote = "Test local tunnel or HTTPS endpoint",
        ),
      )

    fun parseList(raw: String): List<AiProviderConnection> {
      val defaults = defaultCatalog()
      if (raw.isBlank() || raw == "[]") return defaults
      return runCatching {
        val arr = JSONArray(raw)
        val byId =
          buildMap {
            for (i in 0 until arr.length()) {
              val obj = arr.optJSONObject(i) ?: continue
              val id = obj.optString("providerId")
              if (id.isBlank()) continue
              val modelsArr = obj.optJSONArray("availableModels")
              val models =
                buildList {
                  if (modelsArr != null) {
                    for (m in 0 until modelsArr.length()) {
                      val v = modelsArr.optString(m)
                      if (v.isNotBlank()) add(v)
                    }
                  }
                }
              put(
                id,
                AiProviderConnection(
                  providerId = id,
                  displayName = obj.optString("displayName", id),
                  endpointUrl = obj.optString("endpointUrl"),
                  selectedModel = obj.optString("selectedModel"),
                  availableModels = models,
                  maskedKeyHint = obj.optString("maskedKeyHint"),
                  hasKey = obj.optBoolean("hasKey", false),
                  verified = obj.optBoolean("verified", false),
                  lastStatusNote = obj.optString("lastStatusNote", "Not tested"),
                  lastCheckedEpochMs = obj.optLong("lastCheckedEpochMs", 0L),
                ),
              )
            }
          }
        defaults.map { base ->
          val saved = byId[base.providerId] ?: return@map base
          base.copy(
            endpointUrl = saved.endpointUrl.ifBlank { base.endpointUrl },
            selectedModel = saved.selectedModel.ifBlank { base.selectedModel },
            maskedKeyHint = saved.maskedKeyHint,
            hasKey = saved.hasKey,
            verified = saved.verified,
            lastStatusNote = saved.lastStatusNote.ifBlank { base.lastStatusNote },
            lastCheckedEpochMs = saved.lastCheckedEpochMs,
          )
        }
      }.getOrDefault(defaults)
    }

    fun serializeList(list: List<AiProviderConnection>): String =
      JSONArray(list.map { it.toJson() }).toString()
  }
}

data class AiUsageStats(
  val totalRequests: Int = 0,
  val successfulRequests: Int = 0,
  val failedRequests: Int = 0,
  val totalLatencyMs: Long = 0L,
  val lastModelUsed: String = "",
  val perFeatureCounts: Map<String, Int> = emptyMap(),
  val perModelCounts: Map<String, Int> = emptyMap(),
) {
  val averageLatencyMs: Long
    get() = if (totalRequests <= 0) 0L else totalLatencyMs / totalRequests

  fun record(
    modelId: String,
    featureName: String,
    succeeded: Boolean,
    latencyMs: Long,
  ): AiUsageStats {
    val nextFeatures = perFeatureCounts.toMutableMap()
    nextFeatures[featureName] = (nextFeatures[featureName] ?: 0) + 1
    val nextModels = perModelCounts.toMutableMap()
    if (modelId.isNotBlank()) {
      nextModels[modelId] = (nextModels[modelId] ?: 0) + 1
    }
    return copy(
      totalRequests = totalRequests + 1,
      successfulRequests = successfulRequests + if (succeeded) 1 else 0,
      failedRequests = failedRequests + if (succeeded) 0 else 1,
      totalLatencyMs = totalLatencyMs + latencyMs.coerceAtLeast(0L),
      lastModelUsed = modelId.ifBlank { lastModelUsed },
      perFeatureCounts = nextFeatures,
      perModelCounts = nextModels,
    )
  }

  fun toJsonString(): String =
    JSONObject()
      .put("totalRequests", totalRequests)
      .put("successfulRequests", successfulRequests)
      .put("failedRequests", failedRequests)
      .put("totalLatencyMs", totalLatencyMs)
      .put("lastModelUsed", lastModelUsed)
      .put("perFeatureCounts", JSONObject(perFeatureCounts))
      .put("perModelCounts", JSONObject(perModelCounts))
      .toString()

  companion object {
    fun fromJsonString(raw: String): AiUsageStats {
      if (raw.isBlank() || raw == "{}") return AiUsageStats()
      return runCatching {
        val obj = JSONObject(raw)
        val featObj = obj.optJSONObject("perFeatureCounts")
        val featMap =
          buildMap {
            featObj?.keys()?.forEach { k -> put(k, featObj.optInt(k, 0)) }
          }
        val modObj = obj.optJSONObject("perModelCounts")
        val modMap =
          buildMap {
            modObj?.keys()?.forEach { k -> put(k, modObj.optInt(k, 0)) }
          }
        AiUsageStats(
          totalRequests = obj.optInt("totalRequests", 0),
          successfulRequests = obj.optInt("successfulRequests", 0),
          failedRequests = obj.optInt("failedRequests", 0),
          totalLatencyMs = obj.optLong("totalLatencyMs", 0L),
          lastModelUsed = obj.optString("lastModelUsed"),
          perFeatureCounts = featMap,
          perModelCounts = modMap,
        )
      }.getOrDefault(AiUsageStats())
    }
  }
}

data class AiPreferencesState(
  val defaultModelId: String = "gemini-3.8-flash",
  val fallbackModelId: String = "gemini-2.5-flash",
  val streamingEnabled: Boolean = true,
  val privacyRedactionEnabled: Boolean = true,
  val inlineAutoSuggest: Boolean = true,
)

data class ChromeBookmarkItem(
  val title: String,
  val url: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
) {
  companion object {
    fun defaults(): List<ChromeBookmarkItem> =
      listOf(
        ChromeBookmarkItem("Developer Android", "https://developer.android.com"),
        ChromeBookmarkItem("GitHub", "https://github.com"),
        ChromeBookmarkItem("Wikipedia", "https://en.m.wikipedia.org"),
        ChromeBookmarkItem("HTTPBin", "https://httpbin.org"),
        ChromeBookmarkItem("Example Domain", "https://example.com"),
      )

    fun parseList(raw: String): List<ChromeBookmarkItem> {
      if (raw.isBlank() || raw == "[]") return defaults()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url")
            if (url.isNotBlank()) {
              add(
                ChromeBookmarkItem(
                  title = obj.optString("title", url),
                  url = url,
                  createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                )
              )
            }
          }
        }.ifEmpty { defaults() }
      }.getOrDefault(defaults())
    }

    fun serializeList(list: List<ChromeBookmarkItem>): String =
      JSONArray(
        list.map {
          JSONObject()
            .put("title", it.title)
            .put("url", it.url)
            .put("createdAtEpochMs", it.createdAtEpochMs)
        }
      ).toString()
  }
}

data class ChromeHistoryItem(
  val title: String,
  val url: String,
  val visitedAtEpochMs: Long = System.currentTimeMillis(),
) {
  companion object {
    fun parseList(raw: String): List<ChromeHistoryItem> {
      if (raw.isBlank() || raw == "[]") return emptyList()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url")
            if (url.isNotBlank()) {
              add(
                ChromeHistoryItem(
                  title = obj.optString("title", url),
                  url = url,
                  visitedAtEpochMs = obj.optLong("visitedAtEpochMs", System.currentTimeMillis()),
                )
              )
            }
          }
        }
      }.getOrDefault(emptyList())
    }

    fun serializeList(list: List<ChromeHistoryItem>): String =
      JSONArray(
        list.take(40).map {
          JSONObject()
            .put("title", it.title)
            .put("url", it.url)
            .put("visitedAtEpochMs", it.visitedAtEpochMs)
        }
      ).toString()
  }
}

data class BrowserTaskStep(
  val id: String,
  val action: String,
  val targetDescription: String,
  val requiresConfirmation: Boolean = false,
  val status: String = "pending",
)

data class BrowserTaskPlan(
  val goal: String,
  val targetUrl: String,
  val steps: List<BrowserTaskStep>,
  val isRunning: Boolean = false,
  val isPaused: Boolean = false,
)
