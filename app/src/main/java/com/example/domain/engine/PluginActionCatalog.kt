package com.example.domain.engine

import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.PluginActionFieldSpec
import com.example.domain.model.RegisteredPluginActionSpec
import java.util.Locale

/**
 * Curated official HTTPS REST/GraphQL/XRPC action catalogs (Read & Write) for all 31 App Plugin
 * Store integrations. Every endpoint maps to the provider's official documented API route.
 */
object PluginActionCatalog {

  fun defaultHeadersFor(pluginId: String): String =
    when (pluginId.trim().lowercase(Locale.US)) {
      "github" -> "Accept: application/vnd.github+json\nX-GitHub-Api-Version: 2022-11-28"
      "notion" -> "Notion-Version: 2022-06-28\nContent-Type: application/json"
      "slack" -> "Content-Type: application/json; charset=utf-8"
      "linkedin" -> "X-Restli-Protocol-Version: 2.0.0\nContent-Type: application/json"
      "pagerduty" -> "Accept: application/vnd.pagerduty+json;version=2\nContent-Type: application/json"
      "stripe" -> "Accept: application/json"
      "gmail", "google_drive", "google_workspace", "youtube", "discord", "telegram",
      "meta_graph", "x_platform", "tiktok", "bluesky", "mastodon",
      "jira", "linear", "hubspot", "shopify", "zendesk", "calendly",
      "typeform", "docusign", "openai", "pinecone", "postgres", "http_custom" ->
        "Content-Type: application/json"
      else -> ""
    }

  fun actionsFor(def: IntegrationDefinition): List<RegisteredPluginActionSpec>? =
    when (def.id.lowercase(Locale.US)) {
      "github" -> githubActions(def)
      "gmail" -> gmailActions(def)
      "slack" -> slackActions(def)
      "discord" -> discordActions(def)
      "telegram" -> telegramActions(def)
      "notion" -> notionActions(def)
      else ->
        PluginActionCatalogGoogleAndSocial.actionsFor(def)
          ?: PluginActionCatalogBusinessAndInfra.actionsFor(def)
    }

  internal fun spec(
    def: IntegrationDefinition,
    id: String,
    name: String,
    description: String,
    method: String,
    endpoint: String,
    isReadOnly: Boolean,
    scopes: List<String>,
    fields: List<PluginActionFieldSpec> = emptyList(),
    outputs: List<String> = emptyList(),
  ): RegisteredPluginActionSpec =
    RegisteredPluginActionSpec(
      pluginId = def.id,
      pluginName = def.name,
      actionId = id,
      actionName = name,
      description = description,
      requiredScopes = scopes,
      isReadOnly = isReadOnly,
      requiresExplicitApproval = !isReadOnly,
      httpMethod = method,
      endpointTemplate = endpoint,
      inputSchema = fields,
      outputKeys = outputs,
      availability = def.availability,
      synonyms = listOf(name, id, name.lowercase(Locale.US).replace(" ", "_")),
    )

  internal fun f(
    key: String,
    label: String,
    required: Boolean = true,
    hint: String = "",
    type: String = "text",
  ) = PluginActionFieldSpec(key = key, label = label, type = type, required = required, hint = hint)

