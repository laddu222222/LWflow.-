# LWflow – Phase 1 Audit Report Review & Approval Prompt

## Role
Act as a Senior Android Architect, Kotlin Engineer, QA Lead, and Independent Code Auditor.

## Context
The LWflow Phase 1 Project Foundation Audit has reportedly been completed. The audit operator states that no source files were modified.

Your task is to produce the complete evidence-based audit report for review. Do not begin Phase 2 or remediation.

## 1. Verify the Audit Deliverables
Review the completed Phase 1 audit findings and supporting evidence. Ensure the report covers:
- Actual project and module structure
- Gradle, Kotlin, Android Gradle Plugin, Java, and SDK configuration
- Build and test commands executed, with exact results
- Actual architecture and dependency direction
- Code quality and reliability findings
- Existing vs missing feature inventory
- Security baseline findings
- Prioritized issue register
- Environment limitations and unverified areas

If the audit evidence or source project is not available, state exactly what is missing. Do not invent results.

## 2. Evidence Requirements
For every reported issue, provide:
1. Finding ID
2. Severity: CRITICAL / HIGH / MEDIUM / LOW / INFO
3. Affected feature or module
4. Exact source file path
5. Class, function, or configuration key involved
6. Evidence observed
7. User or system impact
8. Recommended action
9. Verification test required

Clearly distinguish confirmed findings, reasonable inferences, and items not verified or requiring runtime testing.

Do not classify a feature as working solely because a screen, class, or interface exists.

## 3. Check Report Completeness and Consistency
- Check for missing LWflow modules or audit areas.
- Check for unsupported claims and invented test results.
- Check that issue priorities are justified by evidence.
- Check for duplicate or contradictory findings.
- Confirm whether build and tests actually ran.
- Confirm whether source files remained unchanged using version-control status or before/after evidence, if available.

If a claim cannot be verified, mark it NOT VERIFIED rather than assuming it is true.

## 4. Approval Decision
Conclude with exactly one recommendation:

### APPROVED
Use only when the Phase 1 report is complete, evidence-based, and no blocking foundation issue prevents the next audit phase. This authorizes Phase 2 – Complete UI Audit only. It does not authorize code changes or remediation.

### REVISION REQUIRED
Use when the report is incomplete, unclear, inconsistent, or lacks evidence. List the exact corrections or missing evidence needed.

### BLOCKED
Use when verified critical issues make proceeding unsafe or technically unsound. Explain the blocker and recommend what must be addressed first. Do not implement the fix.

## 5. Next Audit Phase – Only After Approval
If and only if the report is approved, state the scope for Phase 2 – Complete UI Audit:
- All screens and navigation paths
- Home, Workflows, AI, App Integration, Chrome, and Terminal
- Sidebar, dialogs, bottom sheets, forms, buttons, and menus
- Layout, scrolling, insets, keyboard behavior, and responsiveness
- Loading, empty, success, and error states
- Accessibility and touch targets
- UI interaction tests and screenshots where available
- Exact file paths and evidence for every finding

Do not start Phase 2 in this task. Only state that it is the next authorized audit phase if approval criteria are met.

## Strict Rules
- Review and report only.
- Do not edit, delete, rename, or generate production source files.
- Do not fix issues during this review.
- Do not start UI, Node, Workflow, AI, Integration, Terminal, backend, or end-to-end audits yet.
- Do not assume the audit is correct just because it is marked complete.
- Do not claim approval without reviewing the actual evidence.
- Preserve the existing LWflow architecture and functionality.
- Ask for the missing audit report or evidence if it is not accessible.

## Final Output Format
1. Executive review summary
2. Deliverables completeness checklist
3. Verified findings and evidence gaps
4. Build/test evidence review
5. Critical and high-priority concerns
6. Source-file modification status
7. Approval decision: APPROVED / REVISION REQUIRED / BLOCKED
8. If approved, the exact scope of Phase 2 – Complete UI Audit

Be strict, objective, and transparent. Validate Phase 1 before authorizing any subsequent work.
