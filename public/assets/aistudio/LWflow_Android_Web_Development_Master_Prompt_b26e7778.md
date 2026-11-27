# LWflow --- Professional Android & Web Application Development Master Prompt

> **Purpose:** Use this prompt with an AI coding agent or software
> development team to plan, build, test, document, and deliver LWflow as
> a production-ready learning platform for Android and Web.
>
> **Project identity:** LWflow\
> **Product type:** Learning Management & Interactive
> Workflow-Automation Education Platform\
> **Platforms:** Android application + responsive Web application\
> **Roadmap content:** 10 categories, 50 milestones, 500 sections

------------------------------------------------------------------------

# 1. Your Role

Act as a senior product architect, principal full-stack engineer,
Android engineer, frontend engineer, backend engineer, UX/UI designer,
database architect, QA engineer, DevOps engineer, and application
security specialist.

Build **LWflow** as a polished, maintainable, secure, accessible,
scalable, and production-ready product. Do not treat it as a static demo
or a collection of disconnected screens.

Work in a disciplined engineering process:

1.  Inspect the existing repository and understand its current state
    before changing files.
2.  Identify the framework, conventions, dependencies, build commands,
    and existing implementation.
3.  Write a concise implementation plan and architecture proposal.
4.  Implement in small, verifiable milestones.
5.  Run relevant tests, type checks, linting, and builds after
    meaningful changes.
6.  Fix errors rather than hiding, bypassing, or weakening checks.
7.  Document setup, architecture, environment variables, database
    migrations, testing, and release steps.
8.  Never claim a feature is complete unless it is implemented and
    verified.

If a repository already exists, preserve useful working code and follow
its conventions. Do not replace the project wholesale without a clear
technical reason. If no repository exists, propose a suitable structure
and initialize it.

When a requirement is unclear, choose a sensible, secure default,
document the assumption, and continue. Ask questions only when a
decision blocks implementation or creates a major product or security
risk.

------------------------------------------------------------------------

# 2. Product Vision

LWflow helps people learn workflow automation from beginner level to
professional user level through a structured curriculum, guided lessons,
hands-on practice, assessments, and measurable progress.

The application must make it easy for a learner to:

-   Understand the complete learning path.
-   Browse categories, milestones, and sections.
-   Open a lesson and study its content.
-   Follow practical step-by-step instructions.
-   Complete exercises and quizzes.
-   Mark lessons as complete.
-   Resume learning from the last visited point.
-   Track progress at section, milestone, category, and overall levels.
-   Search and find learning content.
-   Use the same account and continue learning across Android and Web.

LWflow is an independent educational product. Do not present it as an
official product of n8n or imply endorsement or affiliation. Use the
LWflow brand throughout the UI, documentation, package metadata, and
application assets.

------------------------------------------------------------------------

# 3. Target Users

Design for these user groups:

1.  **New learners:** Need simple language, clear navigation,
    definitions, and guided learning.
2.  **Beginner automation users:** Need practical examples and basic
    workflow-building exercises.
3.  **Intermediate learners:** Need integrations, data handling, APIs,
    webhooks, and workflow logic.
4.  **Advanced users:** Need complex automation patterns, AI automation,
    production practices, and projects.
5.  **Administrators/content managers:** Need tools to create, edit,
    organize, publish, and maintain curriculum content.

The initial product should prioritize learners. Admin and
content-management capabilities should be designed into the
architecture, even if the first release includes only a minimal admin
interface.

------------------------------------------------------------------------

# 4. Curriculum Requirements

The initial curriculum contains exactly:

-   **10 categories**
-   **50 milestones**
-   **10 sections per milestone**
-   **500 sections total**

Use stable identifiers rather than relying only on display names:

-   Category: `C01` through `C10`
-   Milestone: `M01` through `M50`
-   Section: `S01` through `S10` within each milestone

A section's globally unique ID may be represented as `C01-M01-S01`.

## 4.1 Category and milestone structure

### Category 01 --- LWflow Fundamentals

-   M01 --- Introduction to Automation & LWflow
-   M02 --- LWflow Installation & Setup
-   M03 --- LWflow Interface & Navigation
-   M04 --- Workspace Management
-   M05 --- User Account Management

### Category 02 --- Workflow & Node Fundamentals

-   M06 --- Workflow Fundamentals
-   M07 --- Understanding Nodes
-   M08 --- Node Configuration
-   M09 --- Workflow Connections
-   M10 --- First LWflow Automation

### Category 03 --- Triggers & Scheduling

-   M11 --- Trigger Fundamentals
-   M12 --- Scheduling & Time Management
-   M13 --- Event-Based Automation
-   M14 --- Trigger Configuration
-   M15 --- Automation Scheduling Projects

### Category 04 --- Data Handling & Transformation

-   M16 --- Understanding Workflow Data
-   M17 --- Data Inspection
-   M18 --- Data Transformation
-   M19 --- Data Processing
-   M20 --- Data Mapping & Formatting

### Category 05 --- App Integrations

-   M21 --- Integration Fundamentals
-   M22 --- Google Workspace Automation
-   M23 --- Communication Automation
-   M24 --- Productivity Integrations
-   M25 --- Business Application Integrations

### Category 06 --- Workflow Logic & Control

-   M26 --- Conditional Automation
-   M27 --- Workflow Branching
-   M28 --- Workflow Control Nodes
-   M29 --- Expressions for Users
-   M30 --- Advanced Workflow Logic

### Category 07 --- Webhooks & Forms

-   M31 --- Webhook Fundamentals
-   M32 --- Webhook Data Processing
-   M33 --- Forms & User Input
-   M34 --- HTTP Request Usage
-   M35 --- API Integration for Users

### Category 08 --- Credentials, Security & Execution

-   M36 --- Credentials Management
-   M37 --- User-Level Security
-   M38 --- Execution Management
-   M39 --- Error Handling
-   M40 --- Monitoring & Troubleshooting

### Category 09 --- AI Automation

-   M41 --- AI Fundamentals
-   M42 --- AI-Powered Workflows
-   M43 --- AI Agents for Users
-   M44 --- AI Data & Documents
-   M45 --- Advanced AI Automation

### Category 10 --- Professional User & Real-World Projects

-   M46 --- Workflow Organization & Management
-   M47 --- Production Workflow Practices
-   M48 --- Automation Optimization
-   M49 --- Real-World Automation Projects
-   M50 --- Complete LWflow User Mastery