  private fun githubActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val owner = f("owner", "Repository Owner", true, "e.g. octocat")
    val repo = f("repo", "Repository Name", true, "e.g. hello-world")
    val readScopes = listOf("repo")
    val writeScopes = listOf("repo")
    val workflowScopes = listOf("repo", "workflow")
    return listOf(
      // Read actions (15)
      spec(
        def, "github_list_repos", "List repositories",
        "List repositories for the authenticated GitHub user sorted by most recently updated.",
        "GET", "https://api.github.com/user/repos?sort=updated&per_page=20", true, readScopes,
        listOf(f("per_page", "Page size", false, "Default 20", "number")),
      ),
      spec(
        def, "github_search_repos", "Search repositories",
        "Search GitHub repositories matching a query string.",
        "GET", "https://api.github.com/search/repositories?q={{${'$'}json.query}}&per_page=10", true, readScopes,
        listOf(f("query", "Search Query", true, "e.g. user:octocat android")),
      ),
      spec(
        def, "github_get_repo", "Get repository",
        "Fetch repository metadata, default branch, stars, and visibility.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}", true, readScopes,
        listOf(owner, repo),
      ),
      spec(
        def, "github_list_branches", "List branches",
        "List branch names and latest commit SHAs in a repository.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/branches", true, readScopes,
        listOf(owner, repo),
      ),
      spec(
        def, "github_get_commit", "Get commit",
        "Fetch detailed commit message, author, stats, and file patches by SHA.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/commits/{{${'$'}json.ref}}", true, readScopes,
        listOf(owner, repo, f("ref", "Commit SHA or Branch", true, "e.g. main")),
      ),
      spec(
        def, "github_list_commits", "List commits",
        "Fetch the latest commits on a repository or branch.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/commits?per_page=15", true, readScopes,
        listOf(owner, repo, f("sha", "Branch or SHA", false, "Optional branch name")),
      ),
      spec(
        def, "github_compare_commits", "Compare commits",
        "Compare two branches, tags, or commit SHAs and inspect changed files.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/compare/{{${'$'}json.base}}...{{${'$'}json.head}}", true, readScopes,
        listOf(owner, repo, f("base", "Base Ref", true, "e.g. main"), f("head", "Head Ref", true, "e.g. feature/login")),
      ),
      spec(
        def, "github_fetch_file", "Fetch file contents",
        "Read a file or directory listing from a repository path.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/contents/{{${'$'}json.path}}", true, readScopes,
        listOf(owner, repo, f("path", "File Path", true, "e.g. README.md or src/Main.kt")),
      ),
      spec(
        def, "github_search_code", "Search code",
        "Search source code across accessible GitHub repositories.",
        "GET", "https://api.github.com/search/code?q={{${'$'}json.query}}&per_page=15", true, readScopes,
        listOf(f("query", "Code Query", true, "e.g. repo:octocat/hello-world main")),
      ),
      spec(
        def, "github_list_issues", "List issues",
        "List open, closed, or all issues filed in a repository.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues?state=open&per_page=20", true, readScopes,
        listOf(owner, repo, f("state", "State", false, "open, closed, or all")),
      ),
      spec(
        def, "github_list_issue_comments", "List issue comments",
        "Fetch comments posted on a GitHub issue or pull request.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/comments", true, readScopes,
        listOf(owner, repo, f("issueNumber", "Issue or PR Number", true, "e.g. 12", "number")),
      ),
      spec(
        def, "github_list_prs", "List pull requests",
        "List pull requests with author, branch, and status details.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/pulls?state=open&per_page=20", true, readScopes,
        listOf(owner, repo, f("state", "State", false, "open, closed, or all")),
      ),
      spec(
        def, "github_get_pr_files", "Get pull request files",
        "Inspect changed files and patch diffs for a specific pull request.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/pulls/{{${'$'}json.pullNumber}}/files", true, readScopes,
        listOf(owner, repo, f("pullNumber", "PR Number", true, "e.g. 42", "number")),
      ),
      spec(
        def, "github_list_workflow_runs", "List workflow runs",
        "List recent GitHub Actions workflow runs and build statuses.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/actions/runs?per_page=15", true, workflowScopes,
        listOf(owner, repo),
      ),
      spec(
        def, "github_list_releases", "List releases",
        "List published repository releases, tags, and release notes.",
        "GET", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/releases?per_page=15", true, readScopes,
        listOf(owner, repo),
      ),
      // Write actions (20)
      spec(
        def, "github_create_issue", "Create issue",
        "Open a new GitHub issue with title and markdown body.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues", false, writeScopes,
        listOf(owner, repo, f("title", "Title", true, "Bug report title"), f("body", "Body", false, "Markdown description")),
      ),
      spec(
        def, "github_update_issue", "Update issue",
        "Edit an existing issue title, body, or state (open/closed).",
        "PATCH", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}", false, writeScopes,
        listOf(owner, repo, f("issueNumber", "Issue Number", true, "e.g. 12", "number"), f("title", "Title", false), f("body", "Body", false), f("state", "State", false, "open or closed")),
      ),
      spec(
        def, "github_add_issue_comment", "Add comment to issue",
        "Post a markdown comment on an issue or pull request.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/comments", false, writeScopes,
        listOf(owner, repo, f("issueNumber", "Issue or PR Number", true, "e.g. 12", "number"), f("body", "Comment", true, "Markdown text")),
      ),
      spec(
        def, "github_update_issue_comment", "Update issue comment",
        "Edit the markdown body of an existing issue or PR comment.",
        "PATCH", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/comments/{{${'$'}json.commentId}}", false, writeScopes,
        listOf(owner, repo, f("commentId", "Comment ID", true, "Numeric comment ID", "number"), f("body", "Updated Comment", true)),
      ),
      spec(
        def, "github_add_issue_labels", "Add issue labels",
        "Attach one or more labels to an issue or pull request.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/labels", false, writeScopes,
        listOf(owner, repo, f("issueNumber", "Issue Number", true, "e.g. 12", "number"), f("labels", "Labels (JSON array)", true, "[\"bug\",\"priority\"]")),
      ),
      spec(
        def, "github_add_issue_assignees", "Add issue assignees",
        "Assign GitHub usernames to an issue or pull request.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/assignees", false, writeScopes,
        listOf(owner, repo, f("issueNumber", "Issue Number", true, "e.g. 12", "number"), f("assignees", "Assignees (JSON array)", true, "[\"octocat\"]")),
      ),
      spec(
        def, "github_lock_issue", "Lock issue conversation",
        "Lock an issue or pull request conversation thread.",
        "PUT", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/lock", false, writeScopes,
        listOf(owner, repo, f("issueNumber", "Issue Number", true, "e.g. 12", "number"), f("lock_reason", "Reason", false, "off-topic, too heated, resolved, or spam")),
      ),
      spec(
        def, "github_unlock_issue", "Unlock issue conversation",
        "Unlock a previously locked issue or pull request conversation.",
        "DELETE", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/lock", false, writeScopes,
        listOf(owner, repo, f("issueNumber", "Issue Number", true, "e.g. 12", "number")),
      ),
      spec(
        def, "github_add_comment_reaction", "Add reaction to issue comment",
        "Add an emoji reaction (+1, heart, rocket, eyes, etc.) to an issue comment.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/comments/{{${'$'}json.commentId}}/reactions", false, writeScopes,
        listOf(owner, repo, f("commentId", "Comment ID", true, "Numeric ID", "number"), f("content", "Reaction", true, "+1, -1, laugh, confused, heart, hooray, rocket, eyes")),
      ),
      spec(
        def, "github_create_pr", "Create pull request",
        "Open a pull request comparing a head branch into a base branch.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/pulls", false, writeScopes,
        listOf(owner, repo, f("title", "Title", true), f("head", "Head Branch", true, "e.g. feature/fix"), f("base", "Base Branch", true, "e.g. main"), f("body", "Description", false)),
      ),
      spec(
        def, "github_update_pr", "Update pull request",
        "Update a pull request title, body, or open/closed state.",
        "PATCH", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/pulls/{{${'$'}json.pullNumber}}", false, writeScopes,
        listOf(owner, repo, f("pullNumber", "PR Number", true, "e.g. 42", "number"), f("title", "Title", false), f("body", "Description", false), f("state", "State", false, "open or closed")),
      ),
      spec(
        def, "github_merge_pr", "Merge pull request",
        "Merge an open pull request using merge, squash, or rebase strategy.",
        "PUT", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/pulls/{{${'$'}json.pullNumber}}/merge", false, writeScopes,
        listOf(owner, repo, f("pullNumber", "PR Number", true, "e.g. 42", "number"), f("merge_method", "Merge Method", false, "merge, squash, or rebase"), f("commit_title", "Commit Title", false)),
      ),
      spec(
        def, "github_add_pr_review", "Add review to PR",
        "Submit a review comment (COMMENT, APPROVE, or REQUEST_CHANGES) on a PR.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/pulls/{{${'$'}json.pullNumber}}/reviews", false, writeScopes,
        listOf(owner, repo, f("pullNumber", "PR Number", true, "e.g. 42", "number"), f("body", "Review Summary", true), f("event", "Event", true, "COMMENT, APPROVE, or REQUEST_CHANGES")),
      ),
      spec(
        def, "github_add_pr_reaction", "Add reaction to PR",
        "Add an emoji reaction to a pull request body.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.pullNumber}}/reactions", false, writeScopes,
        listOf(owner, repo, f("pullNumber", "PR Number", true, "e.g. 42", "number"), f("content", "Reaction", true, "+1, heart, rocket, hooray, eyes")),
      ),
      spec(
        def, "github_create_or_update_file", "Create or update file",
        "Create a new file or commit rewritten content to an existing file (pass current sha when updating).",
        "PUT", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/contents/{{${'$'}json.path}}", false, writeScopes,
        listOf(owner, repo, f("path", "File Path", true, "e.g. README.md"), f("message", "Commit Message", true, "Update README"), f("content", "File Content (plain text)", true), f("sha", "Existing File SHA", false, "Required when updating existing file"), f("branch", "Branch", false, "Optional branch name")),
      ),
      spec(
        def, "github_delete_file", "Delete file",
        "Remove a file from a repository branch with a commit message and blob SHA.",
        "DELETE", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/contents/{{${'$'}json.path}}", false, writeScopes,
        listOf(owner, repo, f("path", "File Path", true, "e.g. docs/old.md"), f("message", "Commit Message", true, "Remove obsolete file"), f("sha", "File SHA", true), f("branch", "Branch", false)),
      ),
      spec(
        def, "github_create_branch", "Create branch",
        "Create a new Git reference (branch) pointing to an existing commit SHA.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/git/refs", false, writeScopes,
        listOf(owner, repo, f("ref", "Full Ref Name", true, "refs/heads/my-branch"), f("sha", "Base Commit SHA", true)),
      ),
      spec(
        def, "github_update_ref", "Update ref",
        "Move a Git branch or tag reference to a new commit SHA.",
        "PATCH", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/git/refs/{{${'$'}json.ref}}", false, writeScopes,
        listOf(owner, repo, f("ref", "Ref Path", true, "e.g. heads/main"), f("sha", "Target Commit SHA", true), f("force", "Force Update", false, "true or false")),
      ),
      spec(
        def, "github_trigger_workflow", "Trigger workflow dispatch",
        "Manually dispatch a GitHub Actions workflow on a target branch or tag.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/actions/workflows/{{${'$'}json.workflowId}}/dispatches", false, workflowScopes,
        listOf(owner, repo, f("workflowId", "Workflow File or ID", true, "e.g. deploy.yml"), f("ref", "Branch or Tag", true, "e.g. main"), f("inputs", "Inputs JSON", false)),
      ),
      spec(
        def, "github_rerun_failed_jobs", "Rerun failed workflow jobs",
        "Re-run only the failed jobs inside a GitHub Actions workflow run.",
        "POST", "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/actions/runs/{{${'$'}json.runId}}/rerun-failed-jobs", false, workflowScopes,
        listOf(owner, repo, f("runId", "Workflow Run ID", true, "Numeric run ID", "number")),
      ),
    )
  }

  private fun gmailActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("gmail.readonly")
    val send = listOf("gmail.readonly", "gmail.send")
    return listOf(
      // Read (7)
      spec(def, "gmail_list_messages", "Read inbox messages", "List the latest messages in your Gmail inbox.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=10", true, read),
      spec(def, "gmail_search_messages", "Search emails", "Search Gmail messages using Gmail search syntax.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/messages?q={{${'$'}json.query}}&maxResults=10", true, read, listOf(f("query", "Search Query", true, "e.g. is:unread from:boss"))),
      spec(def, "gmail_get_message", "Get email details", "Fetch the headers and snippet/body of a specific email message by ID.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/messages/{{${'$'}json.messageId}}?format=full", true, read, listOf(f("messageId", "Message ID", true))),
      spec(def, "gmail_list_threads", "List email threads", "List recent conversation threads in Gmail.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/threads?maxResults=10", true, read),
      spec(def, "gmail_get_thread", "Get email thread", "Retrieve all messages inside a Gmail conversation thread.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/threads/{{${'$'}json.threadId}}", true, read, listOf(f("threadId", "Thread ID", true))),
      spec(def, "gmail_list_drafts", "List drafts", "List saved Gmail draft messages.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/drafts?maxResults=10", true, read),
      spec(def, "gmail_list_labels", "List labels", "List all mailbox labels and folders.", "GET", "https://gmail.googleapis.com/gmail/v1/users/me/labels", true, read),
      // Write (7)
      spec(def, "gmail_create_draft", "Create draft", "Save a drafted or rewritten email in Gmail without sending it.", "POST", "https://gmail.googleapis.com/gmail/v1/users/me/drafts", false, send, listOf(f("to", "Recipient Email", true), f("subject", "Subject", true), f("body", "Message Body", true))),
      spec(def, "gmail_update_draft", "Update draft", "Replace the recipient, subject, or body of an existing Gmail draft.", "PUT", "https://gmail.googleapis.com/gmail/v1/users/me/drafts/{{${'$'}json.draftId}}", false, send, listOf(f("draftId", "Draft ID", true), f("to", "Recipient Email", true), f("subject", "Subject", true), f("body", "Message Body", true))),
      spec(def, "gmail_send_draft", "Send draft", "Send an existing saved Gmail draft by its draft ID.", "POST", "https://gmail.googleapis.com/gmail/v1/users/me/drafts/send", false, send, listOf(f("id", "Draft ID", true))),
      spec(def, "gmail_send_email", "Send Email", "Send an email from the connected Gmail account.", "POST", "https://gmail.googleapis.com/gmail/v1/users/me/messages/send", false, send, listOf(f("to", "Recipient Email", true), f("subject", "Subject", true), f("body", "Message Body", true))),
      spec(def, "gmail_modify_labels", "Modify email labels", "Add or remove labels on a Gmail message.", "POST", "https://gmail.googleapis.com/gmail/v1/users/me/messages/{{${'$'}json.messageId}}/modify", false, send, listOf(f("messageId", "Message ID", true), f("addLabelIds", "Add Labels", false), f("removeLabelIds", "Remove Labels", false))),
      spec(def, "gmail_trash_message", "Move email to trash", "Move a specific Gmail message to the Trash folder.", "POST", "https://gmail.googleapis.com/gmail/v1/users/me/messages/{{${'$'}json.messageId}}/trash", false, send, listOf(f("messageId", "Message ID", true))),
      spec(def, "gmail_create_label", "Create mailbox label", "Create a new custom label to organize Gmail messages.", "POST", "https://gmail.googleapis.com/gmail/v1/users/me/labels", false, send, listOf(f("name", "Label Name", true, "e.g. Invoices/2026"))),
    )
  }

  private fun slackActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("channels:read")
    val write = listOf("chat:write", "channels:read")
    return listOf(
      // Read (7)
      spec(def, "slack_list_channels", "List channels", "List public and accessible workspace Slack channels.", "GET", "https://slack.com/api/conversations.list?limit=30", true, read),
      spec(def, "slack_get_channel_info", "Get channel info", "Fetch topic, purpose, and member count for a Slack channel.", "GET", "https://slack.com/api/conversations.info?channel={{${'$'}json.channel}}", true, read, listOf(f("channel", "Channel ID", true, "e.g. C0123456789"))),
      spec(def, "slack_read_history", "Read channel history", "Fetch recent messages posted in a Slack channel.", "GET", "https://slack.com/api/conversations.history?channel={{${'$'}json.channel}}&limit=20", true, read, listOf(f("channel", "Channel ID", true, "e.g. C0123456789"))),
      spec(def, "slack_read_thread", "Read thread replies", "Fetch all replies inside a Slack message thread.", "GET", "https://slack.com/api/conversations.replies?channel={{${'$'}json.channel}}&ts={{${'$'}json.ts}}", true, read, listOf(f("channel", "Channel ID", true), f("ts", "Parent Timestamp", true))),
      spec(def, "slack_search_messages", "Search messages", "Search workspace messages matching a keyword query.", "GET", "https://slack.com/api/search.messages?query={{${'$'}json.query}}&count=15", true, read, listOf(f("query", "Search Query", true))),
      spec(def, "slack_list_users", "List workspace users", "Retrieve member names and IDs in the connected Slack workspace.", "GET", "https://slack.com/api/users.list?limit=50", true, read),
      spec(def, "slack_get_user_profile", "Get user profile", "Fetch display name, title, and status for a Slack member.", "GET", "https://slack.com/api/users.profile.get?user={{${'$'}json.user}}", true, read, listOf(f("user", "User ID", true, "e.g. U0123456789"))),
      // Write (7)
      spec(def, "slack_post_message", "Send channel message", "Post a message to a Slack channel or DM.", "POST", "https://slack.com/api/chat.postMessage", false, write, listOf(f("channel", "Channel ID", true, "e.g. C0123456789"), f("text", "Message Text", true))),
      spec(def, "slack_reply_thread", "Reply in thread", "Reply inside an existing Slack message thread.", "POST", "https://slack.com/api/chat.postMessage", false, write, listOf(f("channel", "Channel ID", true), f("thread_ts", "Thread Timestamp", true), f("text", "Reply Text", true))),
      spec(def, "slack_update_message", "Update message", "Replace the text of an existing Slack message.", "POST", "https://slack.com/api/chat.update", false, write, listOf(f("channel", "Channel ID", true), f("ts", "Message Timestamp", true), f("text", "Updated Text", true))),
      spec(def, "slack_delete_message", "Delete message", "Delete a message from a Slack channel.", "POST", "https://slack.com/api/chat.delete", false, write, listOf(f("channel", "Channel ID", true), f("ts", "Message Timestamp", true))),
      spec(def, "slack_add_reaction", "Add reaction", "Add an emoji reaction to a Slack message.", "POST", "https://slack.com/api/reactions.add", false, write, listOf(f("channel", "Channel ID", true), f("timestamp", "Message Timestamp", true), f("name", "Emoji Name", true, "e.g. thumbsup"))),
      spec(def, "slack_remove_reaction", "Remove reaction", "Remove an emoji reaction from a Slack message.", "POST", "https://slack.com/api/reactions.remove", false, write, listOf(f("channel", "Channel ID", true), f("timestamp", "Message Timestamp", true), f("name", "Emoji Name", true, "e.g. thumbsup"))),
      spec(def, "slack_pin_message", "Pin message", "Pin an important message to a Slack channel.", "POST", "https://slack.com/api/pins.add", false, write, listOf(f("channel", "Channel ID", true), f("timestamp", "Message Timestamp", true))),
    )
  }

  private fun discordActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      // Read (4)
      spec(def, "discord_read_messages", "Read channel messages", "Fetch recent messages from a Discord text channel.", "GET", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages?limit=20", true, scopes, listOf(f("channelId", "Channel ID", true))),
      spec(def, "discord_get_channel", "Get channel info", "Fetch Discord channel title, topic, and metadata.", "GET", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}", true, scopes, listOf(f("channelId", "Channel ID", true))),
      spec(def, "discord_list_guild_channels", "List server channels", "List text, voice, and forum channels in a Discord server.", "GET", "https://discord.com/api/v10/guilds/{{${'$'}json.guildId}}/channels", true, scopes, listOf(f("guildId", "Server (Guild) ID", true))),
      spec(def, "discord_get_current_user", "Get current bot user", "Fetch profile details for the connected Discord bot user.", "GET", "https://discord.com/api/v10/users/@me", true, scopes),
      // Write (6)
      spec(def, "discord_post_message", "Post channel message", "Send a text message to a Discord channel.", "POST", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages", false, scopes, listOf(f("channelId", "Channel ID", true), f("content", "Message Content", true))),
      spec(def, "discord_send_embed", "Send webhook embed", "Post a structured embed payload to a Discord channel.", "POST", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages", false, scopes, listOf(f("channelId", "Channel ID", true), f("content", "Message", false), f("embeds", "Embeds JSON Array", true))),
      spec(def, "discord_edit_message", "Edit message", "Edit the content of an existing Discord message.", "PATCH", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages/{{${'$'}json.messageId}}", false, scopes, listOf(f("channelId", "Channel ID", true), f("messageId", "Message ID", true), f("content", "New Content", true))),
      spec(def, "discord_delete_message", "Delete message", "Delete a message from a Discord text channel.", "DELETE", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages/{{${'$'}json.messageId}}", false, scopes, listOf(f("channelId", "Channel ID", true), f("messageId", "Message ID", true))),
      spec(def, "discord_add_reaction", "Add reaction", "React to a Discord message with a URL-encoded emoji.", "PUT", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages/{{${'$'}json.messageId}}/reactions/{{${'$'}json.emoji}}/@me", false, scopes, listOf(f("channelId", "Channel ID", true), f("messageId", "Message ID", true), f("emoji", "Emoji", true, "e.g. %F0%9F%91%8D"))),
      spec(def, "discord_create_thread", "Create thread", "Start a new discussion thread inside a Discord channel.", "POST", "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/threads", false, scopes, listOf(f("channelId", "Channel ID", true), f("name", "Thread Name", true))),
    )
  }

  private fun telegramActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("bot:getUpdates")
    val write = def.requiredScopes
    return listOf(
      // Read (4)
      spec(def, "telegram_get_me", "Get bot info", "Verify the connected Telegram bot profile.", "GET", "https://api.telegram.org/bot/getMe", true, read),
      spec(def, "telegram_get_updates", "Fetch recent updates", "Read incoming bot messages and updates.", "GET", "https://api.telegram.org/bot/getUpdates?limit=20", true, read),
      spec(def, "telegram_get_chat", "Get chat info", "Retrieve title, type, and description of a Telegram chat or channel.", "GET", "https://api.telegram.org/bot/getChat?chat_id={{${'$'}json.chat_id}}", true, read, listOf(f("chat_id", "Chat ID", true, "e.g. -1001234567890"))),
      spec(def, "telegram_get_member_count", "Get chat member count", "Count total subscribers or members in a Telegram group or channel.", "GET", "https://api.telegram.org/bot/getChatMemberCount?chat_id={{${'$'}json.chat_id}}", true, read, listOf(f("chat_id", "Chat ID", true))),
      // Write (6)
      spec(def, "telegram_send_message", "Send message", "Send a text message to a Telegram chat ID.", "POST", "https://api.telegram.org/bot/sendMessage", false, write, listOf(f("chat_id", "Chat ID", true), f("text", "Message Text", true))),
      spec(def, "telegram_edit_message", "Edit message text", "Update the text of a previously sent Telegram bot message.", "POST", "https://api.telegram.org/bot/editMessageText", false, write, listOf(f("chat_id", "Chat ID", true), f("message_id", "Message ID", true, "", "number"), f("text", "Updated Text", true))),
      spec(def, "telegram_delete_message", "Delete message", "Delete a message from a Telegram chat.", "POST", "https://api.telegram.org/bot/deleteMessage", false, write, listOf(f("chat_id", "Chat ID", true), f("message_id", "Message ID", true, "", "number"))),
      spec(def, "telegram_send_photo", "Send photo", "Send an image URL or file ID with optional caption to a chat.", "POST", "https://api.telegram.org/bot/sendPhoto", false, write, listOf(f("chat_id", "Chat ID", true), f("photo", "Photo URL or File ID", true), f("caption", "Caption", false))),
      spec(def, "telegram_send_document", "Send document", "Send a document URL or file ID to a Telegram chat.", "POST", "https://api.telegram.org/bot/sendDocument", false, write, listOf(f("chat_id", "Chat ID", true), f("document", "Document URL", true), f("caption", "Caption", false))),
      spec(def, "telegram_answer_callback", "Answer callback query", "Send an acknowledgement or alert to an inline keyboard tap.", "POST", "https://api.telegram.org/bot/answerCallbackQuery", false, write, listOf(f("callback_query_id", "Callback Query ID", true), f("text", "Notification Text", false))),
    )
  }

  private fun notionActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("read_content")
    val write = listOf("read_content", "insert_content", "update_content")
    return listOf(
      // Read (6)
      spec(def, "notion_search", "Search workspace", "Search Notion pages and databases accessible to the integration.", "POST", "https://api.notion.com/v1/search", true, read, listOf(f("query", "Search Query", false, "Optional title query"))),
      spec(def, "notion_query_database", "Query database", "Query entries from a Notion database by ID.", "POST", "https://api.notion.com/v1/databases/{{${'$'}json.databaseId}}/query", true, read, listOf(f("databaseId", "Database ID", true))),
      spec(def, "notion_get_database", "Get database schema", "Fetch column definitions, title, and relations of a Notion database.", "GET", "https://api.notion.com/v1/databases/{{${'$'}json.databaseId}}", true, read, listOf(f("databaseId", "Database ID", true))),
      spec(def, "notion_get_page", "Get page", "Retrieve metadata and property values of a Notion page.", "GET", "https://api.notion.com/v1/pages/{{${'$'}json.pageId}}", true, read, listOf(f("pageId", "Page ID", true))),
      spec(def, "notion_read_blocks", "Read block children", "Read paragraph and content blocks inside a Notion page.", "GET", "https://api.notion.com/v1/blocks/{{${'$'}json.blockId}}/children?page_size=50", true, read, listOf(f("blockId", "Page or Block ID", true))),
      spec(def, "notion_list_comments", "List page comments", "Read unresolved comments attached to a Notion page or block.", "GET", "https://api.notion.com/v1/comments?block_id={{${'$'}json.blockId}}", true, read, listOf(f("blockId", "Page or Block ID", true))),
      // Write (6)
      spec(def, "notion_create_page", "Create page", "Create a new Notion page inside a parent page or database.", "POST", "https://api.notion.com/v1/pages", false, write, listOf(f("parent", "Parent JSON", true), f("properties", "Properties JSON", true))),
      spec(def, "notion_update_page", "Update page properties", "Update properties on an existing Notion page.", "PATCH", "https://api.notion.com/v1/pages/{{${'$'}json.pageId}}", false, write, listOf(f("pageId", "Page ID", true), f("properties", "Properties JSON", true))),
      spec(def, "notion_archive_page", "Archive page", "Move a Notion page to trash by setting archived=true.", "PATCH", "https://api.notion.com/v1/pages/{{${'$'}json.pageId}}", false, write, listOf(f("pageId", "Page ID", true), f("archived", "Archived Flag", true, "true"))),
      spec(def, "notion_append_blocks", "Append content blocks", "Append text or heading blocks to the end of a Notion page.", "PATCH", "https://api.notion.com/v1/blocks/{{${'$'}json.blockId}}/children", false, write, listOf(f("blockId", "Page or Block ID", true), f("children", "Blocks JSON Array", true))),
      spec(def, "notion_delete_block", "Delete block", "Archive and delete a content block by block ID.", "DELETE", "https://api.notion.com/v1/blocks/{{${'$'}json.blockId}}", false, write, listOf(f("blockId", "Block ID", true))),
      spec(def, "notion_add_comment", "Add page comment", "Post a new discussion comment onto a Notion page.", "POST", "https://api.notion.com/v1/comments", false, write, listOf(f("parent", "Parent Page JSON", true, "{\"page_id\":\"...\"}"), f("rich_text", "Rich Text JSON Array", true))),
    )
  }
}
