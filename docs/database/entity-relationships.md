# Entity Relationships

```
User ──< WorkspaceMember >── Workspace ──< Workflow ──< WorkflowVersion ──< WorkflowNode / WorkflowConnection
 │                              │              │
 └──< Session (familyId)        │              └──< WorkflowExecution ──< ExecutionStep / ExecutionLog
                                │                        │
                                ├──< Credential          └──< ApprovalRequest ──< ApprovalDecision / ApprovalHistory
                                ├──< ConnectedAccount ──< SocialPost
                                ├──< ApprovalPolicy ──< ApprovalRule
                                ├──< AIRequest ──1 AIUsage
                                └──< Webhook ──< WebhookDelivery
```

Key cascading and foreign-key invariants:
- Dropping a `Workspace` cascades across workflows, credentials, accounts, executions, approvals, webhooks, schedules, and audit records.
- `WorkflowExecution.workflowVersionId` uses `onDelete: Restrict` so historical execution audit traces cannot orphan active/archived versions.
- `ConnectedAccount.credentialId` uses `onDelete: SetNull` and application logic transitions disconnected credentials cleanly to `revoked`.