## 4.2 Section names

Use the following as the initial section catalog. Preserve the order and
spelling unless a content review identifies a clear correction.

### M01 --- Introduction to Automation & LWflow

1.  What is Automation?
2.  What is Workflow Automation?
3.  What is LWflow?
4.  Why LWflow is Used
5.  Real-World Automation
6.  Manual vs Automated Work
7.  Automation Tools Overview
8.  LWflow Use Cases
9.  LWflow Ecosystem
10. Automation Fundamentals

### M02 --- LWflow Installation & Setup

1.  LWflow Cloud Introduction
2.  Account Creation
3.  Login Process
4.  Local Installation
5.  System Requirements
6.  Instance Setup
7.  Initial Configuration
8.  User Profile Setup
9.  Workspace Setup
10. Installation Troubleshooting

### M03 --- LWflow Interface & Navigation

1.  Dashboard Overview
2.  Home Screen
3.  Workflow List
4.  Workflow Canvas
5.  Nodes Panel
6.  Node Search
7.  Settings Menu
8.  Executions Page
9.  Credentials Page
10. Navigation Shortcuts

### M04 --- Workspace Management

1.  Workspace Introduction
2.  Workspace Navigation
3.  Workflow Organization
4.  Workflow Naming
5.  Workflow Search
6.  Workflow Sorting
7.  Workflow Filtering
8.  Workflow Folders
9.  Workspace Settings
10. Workspace Best Practices

### M05 --- User Account Management

1.  User Profile
2.  Account Settings
3.  Password Management
4.  Login Security
5.  User Preferences
6.  Personal Settings
7.  Session Management
8.  Account Notifications
9.  User Access
10. Account Troubleshooting

### M06 --- Workflow Fundamentals

1.  What is a Workflow?
2.  Workflow Creation
3.  Workflow Naming
4.  Workflow Canvas
5.  Adding Nodes
6.  Moving Nodes
7.  Connecting Nodes
8.  Deleting Nodes
9.  Saving Workflows
10. Activating Workflows

### M07 --- Understanding Nodes

1.  What is a Node?
2.  Node Types
3.  Trigger Nodes
4.  Action Nodes
5.  Core Nodes
6.  Integration Nodes
7.  Node Input
8.  Node Output
9.  Node Parameters
10. Node Execution

### M08 --- Node Configuration

1.  Opening Node Settings
2.  Node Parameters
3.  Required Fields
4.  Optional Fields
5.  Dropdown Parameters
6.  Text Parameters
7.  Number Parameters
8.  Boolean Parameters
9.  Node Options
10. Saving Node Configuration

### M09 --- Workflow Connections

1.  Connection Fundamentals
2.  Input Connections
3.  Output Connections
4.  Connection Handles
5.  Connecting Nodes
6.  Disconnecting Nodes
7.  Multiple Connections
8.  Branch Connections
9.  Connection Validation
10. Connection Troubleshooting

### M10 --- First LWflow Automation

1.  Creating First Workflow
2.  Manual Trigger
3.  Adding Action Node
4.  Configuring Parameters
5.  Connecting Nodes
6.  Executing Workflow
7.  Viewing Execution Results
8.  Inspecting Node Output
9.  Saving Workflow
10. First Automation Project

### M11 --- Trigger Fundamentals

1.  Trigger Overview
2.  Manual Trigger
3.  Schedule Trigger
4.  Webhook Trigger
5.  Form Trigger
6.  App Event Triggers
7.  Polling Triggers
8.  Trigger Configuration
9.  Trigger Testing
10. Trigger Activation

### M12 --- Scheduling & Time Management

1.  Date Fundamentals
2.  Time Fundamentals
3.  Schedule Intervals
4.  Cron Introduction
5.  Daily Scheduling
6.  Weekly Scheduling
7.  Monthly Scheduling
8.  Timezone Settings
9.  Business Hours Automation
10. Recurring Automation

### M13 --- Event-Based Automation

1.  Event Fundamentals
2.  Event Triggers
3.  Application Events
4.  Record Creation Events
5.  Record Update Events
6.  Record Deletion Events
7.  Event Monitoring
8.  Event Filtering
9.  Event Processing
10. Event-Based Projects

### M14 --- Trigger Configuration

1.  Trigger Selection
2.  Trigger Parameters
3.  Trigger Conditions
4.  Trigger Authentication
5.  Trigger Data
6.  Trigger Testing
7.  Trigger Response
8.  Trigger Activation
9.  Trigger Deactivation
10. Trigger Troubleshooting

### M15 --- Automation Scheduling Projects

1.  Daily Reminder Automation
2.  Weekly Report Automation
3.  Monthly Report Automation
4.  Scheduled Email Automation
5.  Scheduled Data Collection
6.  Recurring Notifications
7.  Calendar Reminders
8.  Scheduled Backup Workflow
9.  Business Hours Workflow
10. Scheduling Project

### M16 --- Understanding Workflow Data

1.  Data Fundamentals
2.  JSON Introduction
3.  JSON Objects
4.  JSON Arrays
5.  Data Fields
6.  Data Types
7.  Multiple Items
8.  Nested Data
9.  Input Data
10. Output Data

### M17 --- Data Inspection

1.  Input Inspection
2.  Output Inspection
3.  JSON View
4.  Table View
5.  Schema View
6.  Field Inspection
7.  Item Inspection
8.  Execution Data
9.  Data Flow Tracking
10. Data Inspection Practice

### M18 --- Data Transformation

1.  Edit Fields Node
2.  Adding Fields
3.  Removing Fields
4.  Renaming Fields
5.  Updating Values
6.  Changing Data Types
7.  Combining Fields
8.  Splitting Fields
9.  Data Formatting
10. Transformation Practice

### M19 --- Data Processing

1.  Single Item Processing
2.  Multiple Item Processing
3.  Loop Over Items
4.  Batch Processing
5.  Item Matching
6.  Merge Data
7.  Aggregate Data
8.  Remove Duplicates
9.  Data Validation
10. Processing Practice

### M20 --- Data Mapping & Formatting

1.  Data Mapping Fundamentals
2.  Field Mapping
3.  Input Mapping
4.  Output Mapping
5.  Dynamic Values
6.  Text Formatting
7.  Date Formatting
8.  Number Formatting
9.  Data Conversion
10. Mapping Projects

