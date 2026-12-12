package com.example.domain.engine

import com.example.data.catalog.IntegrationCatalog
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodeLegacyTarget
import com.example.domain.model.NodeParameterSpec
import com.example.domain.model.NodeParameterType
import com.example.domain.model.NodeSchemaDefinition
import com.example.domain.model.NodeSelectOption
import com.example.domain.model.NodeValidationRule
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import org.json.JSONObject

/**
 * Provides app-specific configuration schemas for [WorkflowNodeType.TRIGGER_APP_EVENT]
 * and [WorkflowNodeType.ACTION_APP] nodes, plus catalog-tailored titles and subtitles for
 * domain-specialized library nodes sharing a core runtime type.
 *
 * All legacy keys (`providerKey`, `credentialId`, `eventType`, `operation`, `body`, `summary`,
 * `samplePayload`, `headers`) are preserved verbatim for full backward compatibility with saved
 * workflows and Android Keystore runtime validation.
 */
object IntegrationNodeSchemaRegistry {

  private data class AppSchemaProfile(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val authHint: String,
    val triggerEvents: List<NodeSelectOption> = emptyList(),
    val triggerParams: List<NodeParameterSpec> = emptyList(),
    val triggerSamplePlaceholder: String = "{}",
    val actionEndpoints: List<NodeSelectOption> = emptyList(),
    val actionParams: List<NodeParameterSpec> = emptyList(),
    val actionBodyPlaceholder: String = "{}",
  )

