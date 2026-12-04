# LWflow – Phase 1: Project Foundation Audit

## Role
Act as a Senior Android Architect, Kotlin Engineer, QA Lead, and Application Auditor.

## Objective
Perform the first phase of a complete technical audit of the existing LWflow Android project.

This phase is **Project Foundation Audit only**. Establish an accurate understanding of the real project structure, build health, architecture, dependencies, and current implementation before auditing individual UI and feature modules.

**Do not implement fixes during this audit.**

## 1. Complete Project Inspection
Inspect the actual source project, including:
- Project and module structure
- Gradle settings, wrapper, and build files
- Kotlin source organization
- Android manifests and permissions
- Navigation and dependency injection
- Networking and API clients
- Database and local persistence
- Background work and services
- Resources, themes, fonts, icons, and assets
- Existing tests and build variants
- Debug and release configuration

Record actual files and modules. Do not assume documented or proposed modules exist.

## 2. Build and Configuration Audit
Check:
- Gradle, Android Gradle Plugin, Kotlin, Java, and SDK compatibility
- Dependency versions, conflicts, and missing dependencies
- Manifest declarations and permissions
- Debug/release configuration and signing safety
- Build warnings and errors
- Repository or dependency download issues

Run compilation and tests where possible. Record exact commands and results. Never claim a build passed unless it completed successfully.

## 3. Architecture Audit
Evaluate:
- UI, domain, and data separation
- Module boundaries and dependency direction
- State management and lifecycle handling
- Navigation architecture
- Repository and service patterns
- Error handling
- Coroutine and Flow usage
- Background task handling
- Threading and main-thread safety
- Reusability, maintainability, duplicate logic, and dead code

Support findings with exact source locations.

## 4. Code Quality and Reliability
Inspect for:
- TODO, FIXME, placeholders, and stubs
- Empty or incomplete functions
- Hardcoded values that should be configurable
- Fake success responses or production mock data
- Unsafe null handling and unhandled exceptions
- Memory/lifecycle risks
- Deprecated APIs
- Missing validation
- Sensitive data in logs

Verify issues; do not label unfamiliar code as broken without evidence.

## 5. Existing vs Missing Feature Inventory
For every feature, assign one status:
- IMPLEMENTED – implementation exists and evidence supports it
- PARTIAL – some behavior exists but important parts are incomplete
- PLACEHOLDER – UI/scaffolding exists without real functionality
- MISSING – no implementation found after checking relevant locations
- NOT VERIFIED – source inspection cannot establish runtime behavior

Audit these LWflow areas:
- Home and navigation
- AI Chat
- AI Workflow
- AI provider/model connections
- Image, video, and audio generation
- Workflow builder and execution
- Node registry and node configuration
- App integrations and OAuth
- MCP servers
- Chrome/browser functionality
- Terminal functionality
- Execution history and logs
- Files and data management
- Security and permissions
- Settings and account features

Do not mark a feature fully working just because a screen or class exists.

## 6. Security Baseline
Inspect:
- API key and credential storage
- Android Keystore usage
- Secrets in source/resources
- Sensitive logging
- Network security and cleartext traffic
- Exported components
- Intent and deep-link validation
- Runtime permissions
- WebView/browser security
- Backup/data-extraction rules
- Authentication and session handling

This is an initial code-level review, not a penetration test or security certification. State what requires runtime/backend testing.

## 7. Findings and Priorities
Classify findings:
- CRITICAL – security exposure, data loss, app cannot start/build, or core functionality blocked
- HIGH – major feature or reliability failure
- MEDIUM – significant defect with a workaround
- LOW – minor defect or maintainability concern
- INFO – observation or recommendation

For every finding include:
1. Finding ID and priority
2. Affected module/feature
3. Exact file path and class/function
4. Evidence
5. User/system impact
6. Recommended fix
7. Test needed to verify the fix
8. Whether runtime verification is required

Avoid duplicate findings.

## 8. Required Deliverables
### A. Project Structure Map
Actual modules, important packages, and responsibilities.

### B. Build Health Report
Commands run, results, errors, warnings, and environment limitations.

### C. Architecture Assessment
Actual architecture and risks.

### D. Existing vs Missing Feature Matrix
All LWflow areas listed above with evidence-based statuses.

### E. Security Baseline Findings
Verified issues and items requiring further testing.

### F. Prioritized Issue Register
Findings ordered by severity.

### G. Recommended Next Audit Sequence
After this foundation audit, proceed in this order:
1. Complete UI Audit
2. Node System Deep Audit
3. Workflow Audit
4. AI System Audit
5. App Integration Audit
6. Terminal Audit
7. Backend, Security, and Performance Audit
8. Complete End-to-End Testing

Explain dependencies if evidence suggests the order should change.

## Strict Rules
- Audit only. Do not modify, delete, rename, or generate production source files.
- Do not redesign UI during this phase.
- Do not rewrite architecture based on assumptions.
- Do not create placeholder modules and call them implemented.
- Do not claim APIs, integrations, or features work without evidence.
- Do not invent file paths, test results, or issue counts.
- Preserve existing functionality.
- If source files, backend services, APIs, or credentials are unavailable, state that clearly.
- Separate confirmed facts, inferences, and unverified items.
- Do not begin fixes until the report is complete and the project owner approves them.

## Final Response Format
Start with an executive summary, then provide:
1. Project overview
2. Build status
3. Architecture findings
4. Feature inventory
5. Security findings
6. Prioritized issues
7. Recommended next audit phase
8. Exact limitations and unverified areas

Be precise, evidence-based, and transparent. Understand the real LWflow project before changing anything.
