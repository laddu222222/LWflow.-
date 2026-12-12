package com.example.domain.engine

import com.example.domain.engine.PluginActionCatalog.f
import com.example.domain.engine.PluginActionCatalog.spec
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.RegisteredPluginActionSpec
import java.util.Locale

/**
 * Official HTTPS Read & Write action specs for PM, CRM, payments, e-commerce, support,
 * incident ops, scheduling, forms, e-signature, AI, database, cloud storage, vector & custom HTTP.
 */
internal object PluginActionCatalogBusinessAndInfra {

  fun actionsFor(def: IntegrationDefinition): List<RegisteredPluginActionSpec>? =
    when (def.id.lowercase(Locale.US)) {
      "jira" -> jiraActions(def)
      "linear" -> linearActions(def)
      "hubspot" -> hubspotActions(def)
      "stripe" -> stripeActions(def)
      "shopify" -> shopifyActions(def)
      "zendesk" -> zendeskActions(def)
      "pagerduty" -> pagerDutyActions(def)
      "calendly" -> calendlyActions(def)
      "typeform" -> typeformActions(def)
      "docusign" -> docuSignActions(def)
      "google_gemini" -> geminiActions(def)
      "openai" -> openAiActions(def)
      "postgres" -> postgresActions(def)
      "aws_s3" -> awsS3Actions(def)
      "pinecone" -> pineconeActions(def)
      "http_custom" -> customHttpActions(def)
      else -> null
    }