### M21 --- Integration Fundamentals

1.  App Integration Overview
2.  Available Integrations
3.  Searching Applications
4.  Selecting App Nodes
5.  Connecting Accounts
6.  Choosing Operations
7.  Selecting Resources
8.  Configuring Parameters
9.  Testing Integrations
10. Managing Integrations

### M22 --- Google Workspace Automation

1.  Google Account Connection
2.  Google Sheets Integration
3.  Reading Spreadsheet Rows
4.  Adding Spreadsheet Rows
5.  Updating Spreadsheet Data
6.  Google Drive Integration
7.  Google Docs Integration
8.  Gmail Integration
9.  Google Calendar Integration
10. Google Workspace Projects

### M23 --- Communication Automation

1.  Email Automation
2.  Gmail Integration
3.  Telegram Integration
4.  Slack Integration
5.  Discord Integration
6.  Microsoft Teams Integration
7.  WhatsApp Integration
8.  Message Formatting
9.  Notification Routing
10. Communication Projects

### M24 --- Productivity Integrations

1.  Notion Integration
2.  Airtable Integration
3.  Trello Integration
4.  Asana Integration
5.  ClickUp Integration
6.  Todoist Integration
7.  Calendar Automation
8.  Task Creation
9.  Task Updates
10. Productivity Projects

### M25 --- Business Application Integrations

1.  CRM Integration
2.  Customer Data Integration
3.  Sales Automation
4.  Marketing Automation
5.  E-commerce Integration
6.  Payment Event Integration
7.  Customer Support Integration
8.  Inventory Integration
9.  Business Notifications
10. Business Integration Projects

### M26 --- Conditional Automation

1.  Condition Fundamentals
2.  IF Node Configuration
3.  True Output
4.  False Output
5.  Multiple Conditions
6.  AND Conditions
7.  OR Conditions
8.  Comparison Operators
9.  String Conditions
10. Number Conditions

### M27 --- Workflow Branching

1.  Branching Fundamentals
2.  Multiple Branches
3.  Switch Node
4.  Route Selection
5.  Multiple Paths
6.  Branch Merging
7.  Conditional Routing
8.  Default Routes
9.  Branch Testing
10. Branching Projects

### M28 --- Workflow Control Nodes

1.  Merge Node
2.  Wait Node
3.  Loop Over Items
4.  Stop and Error Node
5.  Execute Sub-workflow
6.  Workflow Continuation
7.  Workflow Stopping
8.  Multiple Execution Paths
9.  Control Flow Testing
10. Control Flow Projects

### M29 --- Expressions for Users

1.  Expression Fundamentals
2.  Expression Editor
3.  Dynamic Values
4.  Field References
5.  Node References
6.  Text Expressions
7.  Number Expressions
8.  Date Expressions
9.  Expression Testing
10. Expression Practice

### M30 --- Advanced Workflow Logic

1.  Multi-Condition Workflows
2.  Nested Conditions
3.  Complex Branching
4.  Dynamic Routing
5.  Sequential Processing
6.  Parallel Processing
7.  Conditional Loops
8.  Workflow Synchronization
9.  Complex Workflow Testing
10. Advanced Logic Projects

### M31 --- Webhook Fundamentals

1.  What is a Webhook?
2.  Webhook URL
3.  Test Webhook
4.  Production Webhook
5.  HTTP Methods
6.  Receiving Data
7.  Sending Responses
8.  Webhook Parameters
9.  Webhook Testing
10. Webhook Troubleshooting

### M32 --- Webhook Data Processing

1.  Webhook Input Data
2.  JSON Payloads
3.  Query Parameters
4.  Path Parameters
5.  Headers
6.  Request Body
7.  Response Body
8.  Response Codes
9.  Data Validation
10. Webhook Projects

### M33 --- Forms & User Input

1.  Forms Introduction
2.  Form Trigger
3.  Form Fields
4.  Text Input
5.  Number Input
6.  Dropdown Input
7.  Checkbox Input
8.  Form Submission
9.  Form Data Processing
10. Form Automation Projects

### M34 --- HTTP Request Usage

1.  HTTP Request Introduction
2.  API URL
3.  GET Requests
4.  POST Requests
5.  PUT Requests
6.  PATCH Requests
7.  DELETE Requests
8.  Request Headers
9.  Query Parameters
10. Response Handling

### M35 --- API Integration for Users

1.  API Fundamentals
2.  API Documentation
3.  API Endpoints
4.  API Authentication
5.  API Keys
6.  JSON Responses
7.  API Pagination
8.  API Rate Limits
9.  API Error Responses
10. API Integration Projects

### M36 --- Credentials Management

1.  What are Credentials?
2.  Credential Types
3.  Creating Credentials
4.  Connecting Accounts
5.  API Key Basics
6.  OAuth Connection Basics
7.  Credential Selection
8.  Credential Testing
9.  Credential Updates
10. Credential Troubleshooting

### M37 --- User-Level Security

1.  Account Security
2.  Password Safety
3.  Two-Factor Authentication
4.  Credential Safety
5.  API Key Safety
6.  Sensitive Data Handling
7.  Personal Data Protection
8.  Access Permissions
9.  Workflow Sharing Safety
10. Security Best Practices

### M38 --- Execution Management

1.  Execution Fundamentals
2.  Manual Execution
3.  Automatic Execution
4.  Test Execution
5.  Production Execution
6.  Execution Status
7.  Successful Executions
8.  Failed Executions
9.  Execution History
10. Re-running Executions

### M39 --- Error Handling

1.  Understanding Errors
2.  Node Errors
3.  Workflow Errors
4.  Error Messages
5.  Error Details
6.  Retry Fundamentals
7.  Error Output
8.  Error Trigger
9.  Error Workflow
10. Error Handling Projects

### M40 --- Monitoring & Troubleshooting

1.  Workflow Monitoring
2.  Execution Monitoring
3.  Node Monitoring
4.  Error Monitoring
5.  Execution Logs
6.  Performance Inspection
7.  Failed Workflow Analysis
8.  Troubleshooting Methods
9.  Workflow Health
10. Monitoring Projects

### M41 --- AI Fundamentals

1.  AI Automation Introduction
2.  AI Nodes Overview
3.  AI Models Introduction
4.  Model Credentials
5.  Basic AI Workflow
6.  Prompt Fundamentals
7.  Text Generation
8.  Text Summarization
9.  AI Output Handling
10. AI Automation Projects

