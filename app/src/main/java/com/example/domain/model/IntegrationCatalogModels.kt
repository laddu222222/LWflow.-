package com.example.domain.model

enum class IntegrationCategory(val id: String, val title: String) {
  COMMUNICATION("communication", "Communication"),
  SOCIAL_MEDIA("social_media", "Social Media"),
  PRODUCTIVITY("productivity", "Productivity & Office"),
  PROJECT_MANAGEMENT("project_management", "Project Management"),
  CRM_SALES("crm_sales", "CRM & Sales"),
  MARKETING("marketing", "Marketing & Ads"),
  ECOMMERCE("ecommerce", "E-commerce & Retail"),
  PAYMENTS_FINANCE("payments_finance", "Payments & Finance"),
  CUSTOMER_SUPPORT("customer_support", "Customer Support"),
  CLOUD_STORAGE("cloud_storage", "Cloud Storage"),
  DATABASES("databases", "Databases"),
  DEVOPS("devops", "Developer Tools & DevOps"),
  CLOUD_INFRA("cloud_infra", "Cloud Infrastructure"),
  AI_ML("ai_ml", "AI & Machine Learning"),
  AI_AGENTS("ai_agents", "AI Agent Frameworks"),
  ANALYTICS_BI("analytics_bi", "Analytics & BI"),
  HR_RECRUITMENT("hr_recruitment", "HR & Recruitment"),
  FORMS_SURVEYS("forms_surveys", "Forms & Surveys"),
  CALENDAR_SCHEDULING("calendar_scheduling", "Calendar & Scheduling"),
  MAPS_LOCATION("maps_location", "Maps & Location"),
  IOT_HARDWARE("iot_hardware", "IoT & Hardware"),
  VECTOR_SEARCH("vector_search", "Search & Vector DBs"),
  QUEUES_STREAMING("queues_streaming", "Messaging Queues"),
  MONITORING_SECURITY("monitoring_security", "Monitoring & Security"),
  DOCUMENTS_ESIGN("documents_esign", "Documents & E-Sign"),
  DATA_ETL("data_etl", "Data Engineering & ETL"),
  LOGISTICS("logistics", "Logistics"),
  BUSINESS_SYSTEMS("business_systems", "Business Systems"),
  WEB3_BLOCKCHAIN("web3_blockchain", "Blockchain & Web3"),
  CUSTOM_INTEGRATIONS("custom_integrations", "Custom Integrations"),
}

enum class ApiAvailabilityTier(val label: String, val note: String) {
  DIRECT_AND_BACKEND("Direct HTTPS / Key", "Supports direct HTTPS testing from Android or backend execution."),
  OAUTH_BACKEND_REQUIRED("OAuth + Backend", "Requires backend OAuth token exchange & app review scopes."),
  PLATFORM_RESTRICTED("Policy / Approval Gated", "Subject to provider API review, business verification & rate limits."),
}

data class IntegrationDefinition(
  val id: String,
  val name: String,
  val category: IntegrationCategory,
  val summary: String,
  val authType: String,
  val requiredScopes: List<String>,
  val triggers: List<String>,
  val actions: List<String>,
  val availability: ApiAvailabilityTier,
  val docsHint: String,
)