  private fun jiraActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val domain = f("domain", "Atlassian Domain", true, "e.g. mycompany.atlassian.net")
    val read = listOf("read:jira-work")
    val write = listOf("read:jira-work", "write:jira-work")
    return listOf(
      spec(def, "jira_search_issues", "Search issues (JQL)", "Search Jira Cloud issues using a JQL query expression.", "GET", "https://{{${'$'}json.domain}}/rest/api/3/search/jql?jql={{${'$'}json.jql}}&maxResults=20", true, read, listOf(domain, f("jql", "JQL Query", true, "e.g. project = APP ORDER BY updated DESC"))),
      spec(def, "jira_get_issue", "Get issue", "Fetch fields, status, assignee, and description for a Jira issue key.", "GET", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}", true, read, listOf(domain, f("issueKey", "Issue Key", true, "e.g. APP-104"))),
      spec(def, "jira_list_projects", "List projects", "List Jira Cloud projects accessible to the account.", "GET", "https://{{${'$'}json.domain}}/rest/api/3/project/search?maxResults=25", true, read, listOf(domain)),
      spec(def, "jira_get_transitions", "Get issue transitions", "List valid workflow status transitions for a Jira issue.", "GET", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}/transitions", true, read, listOf(domain, f("issueKey", "Issue Key", true))),
      spec(def, "jira_list_comments", "List issue comments", "Fetch comments posted on a Jira issue.", "GET", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}/comment", true, read, listOf(domain, f("issueKey", "Issue Key", true))),
      spec(def, "jira_create_issue", "Create issue", "Create a new Jira task, story, or bug inside a project.", "POST", "https://{{${'$'}json.domain}}/rest/api/3/issue", false, write, listOf(domain, f("fields", "Issue Fields JSON", true, "{\"project\":{\"key\":\"APP\"},\"summary\":\"Fix crash\",\"issuetype\":{\"name\":\"Bug\"}}"))),
      spec(def, "jira_update_issue", "Update issue", "Update summary, priority, labels, or custom fields on a Jira issue.", "PUT", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}", false, write, listOf(domain, f("issueKey", "Issue Key", true), f("fields", "Fields JSON", true))),
      spec(def, "jira_transition_issue", "Transition issue", "Move a Jira issue to another workflow status by transition ID.", "POST", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}/transitions", false, write, listOf(domain, f("issueKey", "Issue Key", true), f("transition", "Transition JSON", true, "{\"id\":\"31\"}"))),
      spec(def, "jira_add_comment", "Add comment", "Append a comment body to a Jira issue.", "POST", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}/comment", false, write, listOf(domain, f("issueKey", "Issue Key", true), f("body", "ADF Comment Body JSON", true))),
      spec(def, "jira_assign_issue", "Assign issue", "Assign a Jira issue to a user by Atlassian accountId.", "PUT", "https://{{${'$'}json.domain}}/rest/api/3/issue/{{${'$'}json.issueKey}}/assignee", false, write, listOf(domain, f("issueKey", "Issue Key", true), f("accountId", "Account ID", true))),
    )
  }

  private fun linearActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("read")
    val write = listOf("read", "write", "issues:create")
    val endpoint = "https://api.linear.app/graphql"
    return listOf(
      spec(def, "linear_query_issues", "Query issues", "List or filter Linear engineering issues via GraphQL.", "POST", endpoint, true, read, listOf(f("query", "GraphQL Query", true, "{ issues(first: 15) { nodes { id identifier title state { name } } } }"))),
      spec(def, "linear_get_issue", "Get issue by ID", "Fetch full details and comments for a Linear issue ID.", "POST", endpoint, true, read, listOf(f("query", "GraphQL Query", true), f("variables", "Variables JSON", false))),
      spec(def, "linear_list_teams", "List teams", "List Linear teams with their IDs and issue key prefixes.", "POST", endpoint, true, read, listOf(f("query", "GraphQL Query", false, "{ teams { nodes { id name key } } }"))),
      spec(def, "linear_list_states", "List workflow states", "Fetch backlog, in-progress, review, and done states for Linear teams.", "POST", endpoint, true, read, listOf(f("query", "GraphQL Query", false, "{ workflowStates { nodes { id name type } } }"))),
      spec(def, "linear_create_issue", "Create issue", "Create a new Linear issue using the issueCreate GraphQL mutation.", "POST", endpoint, false, write, listOf(f("query", "GraphQL Mutation", true), f("variables", "Variables JSON", true))),
      spec(def, "linear_update_issue", "Update issue", "Update title, description, or workflow state of a Linear issue.", "POST", endpoint, false, write, listOf(f("query", "GraphQL Mutation", true), f("variables", "Variables JSON", true))),
      spec(def, "linear_update_priority", "Update priority", "Change the priority level (0–4) of a Linear issue.", "POST", endpoint, false, write, listOf(f("query", "GraphQL Mutation", true), f("variables", "Variables JSON", true))),
      spec(def, "linear_add_comment", "Add comment", "Post a markdown comment on a Linear issue.", "POST", endpoint, false, write, listOf(f("query", "GraphQL Mutation", true), f("variables", "Variables JSON", true))),
    )
  }

  private fun hubspotActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("crm.objects.deals.read")
    val write = def.requiredScopes
    return listOf(
      spec(def, "hubspot_list_contacts", "List contacts", "List recent HubSpot CRM contact records.", "GET", "https://api.hubapi.com/crm/v3/objects/contacts?limit=20&properties=firstname,lastname,email,company", true, read),
      spec(def, "hubspot_search_contacts", "Search contacts", "Search HubSpot contacts using filterGroups or query text.", "POST", "https://api.hubapi.com/crm/v3/objects/contacts/search", true, read, listOf(f("query", "Search Query", true, "Name, email, or domain"))),
      spec(def, "hubspot_list_companies", "List companies", "List CRM company accounts with domain and industry fields.", "GET", "https://api.hubapi.com/crm/v3/objects/companies?limit=20&properties=name,domain,industry", true, read),
      spec(def, "hubspot_list_deals", "List deals", "List sales pipeline deals with stage, amount, and close date.", "GET", "https://api.hubapi.com/crm/v3/objects/deals?limit=20&properties=dealname,dealstage,amount,closedate", true, read),
      spec(def, "hubspot_list_notes", "List CRM notes", "Retrieve recent logged note engagements in HubSpot.", "GET", "https://api.hubapi.com/crm/v3/objects/notes?limit=15&properties=hs_note_body,hs_timestamp", true, read),
      spec(def, "hubspot_create_contact", "Create contact", "Create a new contact record in HubSpot CRM.", "POST", "https://api.hubapi.com/crm/v3/objects/contacts", false, write, listOf(f("properties", "Properties JSON", true, "{\"email\":\"alex@example.com\",\"firstname\":\"Alex\"}"))),
      spec(def, "hubspot_update_contact", "Update contact", "Update properties on an existing HubSpot contact ID.", "PATCH", "https://api.hubapi.com/crm/v3/objects/contacts/{{${'$'}json.contactId}}", false, write, listOf(f("contactId", "Contact ID", true), f("properties", "Properties JSON", true))),
      spec(def, "hubspot_create_company", "Create company", "Add a new company account in HubSpot CRM.", "POST", "https://api.hubapi.com/crm/v3/objects/companies", false, write, listOf(f("properties", "Properties JSON", true, "{\"name\":\"Acme Inc\",\"domain\":\"acme.com\"}"))),
      spec(def, "hubspot_create_deal", "Create deal", "Create a new sales deal in a HubSpot pipeline stage.", "POST", "https://api.hubapi.com/crm/v3/objects/deals", false, write, listOf(f("properties", "Properties JSON", true, "{\"dealname\":\"Annual Plan\",\"amount\":\"1200\"}"))),
      spec(def, "hubspot_log_note", "Log note engagement", "Record a meeting summary or follow-up note in HubSpot CRM.", "POST", "https://api.hubapi.com/crm/v3/objects/notes", false, write, listOf(f("properties", "Properties JSON", true, "{\"hs_note_body\":\"Call recap...\"}"))),
    )
  }

  private fun stripeActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("invoices:read")
    val write = def.requiredScopes
    return listOf(
      spec(def, "stripe_get_balance", "Get account balance", "Retrieve available and pending Stripe account balances.", "GET", "https://api.stripe.com/v1/balance", true, read),
      spec(def, "stripe_list_customers", "List customers", "List recent Stripe customers.", "GET", "https://api.stripe.com/v1/customers?limit=15", true, read),
      spec(def, "stripe_get_customer", "Fetch customer", "Retrieve a single Stripe customer by ID.", "GET", "https://api.stripe.com/v1/customers/{{${'$'}json.customerId}}", true, read, listOf(f("customerId", "Customer ID", true, "cus_..."))),
      spec(def, "stripe_search_customers", "Search customers", "Search Stripe customers using Stripe search query syntax.", "GET", "https://api.stripe.com/v1/customers/search?query={{${'$'}json.query}}", true, read, listOf(f("query", "Search Query", true, "e.g. email:'alex@example.com'"))),
      spec(def, "stripe_list_invoices", "List invoices", "List recent Stripe invoices with status and amounts.", "GET", "https://api.stripe.com/v1/invoices?limit=15", true, read),
      spec(def, "stripe_list_subscriptions", "List subscriptions", "List active, trialing, or past-due Stripe subscriptions.", "GET", "https://api.stripe.com/v1/subscriptions?limit=15", true, read),
      spec(def, "stripe_list_payment_intents", "List payment intents", "Inspect recent checkout PaymentIntents and capture statuses.", "GET", "https://api.stripe.com/v1/payment_intents?limit=15", true, read),
      spec(def, "stripe_list_payment_links", "List payment links", "List active hosted Stripe payment links.", "GET", "https://api.stripe.com/v1/payment_links?limit=15", true, read),
      spec(def, "stripe_create_customer", "Create customer", "Create a new customer record in Stripe.", "POST", "https://api.stripe.com/v1/customers", false, write, listOf(f("email", "Email", true), f("name", "Name", false))),
      spec(def, "stripe_update_customer", "Update customer", "Update name, email, or description on a Stripe customer.", "POST", "https://api.stripe.com/v1/customers/{{${'$'}json.customerId}}", false, write, listOf(f("customerId", "Customer ID", true, "cus_..."), f("name", "Name", false), f("email", "Email", false))),
      spec(def, "stripe_create_invoice", "Create draft invoice", "Create a new draft invoice for an existing Stripe customer.", "POST", "https://api.stripe.com/v1/invoices", false, write, listOf(f("customer", "Customer ID", true, "cus_..."), f("description", "Description", false))),
      spec(def, "stripe_finalize_invoice", "Finalize invoice", "Finalize a draft Stripe invoice so it is ready for payment.", "POST", "https://api.stripe.com/v1/invoices/{{${'$'}json.invoiceId}}/finalize", false, write, listOf(f("invoiceId", "Invoice ID", true, "in_..."))),
      spec(def, "stripe_create_payment_link", "Create payment link", "Create a new hosted Stripe payment link.", "POST", "https://api.stripe.com/v1/payment_links", false, write, listOf(f("priceId", "Price ID", true, "price_..."))),
    )
  }

  private fun shopifyActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val shop = f("shop", "Shop Domain", true, "e.g. my-store.myshopify.com")
    val read = listOf("read_orders")
    val write = listOf("read_orders", "write_fulfillments")
    return listOf(
      spec(def, "shopify_list_orders", "List orders", "List recent Shopify store orders with payment and fulfillment states.", "GET", "https://{{${'$'}json.shop}}/admin/api/2025-01/orders.json?status=any&limit=20", true, read, listOf(shop)),
      spec(def, "shopify_get_order", "Get order", "Fetch line items, shipping address, and totals for a Shopify order.", "GET", "https://{{${'$'}json.shop}}/admin/api/2025-01/orders/{{${'$'}json.orderId}}.json", true, read, listOf(shop, f("orderId", "Order ID", true))),
      spec(def, "shopify_list_products", "List products", "List catalog products, variants, and pricing in Shopify.", "GET", "https://{{${'$'}json.shop}}/admin/api/2025-01/products.json?limit=20", true, read, listOf(shop)),
      spec(def, "shopify_list_customers", "List customers", "List recent Shopify store customers and order counts.", "GET", "https://{{${'$'}json.shop}}/admin/api/2025-01/customers.json?limit=20", true, read, listOf(shop)),
      spec(def, "shopify_get_inventory", "Get inventory levels", "Read available stock quantities for inventory item IDs.", "GET", "https://{{${'$'}json.shop}}/admin/api/2025-01/inventory_levels.json?inventory_item_ids={{${'$'}json.inventoryItemIds}}", true, read, listOf(shop, f("inventoryItemIds", "Inventory Item IDs", true, "Comma-separated IDs"))),
      spec(def, "shopify_update_order", "Update order note or tags", "Add staff notes or tags to an existing Shopify order.", "PUT", "https://{{${'$'}json.shop}}/admin/api/2025-01/orders/{{${'$'}json.orderId}}.json", false, write, listOf(shop, f("orderId", "Order ID", true), f("order", "Order JSON", true, "{\"note\":\"VIP dispatch\"}"))),
      spec(def, "shopify_create_product", "Create product", "Create a new product listing in your Shopify catalog.", "POST", "https://{{${'$'}json.shop}}/admin/api/2025-01/products.json", false, write, listOf(shop, f("product", "Product JSON", true, "{\"title\":\"LWflow Tee\",\"status\":\"draft\"}"))),
      spec(def, "shopify_update_product", "Update product", "Edit title, description HTML, tags, or status of a Shopify product.", "PUT", "https://{{${'$'}json.shop}}/admin/api/2025-01/products/{{${'$'}json.productId}}.json", false, write, listOf(shop, f("productId", "Product ID", true), f("product", "Product JSON", true))),
      spec(def, "shopify_set_inventory", "Update inventory level", "Set available inventory count at a Shopify fulfillment location.", "POST", "https://{{${'$'}json.shop}}/admin/api/2025-01/inventory_levels/set.json", false, write, listOf(shop, f("location_id", "Location ID", true), f("inventory_item_id", "Inventory Item ID", true), f("available", "Available Qty", true, "", "number"))),
      spec(def, "shopify_create_fulfillment", "Create fulfillment", "Submit a fulfillment with tracking details for a fulfillment order.", "POST", "https://{{${'$'}json.shop}}/admin/api/2025-01/fulfillments.json", false, write, listOf(shop, f("fulfillment", "Fulfillment JSON", true))),
    )
  }

  private fun zendeskActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val sub = f("subdomain", "Zendesk Subdomain", true, "e.g. mycompany")
    val read = listOf("tickets:read")
    val write = listOf("tickets:read", "tickets:write")
    return listOf(
      spec(def, "zendesk_list_tickets", "List tickets", "List recent support tickets in Zendesk.", "GET", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets.json?page[size]=20", true, read, listOf(sub)),
      spec(def, "zendesk_get_ticket", "Get ticket", "Retrieve status, priority, requester, and tags for a ticket ID.", "GET", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets/{{${'$'}json.ticketId}}.json", true, read, listOf(sub, f("ticketId", "Ticket ID", true))),
      spec(def, "zendesk_search_tickets", "Search tickets", "Search Zendesk tickets using Zendesk query syntax.", "GET", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/search.json?query={{${'$'}json.query}}", true, read, listOf(sub, f("query", "Search Query", true, "e.g. type:ticket status:open"))),
      spec(def, "zendesk_list_comments", "List ticket comments", "Read the full reply history and internal notes of a ticket.", "GET", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets/{{${'$'}json.ticketId}}/comments.json", true, read, listOf(sub, f("ticketId", "Ticket ID", true))),
      spec(def, "zendesk_list_users", "List users", "List Zendesk agents and end-user requesters.", "GET", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/users.json?page[size]=20", true, read, listOf(sub)),
      spec(def, "zendesk_create_ticket", "Create ticket", "Open a new Zendesk support ticket with subject and body.", "POST", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets.json", false, write, listOf(sub, f("ticket", "Ticket JSON", true, "{\"subject\":\"Help\",\"comment\":{\"body\":\"Details\"}}"))),
      spec(def, "zendesk_update_ticket", "Update ticket", "Update priority, status, tags, or public reply on a ticket.", "PUT", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets/{{${'$'}json.ticketId}}.json", false, write, listOf(sub, f("ticketId", "Ticket ID", true), f("ticket", "Ticket JSON", true))),
      spec(def, "zendesk_add_internal_note", "Add internal note", "Attach a private agent-only internal note to a Zendesk ticket.", "PUT", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets/{{${'$'}json.ticketId}}.json", false, write, listOf(sub, f("ticketId", "Ticket ID", true), f("ticket", "Note JSON", true, "{\"comment\":{\"body\":\"AI summary\",\"public\":false}}"))),
      spec(def, "zendesk_assign_group", "Assign ticket group", "Reassign a Zendesk ticket to another support group ID.", "PUT", "https://{{${'$'}json.subdomain}}.zendesk.com/api/v2/tickets/{{${'$'}json.ticketId}}.json", false, write, listOf(sub, f("ticketId", "Ticket ID", true), f("ticket", "Group JSON", true, "{\"group_id\":12345}"))),
    )
  }

  private fun pagerDutyActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      spec(def, "pd_list_incidents", "List incidents", "List triggered, acknowledged, and resolved PagerDuty incidents.", "GET", "https://api.pagerduty.com/incidents?limit=20&sort_by=created_at:desc", true, scopes),
      spec(def, "pd_get_incident", "Get incident", "Fetch full metadata and urgency for a PagerDuty incident ID.", "GET", "https://api.pagerduty.com/incidents/{{${'$'}json.incidentId}}", true, scopes, listOf(f("incidentId", "Incident ID", true))),
      spec(def, "pd_list_services", "List services", "List monitored PagerDuty technical services and escalation policies.", "GET", "https://api.pagerduty.com/services?limit=25", true, scopes),
      spec(def, "pd_list_oncalls", "List current on-calls", "Check which engineers are currently on-call across schedules.", "GET", "https://api.pagerduty.com/oncalls?limit=25", true, scopes),
      spec(def, "pd_create_incident", "Create incident", "Trigger a new PagerDuty incident for a target service ID.", "POST", "https://api.pagerduty.com/incidents", false, scopes, listOf(f("incident", "Incident JSON", true))),
      spec(def, "pd_acknowledge_incident", "Acknowledge incident", "Mark a triggered PagerDuty incident as acknowledged.", "PUT", "https://api.pagerduty.com/incidents/{{${'$'}json.incidentId}}", false, scopes, listOf(f("incidentId", "Incident ID", true), f("incident", "Payload JSON", true, "{\"type\":\"incident_reference\",\"status\":\"acknowledged\"}"))),
      spec(def, "pd_resolve_incident", "Resolve incident", "Resolve an active PagerDuty incident after recovery.", "PUT", "https://api.pagerduty.com/incidents/{{${'$'}json.incidentId}}", false, scopes, listOf(f("incidentId", "Incident ID", true), f("incident", "Payload JSON", true, "{\"type\":\"incident_reference\",\"status\":\"resolved\"}"))),
      spec(def, "pd_add_note", "Add incident note", "Append a diagnostic note to a PagerDuty incident timeline.", "POST", "https://api.pagerduty.com/incidents/{{${'$'}json.incidentId}}/notes", false, scopes, listOf(f("incidentId", "Incident ID", true), f("note", "Note JSON", true, "{\"content\":\"Root cause identified\"}"))),
    )
  }

  private fun calendlyActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      spec(def, "calendly_get_me", "Get current user", "Fetch the authenticated Calendly user URI and scheduling URL.", "GET", "https://api.calendly.com/users/me", true, scopes),
      spec(def, "calendly_list_event_types", "List event types", "List active Calendly booking links and durations for a user URI.", "GET", "https://api.calendly.com/event_types?user={{${'$'}json.userUri}}&active=true", true, scopes, listOf(f("userUri", "User URI", true))),
      spec(def, "calendly_list_events", "List scheduled events", "List upcoming or past scheduled Calendly meetings.", "GET", "https://api.calendly.com/scheduled_events?user={{${'$'}json.userUri}}&status=active&count=20", true, scopes, listOf(f("userUri", "User URI", true))),
      spec(def, "calendly_list_invitees", "List event invitees", "Retrieve invitee names, emails, and form answers for a meeting UUID.", "GET", "https://api.calendly.com/scheduled_events/{{${'$'}json.eventUuid}}/invitees", true, scopes, listOf(f("eventUuid", "Event UUID", true))),
      spec(def, "calendly_cancel_event", "Cancel scheduled event", "Cancel a booked Calendly meeting with an optional reason.", "POST", "https://api.calendly.com/scheduled_events/{{${'$'}json.eventUuid}}/cancellation", false, scopes, listOf(f("eventUuid", "Event UUID", true), f("reason", "Cancellation Reason", false))),
      spec(def, "calendly_create_single_use_link", "Create single-use booking link", "Generate a one-time scheduling URL for a Calendly event type.", "POST", "https://api.calendly.com/scheduling_links", false, scopes, listOf(f("max_event_count", "Max Uses", true, "1", "number"), f("owner", "Event Type URI", true), f("owner_type", "Owner Type", true, "EventType"))),
    )
  }

  private fun typeformActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("responses:read")
    val write = listOf("responses:read", "webhooks:write")
    return listOf(
      spec(def, "typeform_list_forms", "List forms", "List Typeform surveys and quizzes in your workspace.", "GET", "https://api.typeform.com/forms?page_size=20", true, read),
      spec(def, "typeform_get_form", "Get form schema", "Fetch questions, field IDs, and logic jumps for a Typeform.", "GET", "https://api.typeform.com/forms/{{${'$'}json.formId}}", true, read, listOf(f("formId", "Form ID", true))),
      spec(def, "typeform_list_responses", "List responses", "Fetch submitted answers and completion metadata for a form.", "GET", "https://api.typeform.com/forms/{{${'$'}json.formId}}/responses?page_size=25", true, read, listOf(f("formId", "Form ID", true))),
      spec(def, "typeform_list_webhooks", "List webhooks", "List configured webhook subscriptions on a Typeform.", "GET", "https://api.typeform.com/forms/{{${'$'}json.formId}}/webhooks", true, read, listOf(f("formId", "Form ID", true))),
      spec(def, "typeform_put_webhook", "Create or update webhook", "Register or update a live HTTPS webhook endpoint for a form.", "PUT", "https://api.typeform.com/forms/{{${'$'}json.formId}}/webhooks/{{${'$'}json.tag}}", false, write, listOf(f("formId", "Form ID", true), f("tag", "Webhook Tag", true, "e.g. lwflow"), f("url", "HTTPS URL", true), f("enabled", "Enabled", true, "true"))),
      spec(def, "typeform_delete_responses", "Delete responses", "Delete specific submitted responses by response token IDs.", "DELETE", "https://api.typeform.com/forms/{{${'$'}json.formId}}/responses?included_response_ids={{${'$'}json.tokens}}", false, write, listOf(f("formId", "Form ID", true), f("tokens", "Response Tokens", true, "Comma-separated tokens"))),
    )
  }

  private fun docuSignActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val host = f("baseHost", "DocuSign Host", true, "e.g. demo.docusign.net or na4.docusign.net")
    val acct = f("accountId", "Account ID", true)
    val scopes = def.requiredScopes
    return listOf(
      spec(def, "docusign_list_envelopes", "List envelopes", "List recently updated DocuSign envelopes and signature statuses.", "GET", "https://{{${'$'}json.baseHost}}/restapi/v2.1/accounts/{{${'$'}json.accountId}}/envelopes?from_date={{${'$'}json.fromDate}}&count=20", true, scopes, listOf(host, acct, f("fromDate", "From ISO Date", true, "e.g. 2026-01-01T00:00:00Z"))),
      spec(def, "docusign_check_status", "Check envelope status", "Fetch current routing and completion status for an envelope ID.", "GET", "https://{{${'$'}json.baseHost}}/restapi/v2.1/accounts/{{${'$'}json.accountId}}/envelopes/{{${'$'}json.envelopeId}}", true, scopes, listOf(host, acct, f("envelopeId", "Envelope ID", true))),
      spec(def, "docusign_list_recipients", "List envelope recipients", "Inspect signers and carbon-copy statuses on an envelope.", "GET", "https://{{${'$'}json.baseHost}}/restapi/v2.1/accounts/{{${'$'}json.accountId}}/envelopes/{{${'$'}json.envelopeId}}/recipients", true, scopes, listOf(host, acct, f("envelopeId", "Envelope ID", true))),
      spec(def, "docusign_list_templates", "List templates", "List reusable DocuSign contract templates in your account.", "GET", "https://{{${'$'}json.baseHost}}/restapi/v2.1/accounts/{{${'$'}json.accountId}}/templates?count=20", true, scopes, listOf(host, acct)),
      spec(def, "docusign_create_envelope", "Create envelope", "Create a draft or sent eSignature envelope from a template or doc.", "POST", "https://{{${'$'}json.baseHost}}/restapi/v2.1/accounts/{{${'$'}json.accountId}}/envelopes", false, scopes, listOf(host, acct, f("emailSubject", "Email Subject", true), f("templateId", "Template ID", false), f("status", "Status", true, "created or sent"))),
      spec(def, "docusign_void_envelope", "Void envelope", "Cancel an in-flight DocuSign envelope with a voided reason.", "PUT", "https://{{${'$'}json.baseHost}}/restapi/v2.1/accounts/{{${'$'}json.accountId}}/envelopes/{{${'$'}json.envelopeId}}", false, scopes, listOf(host, acct, f("envelopeId", "Envelope ID", true), f("status", "Status", true, "voided"), f("voidedReason", "Void Reason", true))),
    )
  }

  private fun geminiActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    val endpoint = "https://firebasevertexai.googleapis.com/v1beta/projects/lwflow"
    return listOf(
      spec(def, "gemini_generate_text", "Generate text", "Generate a concise response or draft via Firebase AI Logic.", "POST", endpoint, true, scopes, listOf(f("prompt", "Prompt", true))),
      spec(def, "gemini_summarize", "Summarize content", "Condense long threads, docs, or plugin payloads into bullet points.", "POST", endpoint, true, scopes, listOf(f("content", "Source Content", true), f("style", "Style", false, "bullets, executive, or brief"))),
      spec(def, "gemini_rewrite", "Rewrite and polish text", "Rewrite messages, issues, or copy in a target tone and length.", "POST", endpoint, true, scopes, listOf(f("text", "Original Text", true), f("tone", "Target Tone", false, "professional, concise, or friendly"))),
      spec(def, "gemini_structured_json", "Structured JSON extract", "Extract typed fields from unstructured text into clean JSON.", "POST", endpoint, true, scopes, listOf(f("content", "Input Text", true), f("schema", "Target Schema Hint", true))),
      spec(def, "gemini_agent_prompt", "Run agent prompt", "Run multi-step reasoning over gathered tool results.", "POST", endpoint, true, scopes, listOf(f("goal", "Goal Prompt", true), f("context", "Context JSON", false))),
    )
  }

  private fun openAiActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      spec(def, "openai_list_models", "List models", "List available models accessible to the configured API key or gateway.", "GET", "https://api.openai.com/v1/models", true, scopes),
      spec(def, "openai_embeddings", "Generate embeddings", "Generate vector embeddings for semantic search or clustering.", "POST", "https://api.openai.com/v1/embeddings", true, scopes, listOf(f("model", "Model ID", true, "text-embedding-3-small"), f("input", "Input Text", true))),
      spec(def, "openai_moderate", "Moderate text", "Classify text safety categories using the Moderation endpoint.", "POST", "https://api.openai.com/v1/moderations", true, scopes, listOf(f("input", "Text to Check", true))),
      spec(def, "openai_create_response", "Create response", "Run a prompt through the OpenAI Responses API.", "POST", "https://api.openai.com/v1/responses", false, scopes, listOf(f("model", "Model ID", true), f("input", "Prompt Input", true))),
      spec(def, "openai_chat_completion", "Chat completion", "Send chat messages to the OpenAI Chat Completions endpoint.", "POST", "https://api.openai.com/v1/chat/completions", false, scopes, listOf(f("model", "Model ID", true), f("messages", "Messages JSON Array", true))),
      spec(def, "openai_structured_output", "Structured JSON output", "Request a schema-constrained JSON object from the Responses API.", "POST", "https://api.openai.com/v1/responses", false, scopes, listOf(f("model", "Model ID", true), f("input", "Prompt Input", true), f("text", "Format Schema JSON", true))),
    )
  }

  private fun postgresActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val gateway = f("gatewayUrl", "Backend Gateway Host", true, "e.g. db-api.example.com")
    val read = listOf("db:read")
    val write = listOf("db:read", "db:write")
    return listOf(
      spec(def, "pg_select", "Parameterized select", "Run a read-only parameterized SQL SELECT through your HTTPS DB gateway.", "POST", "https://{{${'$'}json.gatewayUrl}}/query", true, read, listOf(gateway, f("sql", "SQL Query", true, "SELECT id, name FROM users LIMIT 20"), f("params", "Params JSON Array", false, "[]"))),
      spec(def, "pg_list_tables", "List tables", "List user tables exposed by your backend PostgreSQL gateway.", "GET", "https://{{${'$'}json.gatewayUrl}}/tables", true, read, listOf(gateway)),
      spec(def, "pg_describe_table", "Describe table schema", "Inspect column names, types, and nullability for a table.", "GET", "https://{{${'$'}json.gatewayUrl}}/tables/{{${'$'}json.table}}/schema", true, read, listOf(gateway, f("table", "Table Name", true))),
      spec(def, "pg_upsert_row", "Upsert row", "Insert or update a row via parameterized backend endpoint.", "POST", "https://{{${'$'}json.gatewayUrl}}/tables/{{${'$'}json.table}}/upsert", false, write, listOf(gateway, f("table", "Table Name", true), f("row", "Row JSON Object", true))),
      spec(def, "pg_delete_row", "Delete row by key", "Delete a single record matching a primary key via your DB gateway.", "DELETE", "https://{{${'$'}json.gatewayUrl}}/tables/{{${'$'}json.table}}/rows/{{${'$'}json.id}}", false, write, listOf(gateway, f("table", "Table Name", true), f("id", "Primary Key ID", true))),
    )
  }

  private fun awsS3Actions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val bucket = f("bucket", "Bucket Name", true, "e.g. my-app-artifacts")
    val region = f("region", "AWS Region", true, "e.g. us-east-1")
    val read = listOf("s3:GetObject")
    val write = listOf("s3:GetObject", "s3:PutObject")
    return listOf(
      spec(def, "s3_list_buckets", "List buckets", "List accessible Amazon S3 buckets via signed endpoint or gateway.", "GET", "https://s3.{{${'$'}json.region}}.amazonaws.com/", true, read, listOf(region)),
      spec(def, "s3_list_objects", "List objects", "List object keys matching an optional prefix inside an S3 bucket.", "GET", "https://{{${'$'}json.bucket}}.s3.{{${'$'}json.region}}.amazonaws.com/?list-type=2&prefix={{${'$'}json.prefix}}", true, read, listOf(bucket, region, f("prefix", "Key Prefix", false, "e.g. exports/"))),
      spec(def, "s3_head_object", "Get object metadata", "Fetch content type, size, and ETag headers for an S3 object.", "HEAD", "https://{{${'$'}json.bucket}}.s3.{{${'$'}json.region}}.amazonaws.com/{{${'$'}json.key}}", true, read, listOf(bucket, region, f("key", "Object Key", true))),
      spec(def, "s3_get_object", "Read object content", "Download a text or JSON object stored in an Amazon S3 bucket.", "GET", "https://{{${'$'}json.bucket}}.s3.{{${'$'}json.region}}.amazonaws.com/{{${'$'}json.key}}", true, read, listOf(bucket, region, f("key", "Object Key", true))),
      spec(def, "s3_put_object", "Put object", "Upload text, JSON, or log content to a target S3 object key.", "PUT", "https://{{${'$'}json.bucket}}.s3.{{${'$'}json.region}}.amazonaws.com/{{${'$'}json.key}}", false, write, listOf(bucket, region, f("key", "Object Key", true), f("body", "Object Body", true))),
      spec(def, "s3_delete_object", "Delete object", "Delete an object from an Amazon S3 bucket by key.", "DELETE", "https://{{${'$'}json.bucket}}.s3.{{${'$'}json.region}}.amazonaws.com/{{${'$'}json.key}}", false, write, listOf(bucket, region, f("key", "Object Key", true))),
    )
  }

  private fun pineconeActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val host = f("indexHost", "Index Host", true, "e.g. docs-abc123.svc.aped-1234.pinecone.io")
    val read = listOf("vectors:read")
    val write = listOf("vectors:read", "vectors:write")
    return listOf(
      spec(def, "pinecone_index_stats", "Describe index stats", "Fetch total vector count, dimensions, and namespace distribution.", "POST", "https://{{${'$'}json.indexHost}}/describe_index_stats", true, read, listOf(host)),
      spec(def, "pinecone_query", "Query top-K vectors", "Search nearest-neighbor embeddings in a Pinecone index namespace.", "POST", "https://{{${'$'}json.indexHost}}/query", true, read, listOf(host, f("topK", "Top K", true, "5", "number"), f("vector", "Vector JSON Array", true), f("namespace", "Namespace", false))),
      spec(def, "pinecone_fetch", "Fetch vectors by ID", "Retrieve stored vector values and metadata for specific IDs.", "GET", "https://{{${'$'}json.indexHost}}/vectors/fetch?ids={{${'$'}json.ids}}", true, read, listOf(host, f("ids", "Vector ID", true))),
      spec(def, "pinecone_upsert", "Upsert vectors", "Insert or replace embedding vectors with metadata in a namespace.", "POST", "https://{{${'$'}json.indexHost}}/vectors/upsert", false, write, listOf(host, f("vectors", "Vectors JSON Array", true), f("namespace", "Namespace", false))),
      spec(def, "pinecone_update", "Update vector metadata", "Patch metadata fields for a single existing Pinecone vector ID.", "POST", "https://{{${'$'}json.indexHost}}/vectors/update", false, write, listOf(host, f("id", "Vector ID", true), f("setMetadata", "Metadata JSON", true))),
      spec(def, "pinecone_delete", "Delete vectors", "Remove embedding vectors by ID list from a Pinecone namespace.", "POST", "https://{{${'$'}json.indexHost}}/vectors/delete", false, write, listOf(host, f("ids", "IDs JSON Array", true), f("namespace", "Namespace", false))),
    )
  }

  private fun customHttpActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    val url = f("url", "HTTPS Path (host/path)", true, "e.g. api.example.com/v1/items")
    return listOf(
      spec(def, "http_custom_get", "Execute GET request", "Perform an authenticated HTTPS GET request to a custom API URL.", "GET", "https://{{${'$'}json.url}}", true, scopes, listOf(url)),
      spec(def, "http_custom_graphql", "Execute GraphQL query", "Send a read-only GraphQL query to a custom HTTPS endpoint.", "POST", "https://{{${'$'}json.url}}", true, scopes, listOf(url, f("query", "GraphQL Query", true), f("variables", "Variables JSON", false))),
      spec(def, "http_custom_post", "Execute POST request", "Send a JSON HTTPS POST request to create or trigger a resource.", "POST", "https://{{${'$'}json.url}}", false, scopes, listOf(url, f("payload", "JSON Body", false))),
      spec(def, "http_custom_put", "Execute PUT request", "Replace a resource via an authenticated HTTPS PUT request.", "PUT", "https://{{${'$'}json.url}}", false, scopes, listOf(url, f("payload", "JSON Body", true))),
      spec(def, "http_custom_patch", "Execute PATCH request", "Partially update a resource via an HTTPS PATCH request.", "PATCH", "https://{{${'$'}json.url}}", false, scopes, listOf(url, f("payload", "JSON Body", true))),
      spec(def, "http_custom_webhook", "Send webhook payload", "Deliver a JSON event payload to an incoming HTTPS webhook.", "POST", "https://{{${'$'}json.url}}", false, scopes, listOf(url, f("event", "Event Name", false), f("data", "Event Data JSON", true))),
    )
  }
}