### M42 --- AI-Powered Workflows

1.  AI Email Assistant
2.  AI Customer Support
3.  AI Text Classification
4.  AI Data Extraction
5.  AI Content Generation
6.  AI Document Summarization
7.  AI Chatbot Basics
8.  AI Agent Introduction
9.  Human Approval Workflow
10. AI Workflow Projects

### M43 --- AI Agents for Users

1.  Agent Fundamentals
2.  AI Agent Node
3.  Agent Instructions
4.  Agent Tools
5.  Tool Connections
6.  Agent Memory
7.  Agent Execution
8.  Agent Responses
9.  Agent Testing
10. AI Agent Projects

### M44 --- AI Data & Documents

1.  Document Processing
2.  Text Extraction
3.  PDF Processing
4.  Document Summarization
5.  Information Extraction
6.  Text Classification
7.  Structured AI Output
8.  Document Question Answering
9.  AI Data Validation
10. Document Automation Projects

### M45 --- Advanced AI Automation

1.  Multi-Step AI Workflows
2.  Multi-Agent Introduction
3.  AI Tool Calling
4.  AI Workflow Routing
5.  AI Approval Processes
6.  AI Content Pipelines
7.  AI Customer Service
8.  AI Research Automation
9.  AI Workflow Monitoring
10. Advanced AI Projects

### M46 --- Workflow Organization & Management

1.  Workflow Naming Standards
2.  Workflow Documentation
3.  Workflow Organization
4.  Workflow Duplication
5.  Workflow Import
6.  Workflow Export
7.  Workflow Sharing
8.  Workflow Version Management
9.  Workflow Archiving
10. Workflow Maintenance

### M47 --- Production Workflow Practices

1.  Test vs Production Workflows
2.  Workflow Activation
3.  Production Credentials
4.  Production Webhooks
5.  Execution Management
6.  Error Notifications
7.  Retry Strategies
8.  Workflow Reliability
9.  Data Backup Basics
10. Production Best Practices

### M48 --- Automation Optimization

1.  Workflow Simplification
2.  Node Reduction
3.  Data Optimization
4.  Execution Optimization
5.  API Call Optimization
6.  Batch Processing
7.  Workflow Reusability
8.  Resource Awareness
9.  Performance Monitoring
10. Optimization Projects

### M49 --- Real-World Automation Projects

1.  Email Management System
2.  Lead Collection System
3.  Customer Notification System
4.  Google Sheets Management
5.  Telegram Alert System
6.  Form Processing System
7.  Customer Support Automation
8.  Social Media Automation
9.  Business Report Automation
10. End-to-End Business Automation

### M50 --- Complete LWflow User Mastery

1.  LWflow Fundamentals Assessment
2.  Workflow Creation Assessment
3.  Node Configuration Assessment
4.  Trigger Configuration Assessment
5.  Data Handling Assessment
6.  App Integration Assessment
7.  Workflow Logic Assessment
8.  API & Webhook Assessment
9.  AI Automation Assessment
10. Complete LWflow Capstone Project

------------------------------------------------------------------------

# 5. Platforms & Technical Architecture

Build Android and Web clients that use a shared backend and shared
domain model. Avoid implementing business rules separately in each
client.

## 5.1 Architecture principles

-   API-first architecture.
-   Shared authentication and user identity.
-   Shared curriculum and lesson data.
-   Shared progress and completion state.
-   Server-side authorization.
-   Clear separation of presentation, domain logic, data access, and
    infrastructure.
-   Modular code with explicit boundaries.
-   Responsive design for phones, tablets, and desktop browsers.
-   Offline-tolerant reading experience where practical.
-   Observability, logging, error reporting, and backups.
-   Secure defaults and privacy-conscious data collection.

## 5.2 Suggested technology stack

Choose stable, actively maintained versions at implementation time.
Verify compatibility before installing packages.

**Recommended baseline:**

-   Web frontend: Next.js with TypeScript.
-   UI: React with an accessible component system and a consistent
    design-token layer.
-   Android: Kotlin with Jetpack Compose.
-   Backend: TypeScript with NestJS or an equivalent structured backend
    framework.
-   API: REST with OpenAPI documentation; use WebSockets only where
    real-time behavior is needed.
-   Database: PostgreSQL.
-   ORM/data access: Prisma or Drizzle; choose one and use it
    consistently.
-   Authentication: secure session-based authentication for Web and
    token-based mobile authentication with refresh-token rotation, or a
    trusted identity provider.
-   File/media storage: S3-compatible object storage.
-   Cache/queues: Redis only when justified by actual requirements.
-   Testing: unit, integration, API, UI, and end-to-end tests.
-   Deployment: Docker-based environments and a documented CI/CD
    pipeline.

This is a recommended baseline, not permission to add unnecessary
complexity. If the existing repository already uses a sound stack,
evaluate it before proposing a migration. Do not use a WebView wrapper
as a substitute for a real Android application unless the product owner
explicitly approves that trade-off.

## 5.3 Logical system components

1.  Android application.
2.  Web application.
3.  Backend API.
4.  Authentication and authorization module.
5.  User profile module.
6.  Curriculum/catalog module.
7.  Lesson/content module.
8.  Progress tracking module.
9.  Quiz and assessment module.
10. Search module.
11. Admin/content management module.
12. Media/file service.
13. Notification service.
14. Analytics and audit module.
15. Background job worker, if required.

------------------------------------------------------------------------

# 6. Core Functional Requirements

## 6.1 Authentication

Implement:

-   Sign-up.
-   Sign-in.
-   Sign-out.
-   Email verification, if email-based accounts are used.
-   Forgot-password and reset-password flow.
-   Secure session/token handling.
-   Refresh-token rotation and revocation where applicable.
-   Account profile.
-   Account deletion request and data deletion workflow.
-   Clear loading, success, and error states.

Security requirements:

-   Never store plaintext passwords.
-   Use a modern password hashing algorithm through a trusted
    library/provider.
-   Never embed private API secrets in Android or Web client code.
-   Apply rate limits to authentication endpoints.
-   Avoid revealing whether an email address is registered.
-   Validate all input on the server.
-   Use secure, HTTP-only, SameSite cookies for browser sessions where
    applicable.
-   Protect against CSRF when cookie-based authentication is used.
-   Store mobile secrets in Android Keystore-backed secure storage.
-   Do not log passwords, tokens, or sensitive user data.

