# LWflow Workflow Editor: Multi-Select Update

## Overview

The canvas now supports selecting several nodes by touch, then duplicating or deleting the selection as a single graph operation.

## How to use it

1. Open a workflow and switch to **Canvas**.
2. Tap **Multi-select**.
3. Tap the nodes to add or remove them from the selection. Selected nodes receive the canvas selection highlight.
4. Tap **Duplicate N** to duplicate the selected nodes, or **Delete N** to remove them.
5. Tap **Multi-select** again to leave the mode. Switching back to **Structured** also clears the temporary selection.

## Behavior

- Batch deletion also removes every connection that touches a deleted node.
- Batch duplication gives each copied node a new ID and offsets its position.
- Connections are copied only when both endpoints are in the selected group; links to unselected nodes are left untouched.
- Each batch action creates one undo snapshot, so one **Undo** restores the whole operation.
- Duplicated nodes have their previous test output and error cleared.
- The temporary canvas selection is pruned if selected nodes are removed elsewhere.

## Source files changed

- `app/src/main/java/com/example/ui/screens/WorkflowEditorScreen.kt` — multi-select mode, selected-node highlighting, and batch action controls.
- `app/src/main/java/com/example/ui/viewmodel/LwflowViewModel.kt` — atomic batch duplicate/delete operations with graph validation and undo history.
- `app/src/main/java/com/example/ui/LwflowApp.kt` — connects editor actions to the view-model operations.
- `docs/N8N_FEATURE_PARITY.md` — updates the editor parity status.

## Verification

No build or tests were run for this change.