  private val profiles: Map<String, AppSchemaProfile> =
    listOf(
      AppSchemaProfile(
        id = "youtube",
        displayName = "YouTube",
        subtitle = "Monitor channel uploads and comments or call YouTube Data API v3 endpoints.",
        authHint = "Connect a Google/YouTube OAuth credential (youtube.readonly / youtube.force-ssl).",
        triggerEvents =
          listOf(
            NodeSelectOption("new_video_published", "New Video Published", "Fires when a monitored channel publishes a video."),
            NodeSelectOption("new_comment", "New Comment", "Fires when a viewer posts a top-level comment."),
            NodeSelectOption("live_stream_started", "Live Stream Started", "Fires when a channel goes live."),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "channelId",
              label = "Channel ID or @Handle",
              type = NodeParameterType.TEXT,
              placeholder = "UC_x5XG1OV2P6uZZ5FSM9Ttw or @GoogleDevelopers",
              helperText = "Target YouTube channel to watch for subscribed events.",
              supportsExpressions = true,
              sectionTitle = "YouTube Trigger Filters",
            ),
            NodeParameterSpec(
              key = "visibilityScope",
              label = "Video Visibility Filter",
              type = NodeParameterType.SELECT,
              defaultValue = "public",
              options =
                listOf(
                  NodeSelectOption("public", "Public Only"),
                  NodeSelectOption("all", "Public & Unlisted"),
                ),
              sectionTitle = "YouTube Trigger Filters",
            ),
            NodeParameterSpec(
              key = "includeShorts",
              label = "Include YouTube Shorts",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
              isAdvanced = true,
            ),
          ),
        triggerSamplePlaceholder = """{"videoId":"dQw4w9WgXcQ","title":"New Release","channelId":"UC..."}""",
        actionEndpoints =
          listOf(
            NodeSelectOption(
              "https://www.googleapis.com/youtube/v3/videos?part=snippet,statistics&mine=true",
              "List Channel Videos",
            ),
            NodeSelectOption(
              "https://www.googleapis.com/youtube/v3/comments?part=snippet",
              "Reply to Comment",
            ),
            NodeSelectOption(
              "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&mine=true",
              "Fetch Channel Stats",
            ),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "channelId",
              label = "Channel ID",
              type = NodeParameterType.TEXT,
              placeholder = "UC_x5XG1OV2P6uZZ5FSM9Ttw",
              supportsExpressions = true,
              sectionTitle = "YouTube Parameters",
            ),
            NodeParameterSpec(
              key = "videoId",
              label = "Video ID",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.videoId }}",
              supportsExpressions = true,
              sectionTitle = "YouTube Parameters",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "gmail",
        displayName = "Gmail",
        subtitle = "Watch incoming Gmail threads or send authenticated emails via Gmail REST API.",
        authHint = "Connect a Google OAuth credential with gmail.readonly / gmail.send scopes.",
        triggerEvents =
          listOf(
            NodeSelectOption("new_email_received", "New Email Received", "Triggers when a new message lands in inbox."),
            NodeSelectOption("labeled_thread", "Labeled Thread", "Triggers when a specific label is applied."),
            NodeSelectOption("attachment_received", "Email With Attachment", "Triggers only for messages containing files."),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "labelFilter",
              label = "Mailbox Label",
              type = NodeParameterType.TEXT,
              defaultValue = "INBOX",
              placeholder = "INBOX, IMPORTANT, Support",
              sectionTitle = "Gmail Trigger Filters",
            ),
            NodeParameterSpec(
              key = "searchQuery",
              label = "Gmail Search Query",
              type = NodeParameterType.TEXT,
              placeholder = "is:unread from:alerts@example.com",
              supportsExpressions = true,
              sectionTitle = "Gmail Trigger Filters",
            ),
            NodeParameterSpec(
              key = "includeAttachments",
              label = "Include Attachment Metadata",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "false",
              isAdvanced = true,
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://gmail.googleapis.com/gmail/v1/users/me/messages/send", "Send Email"),
            NodeSelectOption("https://gmail.googleapis.com/gmail/v1/users/me/messages", "List Inbox Messages"),
            NodeSelectOption("https://gmail.googleapis.com/gmail/v1/users/me/drafts", "Create Draft"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "toEmail",
              label = "Recipient (To)",
              type = NodeParameterType.TEXT,
              placeholder = "team@example.com or {{ \$json.email }}",
              supportsExpressions = true,
              sectionTitle = "Gmail Message Fields",
            ),
            NodeParameterSpec(
              key = "subject",
              label = "Subject",
              type = NodeParameterType.TEXT,
              placeholder = "Workflow Notification",
              supportsExpressions = true,
              sectionTitle = "Gmail Message Fields",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "slack",
        displayName = "Slack",
        subtitle = "Listen for Slack workspace activity or dispatch messages via Slack Web API.",
        authHint = "Connect a Slack Bot Token (xoxb-) or Workspace OAuth credential.",
        triggerEvents =
          listOf(
            NodeSelectOption("new_channel_message", "New Channel Message"),
            NodeSelectOption("app_mention", "App Mention"),
            NodeSelectOption("reaction_added", "Reaction Added"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "channel",
              label = "Channel ID or #Name",
              type = NodeParameterType.TEXT,
              placeholder = "#alerts or C0123456789",
              supportsExpressions = true,
              sectionTitle = "Slack Trigger Filters",
            ),
            NodeParameterSpec(
              key = "ignoreBotMessages",
              label = "Ignore Bot Messages",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
              sectionTitle = "Slack Trigger Filters",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://slack.com/api/chat.postMessage", "Send Channel Message"),
            NodeSelectOption("https://slack.com/api/chat.update", "Update Message"),
            NodeSelectOption("https://slack.com/api/conversations.list", "List Channels"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "channel",
              label = "Target Channel",
              type = NodeParameterType.TEXT,
              placeholder = "#general or C0123456789",
              supportsExpressions = true,
              sectionTitle = "Slack Message Options",
            ),
            NodeParameterSpec(
              key = "threadTs",
              label = "Thread Timestamp (optional)",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.ts }}",
              supportsExpressions = true,
              isAdvanced = true,
            ),
          ),
        actionBodyPlaceholder = """{"channel":"#alerts","text":"{{ ${'$'}json.summary }}"}""",
      ),
      AppSchemaProfile(
        id = "telegram",
        displayName = "Telegram Bot",
        subtitle = "React to Telegram bot updates or broadcast formatted alerts via Bot API.",
        authHint = "Connect a Telegram Bot token issued by @BotFather.",
        triggerEvents =
          listOf(
            NodeSelectOption("bot_update_webhook", "Bot Update Webhook"),
            NodeSelectOption("command_message", "Command Message"),
            NodeSelectOption("callback_query", "Inline Button Callback"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "chatId",
              label = "Allowed Chat / Channel ID",
              type = NodeParameterType.TEXT,
              placeholder = "@alerts or -1001234567890",
              supportsExpressions = true,
              sectionTitle = "Telegram Trigger Filters",
            ),
            NodeParameterSpec(
              key = "commandPrefix",
              label = "Command Filter",
              type = NodeParameterType.TEXT,
              placeholder = "/status",
              sectionTitle = "Telegram Trigger Filters",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://api.telegram.org/bot{{ \$json.botToken }}/sendMessage", "Send Message"),
            NodeSelectOption("https://api.telegram.org/bot{{ \$json.botToken }}/sendDocument", "Send Document"),
            NodeSelectOption("https://api.telegram.org/bot{{ \$json.botToken }}/answerCallbackQuery", "Answer Callback"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "chatId",
              label = "Chat ID or @Channel",
              type = NodeParameterType.TEXT,
              placeholder = "@alerts or {{ \$json.chatId }}",
              supportsExpressions = true,
              sectionTitle = "Telegram Message Options",
            ),
            NodeParameterSpec(
              key = "parseMode",
              label = "Formatting Mode",
              type = NodeParameterType.SELECT,
              defaultValue = "MarkdownV2",
              options =
                listOf(
                  NodeSelectOption("MarkdownV2", "Markdown"),
                  NodeSelectOption("HTML", "HTML"),
                  NodeSelectOption("plain", "Plain Text"),
                ),
              sectionTitle = "Telegram Message Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "discord",
        displayName = "Discord",
        subtitle = "Respond to Discord server activity or post rich messages via Discord API.",
        authHint = "Connect a Discord Bot Token or Incoming Webhook secret.",
        triggerEvents =
          listOf(
            NodeSelectOption("server_message", "Server Message"),
            NodeSelectOption("webhook_event", "Webhook Event"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "guildId",
              label = "Server (Guild) ID",
              type = NodeParameterType.TEXT,
              placeholder = "123456789012345678",
              sectionTitle = "Discord Trigger Filters",
            ),
            NodeParameterSpec(
              key = "channelId",
              label = "Channel ID",
              type = NodeParameterType.TEXT,
              placeholder = "123456789012345678",
              sectionTitle = "Discord Trigger Filters",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://discord.com/api/v10/channels/{{ \$json.channelId }}/messages", "Post Channel Message"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "channelId",
              label = "Channel ID",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.channelId }}",
              supportsExpressions = true,
              sectionTitle = "Discord Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "github",
        displayName = "GitHub",
        subtitle = "Trigger on repository webhooks or execute GitHub REST API calls.",
        authHint = "Connect a fine-grained GitHub PAT or GitHub App token (repo, workflow).",
        triggerEvents =
          listOf(
            NodeSelectOption("pull_request.opened", "Pull Request Opened"),
            NodeSelectOption("push", "Git Push"),
            NodeSelectOption("issues.opened", "Issue Opened"),
            NodeSelectOption("release.published", "Release Published"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "repository",
              label = "Repository (owner/repo)",
              type = NodeParameterType.TEXT,
              placeholder = "octocat/hello-world",
              supportsExpressions = true,
              sectionTitle = "GitHub Trigger Filters",
            ),
            NodeParameterSpec(
              key = "branchFilter",
              label = "Branch Filter",
              type = NodeParameterType.TEXT,
              placeholder = "main",
              sectionTitle = "GitHub Trigger Filters",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://api.github.com/repos/{{ \$json.owner }}/{{ \$json.repo }}/issues", "Create Issue"),
            NodeSelectOption(
              "https://api.github.com/repos/{{ \$json.owner }}/{{ \$json.repo }}/issues/{{ \$json.number }}/comments",
              "Comment on Issue / PR",
            ),
            NodeSelectOption(
              "https://api.github.com/repos/{{ \$json.owner }}/{{ \$json.repo }}/dispatches",
              "Trigger Dispatch",
            ),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "repository",
              label = "Repository (owner/repo)",
              type = NodeParameterType.TEXT,
              placeholder = "owner/repo",
              supportsExpressions = true,
              sectionTitle = "GitHub Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "stripe",
        displayName = "Stripe",
        subtitle = "React to Stripe billing events or query Stripe REST resources securely.",
        authHint = "Connect a Stripe restricted/secret API key stored in Android Keystore.",
        triggerEvents =
          listOf(
            NodeSelectOption("payment_intent.succeeded", "Payment Succeeded"),
            NodeSelectOption("invoice.payment_failed", "Invoice Payment Failed"),
            NodeSelectOption("checkout.session.completed", "Checkout Completed"),
            NodeSelectOption("customer.subscription.deleted", "Subscription Cancelled"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "currencyFilter",
              label = "Currency Filter (optional)",
              type = NodeParameterType.TEXT,
              placeholder = "usd, eur, inr",
              sectionTitle = "Stripe Trigger Filters",
            ),
            NodeParameterSpec(
              key = "verifySignature",
              label = "Require Stripe Webhook Signature",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
              isAdvanced = true,
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://api.stripe.com/v1/customers", "List / Create Customer"),
            NodeSelectOption("https://api.stripe.com/v1/invoices", "List Invoices"),
            NodeSelectOption("https://api.stripe.com/v1/payment_links", "Create Payment Link"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "customerId",
              label = "Customer ID (optional)",
              type = NodeParameterType.TEXT,
              placeholder = "cus_...",
              supportsExpressions = true,
              sectionTitle = "Stripe Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "notion",
        displayName = "Notion",
        subtitle = "Watch Notion database updates or create/query pages via Notion API.",
        authHint = "Connect a Notion Internal Integration Secret or OAuth credential.",
        triggerEvents =
          listOf(
            NodeSelectOption("database_item_created", "Database Item Created"),
            NodeSelectOption("database_item_updated", "Database Item Updated"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "databaseId",
              label = "Database ID",
              type = NodeParameterType.TEXT,
              placeholder = "32-character Notion database ID",
              supportsExpressions = true,
              sectionTitle = "Notion Trigger Filters",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://api.notion.com/v1/pages", "Create Page"),
            NodeSelectOption("https://api.notion.com/v1/databases/{{ \$json.databaseId }}/query", "Query Database"),
            NodeSelectOption("https://api.notion.com/v1/search", "Search Workspace"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "databaseId",
              label = "Database ID",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.databaseId }}",
              supportsExpressions = true,
              sectionTitle = "Notion Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "google_sheets",
        displayName = "Google Sheets",
        subtitle = "Track new spreadsheet rows or read/append ranges using Google Sheets API v4.",
        authHint = "Connect a Google OAuth credential with spreadsheets scope.",
        triggerEvents =
          listOf(
            NodeSelectOption("row_added", "Row Added"),
            NodeSelectOption("row_updated", "Row Updated"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "spreadsheetId",
              label = "Spreadsheet ID",
              type = NodeParameterType.TEXT,
              placeholder = "1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms",
              supportsExpressions = true,
              sectionTitle = "Google Sheets Scope",
            ),
            NodeParameterSpec(
              key = "sheetRange",
              label = "Sheet Name / Range",
              type = NodeParameterType.TEXT,
              defaultValue = "Sheet1!A:Z",
              placeholder = "Sheet1!A:Z",
              sectionTitle = "Google Sheets Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption(
              "https://sheets.googleapis.com/v4/spreadsheets/{{ \$json.spreadsheetId }}/values/Sheet1!A1:append?valueInputOption=USER_ENTERED",
              "Append Sheet Row",
            ),
            NodeSelectOption(
              "https://sheets.googleapis.com/v4/spreadsheets/{{ \$json.spreadsheetId }}/values/Sheet1!A1:Z100",
              "Read Range",
            ),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "spreadsheetId",
              label = "Spreadsheet ID",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.spreadsheetId }}",
              supportsExpressions = true,
              sectionTitle = "Google Sheets Options",
            ),
            NodeParameterSpec(
              key = "sheetRange",
              label = "Sheet Range",
              type = NodeParameterType.TEXT,
              defaultValue = "Sheet1!A1:Z100",
              sectionTitle = "Google Sheets Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "google_calendar",
        displayName = "Google Calendar",
        subtitle = "Trigger on calendar bookings or create/list events via Calendar API v3.",
        authHint = "Connect a Google OAuth credential with calendar.events scope.",
        triggerEvents =
          listOf(
            NodeSelectOption("event_created", "Event Created"),
            NodeSelectOption("event_starting_soon", "Event Starting Soon"),
            NodeSelectOption("event_updated", "Event Updated"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "calendarId",
              label = "Calendar ID",
              type = NodeParameterType.TEXT,
              defaultValue = "primary",
              placeholder = "primary or team@group.calendar.google.com",
              sectionTitle = "Calendar Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://www.googleapis.com/calendar/v3/calendars/primary/events", "Create / List Events"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "calendarId",
              label = "Calendar ID",
              type = NodeParameterType.TEXT,
              defaultValue = "primary",
              sectionTitle = "Calendar Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "google_drive",
        displayName = "Google Drive",
        subtitle = "Watch Drive folder uploads or search and manage files via Drive API v3.",
        authHint = "Connect a Google OAuth credential with drive.file / drive.readonly scopes.",
        triggerEvents =
          listOf(
            NodeSelectOption("new_drive_file", "New Drive File"),
            NodeSelectOption("file_updated", "File Updated"),
            NodeSelectOption("folder_created", "Folder Created"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "folderId",
              label = "Folder ID (optional)",
              type = NodeParameterType.TEXT,
              placeholder = "root or Drive folder ID",
              supportsExpressions = true,
              sectionTitle = "Google Drive Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://www.googleapis.com/drive/v3/files", "Search / List Files"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "folderId",
              label = "Parent Folder ID",
              type = NodeParameterType.TEXT,
              placeholder = "root",
              supportsExpressions = true,
              sectionTitle = "Google Drive Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "hubspot",
        displayName = "HubSpot CRM",
        subtitle = "Sync contacts, deals, and engagements with HubSpot CRM API v3.",
        authHint = "Connect a HubSpot Private App Token or OAuth credential.",
        triggerEvents =
          listOf(
            NodeSelectOption("contact.creation", "Contact Created"),
            NodeSelectOption("deal.propertyChange", "Deal Stage Changed"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "objectType",
              label = "CRM Object Type",
              type = NodeParameterType.SELECT,
              defaultValue = "contacts",
              options =
                listOf(
                  NodeSelectOption("contacts", "Contacts"),
                  NodeSelectOption("deals", "Deals"),
                  NodeSelectOption("companies", "Companies"),
                ),
              sectionTitle = "HubSpot Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://api.hubapi.com/crm/v3/objects/contacts", "Create / List Contacts"),
            NodeSelectOption("https://api.hubapi.com/crm/v3/objects/deals", "Create / List Deals"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "objectType",
              label = "CRM Object",
              type = NodeParameterType.SELECT,
              defaultValue = "contacts",
              options =
                listOf(
                  NodeSelectOption("contacts", "Contacts"),
                  NodeSelectOption("deals", "Deals"),
                  NodeSelectOption("companies", "Companies"),
                ),
              sectionTitle = "HubSpot Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "jira",
        displayName = "Jira Cloud",
        subtitle = "Track Jira sprint issues or create and transition tickets via REST API v3.",
        authHint = "Connect an Atlassian API Token (Basic auth) or OAuth 2.0 credential.",
        triggerEvents =
          listOf(
            NodeSelectOption("jira:issue_created", "Issue Created"),
            NodeSelectOption("jira:issue_updated", "Status Transition / Updated"),
            NodeSelectOption("comment_created", "Comment Added"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "projectKey",
              label = "Project Key",
              type = NodeParameterType.TEXT,
              placeholder = "OPS, ENG",
              sectionTitle = "Jira Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://your-domain.atlassian.net/rest/api/3/issue", "Create Issue"),
            NodeSelectOption("https://your-domain.atlassian.net/rest/api/3/search/jql", "Search Issues"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "projectKey",
              label = "Project Key",
              type = NodeParameterType.TEXT,
              placeholder = "OPS",
              supportsExpressions = true,
              sectionTitle = "Jira Options",
            ),
            NodeParameterSpec(
              key = "issueType",
              label = "Issue Type",
              type = NodeParameterType.SELECT,
              defaultValue = "Task",
              options =
                listOf(
                  NodeSelectOption("Task", "Task"),
                  NodeSelectOption("Bug", "Bug"),
                  NodeSelectOption("Story", "Story"),
                ),
              sectionTitle = "Jira Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "linear",
        displayName = "Linear",
        subtitle = "Automate Linear issues and cycles via the Linear GraphQL API.",
        authHint = "Connect a Linear Personal API Key stored in Android Keystore.",
        triggerEvents =
          listOf(
            NodeSelectOption("issue_created", "Issue Created"),
            NodeSelectOption("cycle_updated", "Cycle Updated"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "teamKey",
              label = "Team Key",
              type = NodeParameterType.TEXT,
              placeholder = "ENG",
              sectionTitle = "Linear Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://api.linear.app/graphql", "Linear GraphQL Endpoint"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "teamKey",
              label = "Team Key",
              type = NodeParameterType.TEXT,
              placeholder = "ENG",
              supportsExpressions = true,
              sectionTitle = "Linear Options",
            ),
          ),
      ),
      AppSchemaProfile(
        id = "shopify",
        displayName = "Shopify",
        subtitle = "Handle Shopify order webhooks and Admin REST API updates.",
        authHint = "Connect a Shopify Admin API access token.",
        triggerEvents =
          listOf(
            NodeSelectOption("orders/create", "Order Created"),
            NodeSelectOption("orders/paid", "Order Paid"),
            NodeSelectOption("inventory_levels/update", "Inventory Updated"),
          ),
        triggerParams =
          listOf(
            NodeParameterSpec(
              key = "shopDomain",
              label = "Store Domain",
              type = NodeParameterType.TEXT,
              placeholder = "my-store.myshopify.com",
              sectionTitle = "Shopify Scope",
            ),
          ),
        actionEndpoints =
          listOf(
            NodeSelectOption("https://my-store.myshopify.com/admin/api/2025-01/orders.json", "List Orders"),
            NodeSelectOption("https://my-store.myshopify.com/admin/api/2025-01/inventory_levels/set.json", "Update Inventory"),
          ),
        actionParams =
          listOf(
            NodeParameterSpec(
              key = "shopDomain",
              label = "Store Domain",
              type = NodeParameterType.TEXT,
              placeholder = "my-store.myshopify.com",
              supportsExpressions = true,
              sectionTitle = "Shopify Options",
            ),
          ),
      ),
    ).associateBy { it.id }

  private val aliasMap: Map<String, String> =
    mapOf(
      "yt" to "youtube",
      "google_youtube" to "youtube",
      "email" to "gmail",
      "google_mail" to "gmail",
      "sheets" to "google_sheets",
      "spreadsheet" to "google_sheets",
      "google_workspace" to "google_sheets",
      "calendar" to "google_calendar",
      "gcal" to "google_calendar",
      "drive" to "google_drive",
      "gdrive" to "google_drive",
      "tg" to "telegram",
      "telegram_bot" to "telegram",
      "gh" to "github",
      "twitter" to "x_platform",
      "x" to "x_platform",
      "instagram" to "meta_graph",
      "facebook" to "meta_graph",
      "meta" to "meta_graph",
      "jira_cloud" to "jira",
    )

  private val labelKeywords: List<Pair<String, String>> =
    listOf(
      "youtube" to "youtube",
      "gmail" to "gmail",
      "telegram" to "telegram",
      "slack" to "slack",
      "discord" to "discord",
      "github" to "github",
      "stripe" to "stripe",
      "shopify" to "shopify",
      "notion" to "notion",
      "google sheets" to "google_sheets",
      "spreadsheet" to "google_sheets",
      "google calendar" to "google_calendar",
      "calendar" to "google_calendar",
      "google drive" to "google_drive",
      "hubspot" to "hubspot",
      "jira" to "jira",
      "linear" to "linear",
      "zendesk" to "zendesk",
      "pagerduty" to "pagerduty",
      "calendly" to "calendly",
      "typeform" to "typeform",
      "docusign" to "docusign",
    )

  fun resolveProviderId(
    rawIntegrationId: String,
    nodeLabel: String = "",
    configJson: String = "",
  ): String {
    val fromConfig =
      runCatching {
        if (configJson.trim().startsWith("{")) JSONObject(configJson).optString("providerKey").trim() else ""
      }.getOrDefault("")
    val explicit = fromConfig.ifBlank { rawIntegrationId.trim() }.lowercase()
    if (explicit.isNotEmpty()) {
      return aliasMap[explicit] ?: explicit
    }
    val lowerLabel = nodeLabel.lowercase()
    return labelKeywords.firstOrNull { (kw, _) -> lowerLabel.contains(kw) }?.second.orEmpty()
  }

  fun defaultTriggerEventFor(rawIntegrationId: String, nodeLabel: String = ""): String {
    val providerId = resolveProviderId(rawIntegrationId, nodeLabel)
    if (providerId.isEmpty()) return ""
    val lowerLabel = nodeLabel.lowercase()
    profiles[providerId]?.let { profile ->
      if (lowerLabel.contains("comment")) {
        profile.triggerEvents.firstOrNull { it.value.contains("comment", ignoreCase = true) }?.let { return it.value }
      }
      if (lowerLabel.contains("live")) {
        profile.triggerEvents.firstOrNull { it.value.contains("live", ignoreCase = true) }?.let { return it.value }
      }
      if (lowerLabel.contains("video")) {
        profile.triggerEvents.firstOrNull { it.value.contains("video", ignoreCase = true) }?.let { return it.value }
      }
      if (lowerLabel.contains("mention")) {
        profile.triggerEvents.firstOrNull { it.value.contains("mention", ignoreCase = true) }?.let { return it.value }
      }
      return profile.triggerEvents.firstOrNull()?.value.orEmpty()
    }
    catalogDefinitionFor(providerId)?.triggers?.firstOrNull()?.let { return slugify(it) }
    return ""
  }

  fun supportedProfileIds(): Set<String> = profiles.keys

  fun customizeSchema(
    base: NodeSchemaDefinition,
    node: WorkflowNode,
    providerOverride: String? = null,
    catalogItem: NodeCatalogItem? = null,
  ): NodeSchemaDefinition {
    if (base.nodeType != WorkflowNodeType.TRIGGER_APP_EVENT && base.nodeType != WorkflowNodeType.ACTION_APP) {
      return if (catalogItem != null && !catalogItem.name.equals(base.displayName, ignoreCase = true)) {
        base.copy(
          schemaId = "${base.schemaId}_${slugify(catalogItem.id)}",
          displayName = catalogItem.name,
          subtitle = catalogItem.description.ifBlank { base.subtitle },
        )
      } else {
        base
      }
    }

    val providerId =
      providerOverride?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.let { aliasMap[it] ?: it }
        ?: resolveProviderId(node.integrationId, node.label, node.configJson)
    if (providerId.isEmpty()) return base

    val profile = profiles[providerId]
    val catalogDef = catalogDefinitionFor(providerId)
    if (profile == null && catalogDef == null) return base

    val appName = profile?.displayName ?: catalogDef!!.name
    val appSubtitle =
      profile?.subtitle
        ?: listOf(catalogDef!!.summary, catalogDef.docsHint).filter { it.isNotBlank() }.joinToString(" ")
    val authHint =
      profile?.authHint
        ?: buildString {
          append("Connect a verified ${catalogDef!!.name} credential (${catalogDef.authType})")
          if (catalogDef.requiredScopes.isNotEmpty()) {
            append(" • scopes: ${catalogDef.requiredScopes.joinToString(", ")}")
          }
          append(".")
        }

    return when (base.nodeType) {
      WorkflowNodeType.TRIGGER_APP_EVENT -> {
        val eventOptions =
          profile?.triggerEvents?.takeIf { it.isNotEmpty() }
            ?: catalogDef?.triggers.orEmpty().map { label ->
              NodeSelectOption(value = slugify(label), label = label)
            }
        val extraParams = profile?.triggerParams.orEmpty()
        val updatedBaseParams =
          base.parameters.map { spec ->
            when (spec.key) {
              "providerKey" ->
                spec.copy(
                  defaultValue = providerId,
                  helperText = "Resolved integration: $appName. Edit to switch app-specific fields.",
                  sectionTitle = "$appName Trigger Setup",
                )
              "credentialId" ->
                spec.copy(
                  label = "Connected Account",
                  helperText = authHint,
                  sectionTitle = "$appName Trigger Setup",
                )
              "eventType" ->
                spec.copy(
                  type = if (eventOptions.isNotEmpty()) NodeParameterType.SELECT else NodeParameterType.TEXT,
                  options = eventOptions,
                  defaultValue = defaultTriggerEventFor(providerId, node.label).ifBlank { eventOptions.firstOrNull()?.value ?: spec.defaultValue },
                  placeholder = eventOptions.firstOrNull()?.value ?: spec.placeholder,
                  helperText = "Choose a $appName trigger event or enter a custom event identifier.",
                  sectionTitle = "$appName Trigger Setup",
                )
              "samplePayload" ->
                spec.copy(placeholder = profile?.triggerSamplePlaceholder ?: spec.placeholder)
              else -> spec
            }
          }
        val mergedParams = insertBeforeAdvanced(updatedBaseParams, extraParams)
        base.copy(
          schemaId = "schema_trigger_app_event_${slugify(providerId)}_v1",
          displayName = "$appName Trigger",
          subtitle = appSubtitle,
          parameters = mergedParams,
        )
      }

      WorkflowNodeType.ACTION_APP -> {
        val endpointOptions = profile?.actionEndpoints.orEmpty()
        val extraParams = profile?.actionParams.orEmpty()
        val catalogActionHint =
          if (endpointOptions.isEmpty() && catalogDef != null && catalogDef.actions.isNotEmpty()) {
            "Common actions: ${catalogDef.actions.joinToString(", ")}. Enter the HTTPS endpoint URL."
          } else {
            "Pick a $appName API endpoint preset or enter a custom HTTPS URL / {{ \$json.* }} expression."
          }
        val updatedBaseParams =
          base.parameters.map { spec ->
            when (spec.key) {
              "providerKey" ->
                spec.copy(
                  defaultValue = providerId,
                  helperText = "Resolved integration: $appName. Edit to switch app-specific fields.",
                  sectionTitle = "$appName Action Setup",
                )
              "credentialId" ->
                spec.copy(
                  label = "Credential Account",
                  helperText = authHint,
                  sectionTitle = "$appName Action Setup",
                )
              "operation" ->
                spec.copy(
                  type = if (endpointOptions.isNotEmpty()) NodeParameterType.SELECT else NodeParameterType.TEXT,
                  options = endpointOptions,
                  placeholder = endpointOptions.firstOrNull()?.value ?: spec.placeholder,
                  helperText = catalogActionHint,
                  sectionTitle = "$appName Action Setup",
                )
              "body" ->
                spec.copy(
                  placeholder = profile?.actionBodyPlaceholder ?: spec.placeholder,
                  sectionTitle = "$appName Action Setup",
                )
              else -> spec
            }
          }
        val mergedParams = insertBeforeAdvanced(updatedBaseParams, extraParams)
        base.copy(
          schemaId = "schema_action_app_${slugify(providerId)}_v1",
          displayName = "$appName Action",
          subtitle = appSubtitle,
          parameters = mergedParams,
        )
      }

      else -> base
    }
  }

  private fun catalogDefinitionFor(providerId: String): IntegrationDefinition? =
    IntegrationCatalog.integrations.firstOrNull { it.id.equals(providerId, ignoreCase = true) }

  private fun insertBeforeAdvanced(
    baseParams: List<NodeParameterSpec>,
    extras: List<NodeParameterSpec>,
  ): List<NodeParameterSpec> {
    if (extras.isEmpty()) return baseParams
    val existingKeys = baseParams.map { it.key }.toSet()
    val uniqueBasicExtras = extras.filter { !it.isAdvanced && it.key !in existingKeys }
    val uniqueAdvancedExtras = extras.filter { it.isAdvanced && it.key !in existingKeys }
    val basic = baseParams.filterNot { it.isAdvanced }
    val advanced = baseParams.filter { it.isAdvanced }
    return basic + uniqueBasicExtras + uniqueAdvancedExtras + advanced
  }

  private fun slugify(raw: String): String =
    raw.trim()
      .lowercase()
      .replace(Regex("[^a-z0-9._/-]+"), "_")
      .trim('_')
      .ifBlank { "custom" }
}