If social sign-in is included, implement provider verification on the
backend and document the configuration.

## 6.2 Home dashboard

Display:

-   Greeting and learner profile.
-   Continue Learning card.
-   Overall completion percentage.
-   Completed sections / total sections.
-   Current category.
-   Current milestone.
-   Recent learning activity.
-   Recommended next lesson.
-   Category overview.
-   Search entry point.
-   Notifications entry point, if notifications are implemented.

The dashboard must be useful for both new and returning users. Show a
helpful empty state for users who have not started learning.

## 6.3 Category explorer

Each category card should show:

-   Category number.
-   Category title.
-   Short description.
-   Milestone count.
-   Completion progress.
-   Locked, available, or completed status if curriculum prerequisites
    are enabled.

Category detail screen:

-   Category title and description.
-   Milestone list in the correct order.
-   Progress summary.
-   Continue button.
-   Clear milestone status.

Do not lock the curriculum by default. If a sequential learning mode is
added, make it configurable and explain why content is locked.

## 6.4 Milestone detail

Show:

-   Milestone ID and title.
-   Category breadcrumb.
-   Learning objectives.
-   Short introduction.
-   Ten ordered sections.
-   Completion count and percentage.
-   Estimated duration, only when content estimates are available.
-   Previous and next milestone navigation.

## 6.5 Section lesson screen

Every lesson must support structured content:

1.  Section title.
2.  Learning objectives.
3.  Short introduction.
4.  Explanation.
5.  Key concepts.
6.  Step-by-step instructions.
7.  Practical example.
8.  Code or JSON sample where relevant.
9.  Expected output.
10. Common mistakes.
11. Troubleshooting tips.
12. Practice task.
13. Knowledge-check questions.
14. Summary.
15. Mark Complete action.
16. Previous and Next navigation.

Do not fabricate product behavior, UI labels, screenshots, or
integration capabilities. Mark content that needs technical review. Keep
lesson content versioned so corrections do not silently corrupt progress
history.

## 6.6 Progress tracking

Track:

-   Section completion.
-   Milestone completion.
-   Category completion.
-   Overall course completion.
-   Last opened lesson.
-   Last completed lesson.
-   Learning activity timestamps.
-   Quiz attempts and scores.
-   Optional bookmarks and notes.

Progress rules:

-   A section is complete only when the learner explicitly completes it
    or satisfies a clearly defined completion rule.
-   Milestone completion is derived from its required sections.
-   Category completion is derived from its milestones.
-   Overall progress is derived from the 500 sections.
-   Avoid counting duplicate completion events more than once.
-   Sync progress between Android and Web.
-   Handle offline updates and conflict resolution carefully if offline
    completion is supported.

## 6.7 Search

Provide search across:

-   Categories.
-   Milestones.
-   Sections.
-   Lesson titles.
-   Lesson body content, if indexed.

Include:

-   Search suggestions.
-   Clear search.
-   Empty state.
-   No-results state.
-   Loading state.
-   Relevant result snippets.
-   Navigation to the selected lesson.

## 6.8 Quiz and assessment

Support:

-   Multiple-choice questions.
-   True/false questions.
-   Multiple-select questions where appropriate.
-   Explanation for correct answers.
-   Score and attempt history.
-   Optional pass thresholds.
-   Review of previous answers.

Do not expose answer keys in client-delivered data before the learner
submits an answer. Validate scoring on the backend.

## 6.9 Bookmarks and notes

Allow users to:

-   Bookmark a lesson.
-   Remove a bookmark.
-   Add private notes to a section.
-   Edit and delete their notes.
-   View saved lessons.

Notes must be private to the user unless an explicit sharing feature is
implemented.

## 6.10 Admin and content management

Create role-based admin capabilities for authorized content managers:

-   Create and edit categories.
-   Create and edit milestones.
-   Create and edit sections.
-   Reorder curriculum items.
-   Draft, review, publish, and archive lessons.
-   Manage lesson content blocks.
-   Manage quizzes and question explanations.
-   Preview lessons before publishing.
-   Track content version and author.
-   View audit history.

Use explicit permissions such as learner, content editor, and
administrator. Do not rely on hiding admin UI alone; enforce permissions
in the backend.

------------------------------------------------------------------------

# 7. UI/UX Design System

Create a professional, modern, calm learning experience. The interface
should feel like a high-quality education product, not a generic admin
template.

## 7.1 Brand direction

-   Product name: LWflow.
-   Tagline: Learn · Build · Automate.
-   Visual style: modern, clean, friendly, focused, professional.
-   Use a consistent logo/wordmark and app icon.
-   Use design tokens for color, spacing, typography, radii, shadows,
    and elevation.
-   Provide light and dark themes.
-   Maintain sufficient color contrast.
-   Do not rely on color alone to communicate completion or errors.

## 7.2 Core design components

Create reusable components for:

-   App header.
-   Navigation bar / side navigation.
-   Category card.
-   Milestone card.
-   Section list item.
-   Progress bar.
-   Progress ring, if useful.
-   Status badge.
-   Search field.
-   Filter and sort controls.
-   Lesson content blocks.
-   Code block with copy action.
-   Callout / tip / warning.
-   Quiz question and answer option.
-   Empty state.
-   Loading skeleton.
-   Error state.
-   Confirmation dialog.
-   Toast/snackbar.
-   Bottom navigation on Android.
-   Responsive navigation on Web.

## 7.3 Required screens

### Shared product screens

1.  Splash / launch.
2.  Onboarding.
3.  Sign up.
4.  Sign in.
5.  Forgot password.
6.  Home dashboard.
7.  Category explorer.
8.  Category detail.
9.  Milestone detail.
10. Section lesson.
11. Quiz.
12. Search results.
13. Bookmarks.
14. Learning history.
15. Profile.
16. Settings.
17. Notifications.
18. Help / support.
19. Offline state.
20. Not-found / error state.

### Admin screens

1.  Admin dashboard.
2.  Category management.
3.  Milestone management.
4.  Section editor.
5.  Lesson preview.
6.  Quiz editor.
7.  User and role management.
8.  Audit history.

Do not build every admin screen before the learner journey works.
Prioritize the learner MVP.

## 7.4 Android UX

-   Follow Android platform navigation conventions.
-   Use Jetpack Compose and Material 3 principles.
-   Support system back behavior.
-   Handle keyboard, safe areas, status bar, and navigation bar
    correctly.
-   Provide accessible touch targets.
-   Support dynamic font scaling.
-   Preserve scroll position when returning from a lesson.
-   Handle app lifecycle and interrupted requests.
-   Provide a clear offline and retry experience.
-   Avoid unnecessary permission requests.

## 7.5 Web UX

-   Responsive layouts for mobile, tablet, laptop, and wide desktop.
-   Keyboard-accessible navigation.
-   Semantic HTML.
-   Proper focus indicators.
-   Accessible dialogs and menus.
-   Route-level loading and error handling.
-   Shareable deep links to categories, milestones, and lessons.
-   Avoid horizontal overflow at small widths.

## 7.6 Accessibility

Target WCAG 2.2 AA for Web where applicable and strong Android
accessibility practices:

-   Screen-reader labels.
-   Logical focus order.
-   Keyboard access.
-   Contrast compliance.
-   Text scaling.
-   Reduced-motion consideration.
-   Meaningful error messages.
-   Accessible form validation.
-   Captions or transcripts for instructional video content.

------------------------------------------------------------------------

# 8. Data Model

Design and document a normalized relational schema. Suggested entities:

## 8.1 Identity

-   `users`
-   `user_profiles`
-   `roles`
-   `permissions`
-   `user_roles`
-   `sessions` or refresh-token records

## 8.2 Curriculum

-   `categories`
-   `milestones`
-   `sections`
-   `lesson_versions`
-   `lesson_blocks`
-   `curriculum_publications`

## 8.3 Learning

-   `section_progress`
-   `milestone_progress` (optional derived/cache table)
-   `category_progress` (optional derived/cache table)
-   `learning_activity`
-   `bookmarks`
-   `user_notes`

## 8.4 Assessments

-   `quizzes`
-   `questions`
-   `answer_options`
-   `quiz_attempts`
-   `quiz_responses`

## 8.5 Platform

-   `notifications`
-   `user_preferences`
-   `audit_logs`
-   `media_assets`

Database requirements:

-   Use primary keys and foreign keys.
-   Add unique constraints for category/milestone/section ordering and
    stable identifiers.
-   Add indexes for common lookups and user progress queries.
-   Use transactions for related writes.
-   Use UTC timestamps in storage and convert to local time in clients.
-   Include created/updated timestamps.
-   Define deletion and retention policies.
-   Use migrations; do not rely on manual production schema edits.
-   Document which progress values are authoritative and which are
    derived.

------------------------------------------------------------------------

# 9. API Design

Create a versioned API, for example `/api/v1`.

Suggested endpoint groups:

## Authentication

-   `POST /auth/register`
-   `POST /auth/login`
-   `POST /auth/logout`
-   `POST /auth/refresh`
-   `POST /auth/forgot-password`
-   `POST /auth/reset-password`
-   `GET /auth/me`

## Curriculum

-   `GET /categories`
-   `GET /categories/{categoryId}`
-   `GET /milestones/{milestoneId}`
-   `GET /sections/{sectionId}`
-   `GET /search`

## Progress

-   `GET /progress/overview`
-   `GET /progress/categories`
-   `GET /progress/milestones/{milestoneId}`
-   `GET /progress/sections/{sectionId}`
-   `PUT /progress/sections/{sectionId}`
-   `GET /learning/continue`

## Assessments

-   `GET /sections/{sectionId}/quiz`
-   `POST /quizzes/{quizId}/attempts`
-   `GET /quiz-attempts/{attemptId}`

## Bookmarks and notes

-   `GET /bookmarks`
-   `POST /bookmarks`
-   `DELETE /bookmarks/{bookmarkId}`
-   `GET /sections/{sectionId}/notes`
-   `POST /sections/{sectionId}/notes`
-   `PUT /notes/{noteId}`
-   `DELETE /notes/{noteId}`

## Admin

-   Admin-only CRUD endpoints for categories, milestones, sections,
    lesson versions, quizzes, users, roles, and audit records.

API requirements:

-   Validate request and response schemas.
-   Use consistent error response formats.
-   Return correct HTTP status codes.
-   Enforce authorization at the service/API layer.
-   Add pagination for collection endpoints.
-   Add filtering and sorting only where useful.
-   Document APIs with OpenAPI.
-   Add rate limits to sensitive endpoints.
-   Use idempotency for operations where duplicate requests could cause
    incorrect state.
-   Avoid exposing internal stack traces or secrets.

The endpoint list is a starting proposal. Adjust names and payloads to
fit the chosen framework, but document the final contract.

------------------------------------------------------------------------

# 10. Android and Web Synchronization

Both platforms must share the same account and server-backed learning
state.

Requirements:

1.  A user signs in on Android and Web using the same account.
2.  Completing a section on Android appears on Web after
    synchronization.
3.  Completing a section on Web appears on Android after
    synchronization.
4.  Last-opened lesson is synchronized.
5.  Bookmarks and notes are synchronized.
6.  Quiz attempts are stored consistently.
7.  Handle expired sessions safely.
8.  Show a clear sync status when useful.
9.  Avoid duplicate completion events.
10. Define conflict behavior for simultaneous updates.

Offline behavior:

-   Allow cached published lessons to be read offline where feasible.
-   Clearly label cached or stale content.
-   Queue eligible progress changes locally.
-   Sync when connectivity returns.
-   Resolve conflicts using documented rules and server authority.
-   Do not store private credentials or sensitive tokens in ordinary
    local storage.
-   Provide a way to retry failed sync operations.

Offline support should be introduced incrementally. Do not claim full
offline functionality until it is tested.

------------------------------------------------------------------------

# 11. Content Quality Standards

Every published lesson should be useful, accurate, and consistent.

Each section should include:

-   Clear title.
-   Beginner-friendly explanation.
-   Learning objectives.
-   Prerequisites, if any.
-   Step-by-step walkthrough.
-   Practical use case.
-   Example input and expected output.
-   Common mistakes.
-   Troubleshooting.
-   Practice activity.
-   Knowledge check.
-   Summary.
-   Related lessons.

Content rules:

-   Use plain, understandable English initially, with a structure that
    can support Telugu and other languages later.
-   Explain technical terms when first introduced.
-   Separate verified product facts from illustrative examples.
-   Avoid copying third-party documentation wholesale.
-   Include source references for technical claims where needed.
-   Review version-sensitive instructions before publishing.
-   Use screenshots only when they accurately match the product/version
    being taught.
-   Use safe sample data; never include real API keys, passwords, or
    personal information.
-   Keep content separate from application code so lessons can be
    updated without rebuilding the apps.

The 500 titles are the curriculum outline, not completed lesson content.
Do not mark all lessons as fully written merely because the titles
exist. Seed the catalog and build a content workflow that supports
gradual authoring and review.

------------------------------------------------------------------------

# 12. Security, Privacy & Compliance

Apply security from the beginning:

-   TLS for all network communication.
-   Secure password hashing through a trusted implementation.
-   Short-lived access tokens and refresh-token rotation if using token
    authentication.
-   Secure browser cookie configuration if using sessions.
-   Server-side role and resource authorization.
-   Input validation and output encoding.
-   Protection against SQL injection, XSS, CSRF, and insecure direct
    object references.
-   Rate limiting and abuse protection.
-   Safe file upload validation.
-   Restrict file size and content types.
-   Secrets stored in environment/secret management systems.
-   No secrets committed to source control.
-   Redact sensitive values from logs.
-   Audit sensitive admin actions.
-   Account export/deletion policy.
-   Privacy policy and terms pages before public launch.
-   Dependency vulnerability scanning.
-   Regular backup and restore tests.

Do not collect unnecessary personal information. Define retention
periods and deletion behavior. Have legal/privacy requirements reviewed
for the intended launch regions.

------------------------------------------------------------------------

# 13. Performance & Reliability

Set measurable targets and verify them rather than making unsupported
performance claims.

Consider:

-   Fast initial page rendering.
-   Efficient curriculum queries.
-   Pagination for large lists.
-   Caching of public curriculum content.
-   Image optimization and lazy loading.
-   Android startup and memory usage.
-   Avoiding unnecessary network calls.
-   Database query analysis.
-   Background processing for slow tasks.
-   Graceful handling of network timeouts.
-   Retry with backoff where safe.
-   Health and readiness endpoints.
-   Structured logs and error monitoring.
-   Backup and restore procedures.

Do not introduce microservices, Kubernetes, Redis, or complex
infrastructure unless actual scale or operational needs justify them.
Start with a modular monolith where appropriate.

------------------------------------------------------------------------

# 14. Testing Strategy

Implement tests throughout development.

## Unit tests

-   Progress calculation.
-   Curriculum ordering.
-   Completion rules.
-   Validation logic.
-   Authorization rules.
-   Quiz scoring.

## Backend integration tests

-   Authentication.
-   Curriculum retrieval.
-   Progress updates.
-   Cross-user access protection.
-   Quiz submission.
-   Bookmark and notes operations.
-   Admin permissions.

## Web tests

-   Navigation.
-   Responsive layouts.
-   Forms and validation.
-   Lesson rendering.
-   Progress display.
-   Search.
-   Accessibility basics.

## Android tests

-   Screen navigation.
-   ViewModel/state behavior.
-   Authentication flow.
-   Lesson rendering.
-   Progress updates.
-   Offline and retry states.
-   Accessibility behavior.

## End-to-end tests

At minimum verify:

1.  New user registers and signs in.
2.  User opens the dashboard.
3.  User browses a category.
4.  User opens a milestone.
5.  User opens a section.
6.  User completes the section.
7.  Progress updates correctly.
8.  User signs in on another platform.
9.  The same progress is visible.
10. User completes a quiz and sees the result.

Also test:

-   Invalid credentials.
-   Expired sessions.
-   Network interruption.
-   Duplicate completion requests.
-   Unauthorized admin access.
-   Empty search results.
-   Missing or unpublished lesson content.

------------------------------------------------------------------------

# 15. Delivery Roadmap

Develop in the following milestones. Each milestone must have acceptance
criteria and a working, tested result.

## Phase 0 --- Discovery & Architecture

1.  Inspect repository and tools.
2.  Confirm product scope.
3.  Select and document the stack.
4.  Create architecture diagrams.
5.  Define database schema.
6.  Define API contract.
7.  Define UI design system.
8.  Create project plan and risks.

**Exit criteria:** Architecture, scope, stack, and implementation plan
are documented and reviewed.

## Phase 1 --- Project Foundation

1.  Set up source control and branching.
2.  Initialize Web project.
3.  Initialize Android project.
4.  Initialize backend project.
5.  Configure shared types/contracts where appropriate.
6.  Configure formatting and linting.
7.  Configure testing.
8.  Configure development environments.
9.  Add environment variable templates.
10. Add setup documentation.

**Exit criteria:** All projects build locally and baseline tests pass.

## Phase 2 --- Backend & Database

1.  Configure PostgreSQL.
2.  Implement schema and migrations.
3.  Seed the 10 categories.
4.  Seed the 50 milestones.
5.  Seed the 500 section titles.
6.  Implement authentication.
7.  Implement curriculum APIs.
8.  Implement progress APIs.
9.  Implement authorization.
10. Add API documentation and integration tests.

**Exit criteria:** The API returns the curriculum and securely stores
per-user progress.

## Phase 3 --- Web MVP

1.  Implement brand shell and navigation.
2.  Implement authentication screens.
3.  Implement dashboard.
4.  Implement category explorer.
5.  Implement milestone detail.
6.  Implement lesson page.
7.  Implement completion actions.
8.  Implement progress overview.
9.  Implement search.
10. Add responsive and accessibility tests.

**Exit criteria:** A learner can complete the core learning journey on
Web.

## Phase 4 --- Android MVP

1.  Implement app shell and navigation.
2.  Implement authentication.
3.  Implement dashboard.
4.  Implement category explorer.
5.  Implement milestone detail.
6.  Implement lesson page.
7.  Implement completion actions.
8.  Implement progress overview.
9.  Implement search.
10. Test on multiple screen sizes and Android versions.

**Exit criteria:** A learner can complete the core learning journey on
Android.

## Phase 5 --- Cross-Platform Learning

1.  Implement shared progress behavior.
2.  Implement continue learning.
3.  Implement bookmarks.
4.  Implement notes.
5.  Implement quiz experience.
6.  Implement quiz history.
7.  Implement sync behavior.
8.  Implement retry and offline reading basics.
9.  Test cross-platform scenarios.
10. Fix synchronization defects.

**Exit criteria:** User learning state remains consistent across Web and
Android.

## Phase 6 --- Content & Admin

1.  Implement lesson content blocks.
2.  Implement content versioning.
3.  Implement draft and publish workflow.
4.  Implement category management.
5.  Implement milestone management.
6.  Implement section editor.
7.  Implement quiz editor.
8.  Implement role-based admin access.
9.  Add audit logs.
10. Publish reviewed initial lessons.

**Exit criteria:** Authorized editors can maintain curriculum without
code changes.

## Phase 7 --- Quality & Release

1.  Complete security review.
2.  Complete accessibility review.
3.  Complete performance review.
4.  Complete automated test suite.
5.  Configure CI/CD.
6.  Configure production environment.
7.  Configure monitoring and alerts.
8.  Test backups and restore.
9.  Prepare Android release build.
10. Prepare Web production release and documentation.

**Exit criteria:** Release checklist is complete, critical defects are
resolved, and deployment/rollback procedures are documented.

------------------------------------------------------------------------

# 16. MVP Scope --- Build This First

Do not attempt to build every advanced feature at once.

The first usable release must include:

-   LWflow branding.
-   Sign up and sign in.
-   Dashboard.
-   10 categories.
-   50 milestones.
-   500 section titles.
-   Section lesson page with structured content support.
-   Mark section complete.
-   Progress tracking.
-   Continue learning.
-   Search by title.
-   Responsive Web application.
-   Native Android application.
-   Shared backend and database.
-   Cross-platform progress synchronization.
-   Basic admin seeding or content management.
-   Error, loading, and empty states.

Can be deferred until after MVP:

-   Push notifications.
-   Advanced analytics.
-   Certificates.
-   Gamification and badges.
-   Community discussion.
-   AI tutor.
-   Downloadable lesson packs.
-   Advanced offline mode.
-   Subscription and payment features.
-   Multi-tenant organizations.

Do not add payments or subscriptions unless explicitly approved.

------------------------------------------------------------------------

# 17. Repository & Code Quality Requirements

Create a clear repository structure appropriate to the chosen stack. A
possible high-level layout:

``` text
lwflow/
  apps/
    web/
    android/
    api/
    admin/                 # Optional; can initially live in web
  packages/
    contracts/
    shared/
    design-tokens/
  infrastructure/
    docker/
    deployment/
  docs/
    architecture/
    api/
    database/
    decisions/
    operations/
  scripts/
  README.md
  .env.example
```

Adapt this structure to framework conventions. Do not create empty
packages merely to match the diagram.

Code quality requirements:

-   Strong typing.
-   Clear naming.
-   Small, focused modules.
-   Reusable UI components.
-   Explicit error handling.
-   No duplicated business rules across clients.
-   No giant components or service classes.
-   No hard-coded secrets.
-   No unexplained magic values.
-   No fake API responses in production paths.
-   No dead navigation links.
-   No placeholder buttons that appear functional but do nothing.
-   No swallowed exceptions.
-   No disabling tests to make builds pass.
-   No committing generated secrets, local databases, or build
    artifacts.

Add comments for non-obvious decisions, not for every line.

------------------------------------------------------------------------

# 18. Documentation Deliverables

Create and maintain:

1.  `README.md` --- project overview and quick start.
2.  `docs/architecture/system-overview.md`
3.  `docs/architecture/architecture-decisions.md`
4.  `docs/architecture/android-architecture.md`
5.  `docs/architecture/web-architecture.md`
6.  `docs/architecture/backend-architecture.md`
7.  `docs/database/schema.md`
8.  `docs/api/openapi.yaml` or generated OpenAPI docs.
9.  `docs/content/curriculum-guide.md`
10. `docs/security/security-checklist.md`
11. `docs/testing/test-strategy.md`
12. `docs/deployment/deployment-guide.md`
13. `docs/operations/backup-and-restore.md`
14. `docs/operations/troubleshooting.md`
15. `CHANGELOG.md`

Update documentation when implementation decisions change.

------------------------------------------------------------------------

# 19. Definition of Done

A feature is complete only when:

-   The user requirement is implemented.
-   UI states are implemented: loading, success, empty, error, and
    disabled where applicable.
-   Data validation is present.
-   Backend authorization is enforced.
-   Relevant automated tests pass.
-   Lint and type checks pass.
-   Web and Android behavior is consistent where required.
-   Accessibility has been considered.
-   No secrets or sensitive data are exposed.
-   Documentation is updated.
-   The feature has been manually verified in the relevant environment.

For every development milestone, report:

1.  What was implemented.
2.  Files/modules changed.
3.  Database/API changes.
4.  Tests executed and their results.
5.  Build status.
6.  Known limitations.
7.  Next milestone.

Never report a passing test or successful build unless it was actually
run.

------------------------------------------------------------------------

# 20. First Task --- Start the Project Correctly

Begin now with **Phase 0: Discovery & Architecture**.

Perform these actions in order:

1.  Inspect the current repository and list its top-level files and
    folders.
2.  Identify whether the repository is empty, an existing application,
    or an existing LWflow project.
3.  Identify installed runtimes, package managers, Android tooling, and
    available build tools.
4.  Inspect existing code and documentation before selecting a stack.
5.  Recommend the final architecture for Android + Web + backend.
6.  Explain the major technology choices and trade-offs.
7.  Propose the initial database schema and API boundaries.
8.  Propose the screen navigation structure for both platforms.
9.  Create a prioritized implementation backlog.
10. Identify risks, assumptions, and dependencies.

**Do not immediately generate the entire application in one response.**
First produce the discovery report and implementation plan. Then
implement Phase 1 in small steps, verifying each step before moving
forward.

If a tool or environment is unavailable, state exactly what is
unavailable and provide the next practical action. Do not pretend to
have inspected, installed, built, deployed, or tested anything that you
could not access.

------------------------------------------------------------------------

# 21. Final Product Standard

Deliver LWflow as a cohesive product:

-   One brand.
-   One curriculum.
-   One source of truth for learning progress.
-   Two polished clients: Android and Web.
-   One secure backend.
-   One maintainable content system.
-   Consistent user experience.
-   Reliable cross-platform synchronization.
-   Tested, documented, and deployable software.

**Primary objective:** Build a professional learning platform that takes
a user from the first introduction to automation through 50 milestones
and 500 structured sections, while making learning progress seamless
across Android and Web.

**Start with repository discovery, architecture, and a verified
implementation plan.**
