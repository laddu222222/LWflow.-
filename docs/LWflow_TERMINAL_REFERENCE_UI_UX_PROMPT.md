# LWflow Terminal — Exact Reference-Based UI/UX Implementation Prompt

## ROLE
Act as a senior Android UI/UX designer and Kotlin Jetpack Compose engineer. Implement the LWflow Terminal screen to match the user-provided reference image as closely as possible. The attached image `1000769570.png` is the single visual source of truth.

Do not redesign, modernize, simplify, reinterpret, or add your own visual style. Reproduce the reference's layout, proportions, spacing, colors, borders, glow, typography, icons, and component hierarchy. The result must look like the same screen, not merely a screen inspired by it.

## 1. NON-NEGOTIABLE VISUAL RULES
- Match the reference's premium dark navy/black glassmorphism appearance.
- Use deep near-black and navy surfaces with subtle blue/purple gradients.
- Use thin luminous violet/purple outlines and restrained cyan/blue edge lighting.
- Reproduce bright purple selected states and soft neon glow around the outer frame, cards, selected navigation item, buttons, and terminal panel.
- Match rounded corners, visual weight, spacing, alignment, and relative proportions.
- Use a clean sans-serif font for UI labels and a monospaced font for terminal output.
- Use consistent outlined icons in pale lavender. Do not substitute unrelated icons or emoji.
- Keep glow restrained enough to preserve readability.
- Do not add illustrations, charts, onboarding content, promotional cards, category chips, or extra panels.
- Do not remove, rename, reorder, or relocate visible reference elements unless responsive layout requires it.
- Build a real interactive Android UI. Do not paste the screenshot as the app background.

## 2. SCREEN STRUCTURE — MATCH THE REFERENCE

### A. Overall layout
- Full-screen dark background with a thin rounded outer frame and purple neon edge glow.
- Respect Android status-bar and gesture-navigation insets.
- Main content uses two columns: left vertical navigation rail and right primary terminal workspace.
- Bottom navigation spans the screen width.
- Preserve the reference's visual hierarchy and relative sizing.

### B. Header
- Left: glowing LWflow puzzle-piece brand icon.
- Beside it: `LWflow` main label and `Terminal` subtitle.
- Right: prominent purple pill-shaped `New Session` button with plus icon.
- Far right: compact outlined Settings gear button.
- Match the reference's alignment, spacing, and proportions.

### C. Left Terminal navigation
Create a tall rounded glass panel with these items in this exact order:
1. Terminal (Home)
2. Sessions
3. Files
4. Processes
5. Environment
6. Git
7. Ports & Servers
8. Settings

- `Terminal (Home)` is selected with a bright purple gradient rounded highlight and terminal icon.
- Other items use muted lavender outlined icons and light labels.
- Keep icon/label alignment consistent.
- Allow vertical scrolling on smaller devices.
- Tapping an item opens its subsection and updates selected state.
- Do not create a second top tab bar for these sections.

### D. Session tab strip
At the top of the right workspace:
- Selected tab: terminal icon, `Session 1`, close X icon, purple selected glow.
- Next tab: Python icon, `Python`, small yellow lightning indicator.
- Next tab: Node.js icon and `Node.js` label.
- Final compact plus button to add a session.
- Horizontally scroll when more sessions exist.
- Selecting a tab switches the active session. Plus creates and activates a session.
- Closing a session must protect unsaved/active work when necessary.
- Show actual session/runtime states; do not hardcode fake running states.

### E. Connection and resource status row
Immediately below the session strip:
- Left: green status dot, `Connected`, separator dot, `Linux Environment`.
- Right: CPU icon and live CPU percentage, divider, RAM icon and live memory usage.
- Keep the compact single-line layout shown in the reference.
- Values must come from actual runtime telemetry. If unavailable, show a truthful unavailable state, not fabricated sample values.

### F. Main terminal output panel
- Large near-black terminal canvas directly below the status row.
- Subtle rounded corners and thin dark-purple boundary.
- Monospaced font with comfortable line spacing.
- Terminal syntax colors: prompt/user/host bright green; LWflow accent purple; directories/files cyan-blue; normal output pale grey/white; highlighted command words green.
- Initial welcome content should visually follow the reference:
  - `LWflow Terminal v1.0.0`
  - `Type 'help' to see available commands.`
  - Example prompt/output sequence for working directory, directory listing, Node version, and welcome echo.
- These are illustrative only. Never pretend example commands actually ran. In a real session, show output only when returned by the runtime. If disconnected, show an explicit ready/disconnected state and safe welcome message.
- Support output scrolling, text selection, copy, and session output preservation.
- New output must not force-scroll while the user is reading older output. Provide a return-to-latest affordance when useful.
- Do not clip long lines; use terminal-appropriate horizontal scrolling or controlled wrapping.

### G. Terminal action toolbar
At the bottom of the terminal output area, reproduce this horizontal toolbar in order:
1. `Run` with play icon and purple emphasis
2. Vertical divider
3. `Copy` with copy icon
4. Vertical divider
5. `Paste` with clipboard icon
6. Vertical divider
7. `Clear` with trash icon
8. Vertical divider
9. `Expand` with expand/fullscreen icon

Behavior:
- Run executes the command input in the selected session's authorized isolated runtime.
- Copy copies selected output; define a safe fallback if nothing is selected.
- Paste uses Android's supported clipboard API and inserts text into the command input. Never auto-execute pasted content.
- Clear clears only the visible terminal buffer; it must not delete workspace files or session history.
- Expand opens a focused full-screen terminal view with an obvious way back.
- All controls must work and show appropriate disabled/loading states.

### H. Command input row
- Wide rounded dark input field with thin purple outline.
- Left: small purple AI sparkle icon.
- Placeholder: `Type a command...`
- Right: circular purple send/run arrow button.
- Grow vertically for multi-line commands to a sensible limit, then scroll internally.
- Make Enter/newline/submit behavior predictable and clear.
- Arrow button submits the command.
- AI sparkle is icon-only. It opens LWflow command assistance to explain, draft, or improve a command. It must never silently execute generated commands.
- Mask secrets in logs and output where appropriate.

### I. Bottom navigation
Reproduce the bottom navigation exactly as shown, with five destinations in this exact order:
1. Home
2. Workflows
3. AI
4. App Plugin
5. Terminal

- Terminal is selected with the purple glow/selected background.
- Other destinations use pale lavender line icons and labels.
- Full-width rounded bar with thin neon outline.
- Respect Android gesture-navigation and bottom insets.
- Do not add a sixth bottom item.
- Do not add top-level tabs. Terminal subsection navigation exists only in the left panel.

## 3. INTERACTION AND UX REQUIREMENTS
- Every visible button, tab, navigation item, and input must be genuinely interactive.
- Provide selected, pressed, focused, disabled, loading, success, and error states consistent with the theme.
- Preserve active session, command input, scroll position, and output when switching subsections and returning.
- Avoid unnecessary screen jumps, layout shifts, or loss of expanded/scroll state.
- Use restrained transitions; do not continuously animate every element.
- Android Back behavior: close overlays/expanded terminal first; then navigate from a subsection to Terminal Home; do not unexpectedly exit while a task is active.
- Handle keyboard visibility and IME insets. Keep the input and toolbar usable when the keyboard opens.
- Prevent the keyboard from covering the active input or latest output.
- Add accessibility labels and adequate touch targets without changing the reference appearance.
- Support smaller Android screens through responsive sizing and scrolling; do not squash terminal text or hide essential controls.

## 4. TERMINAL EXECUTION SAFETY
The UI must not imply unrestricted access to the Android device or LWflow backend host.
- Execute commands only inside an isolated, authorized Linux runtime/container.
- Never execute commands directly on the Android host or LWflow API server.
- Enforce CPU, memory, storage, process-count, execution-time, and network limits.
- Enforce session authorization and workspace boundaries.
- Require explicit approval for sensitive operations and external side effects.
- Allow cancellation of long-running commands and show real process state.
- Mask secrets in output and logs.
- Persist session metadata and workspace files according to the actual storage policy.
- If runtime/backend is unavailable, show a truthful disconnected state. Never simulate a successful connection or fake command output.

## 5. ANDROID IMPLEMENTATION EXPECTATIONS
- Use the existing project architecture, design system, navigation, state management, and dependency versions.
- Use Kotlin and Jetpack Compose if that is the current Android stack.
- Inspect the project first. Reuse existing components, theme tokens, routes, and state holders where appropriate.
- Do not replace the app architecture or rewrite unrelated modules.
- Keep UI state separate from terminal execution/network/data layers.
- Use lifecycle-aware state collection and handle configuration changes.
- Implement modular reusable components:
  - `TerminalHeader`
  - `TerminalSideNavigation`
  - `SessionTab`
  - `RuntimeStatusBar`
  - `TerminalOutputView`
  - `TerminalActionToolbar`
  - `CommandInputBar`
  - `MainBottomNavigation`
- Do not create one giant composable.
- Use existing vector assets where available. If an exact asset is unavailable, use the closest consistent vector icon.
- Avoid new dependencies unless essential and justified.
- Never hardcode sample CPU/RAM values, fake Connected status, fake session data, or fake command results.

## 6. IMPLEMENTATION WORKFLOW
1. Inspect the existing Android project: navigation, theme, shared components, and Terminal-related code.
2. Compare the current implementation with the supplied reference image.
3. Produce a concise gap list before editing.
4. Implement only this Terminal screen and the minimum supporting components.
5. Verify visual alignment against the reference at the target Android screen size.
6. Test all visible interactions and keyboard/inset behavior.
7. Run available builds and tests; report exact commands and actual outcomes.
8. Fix regressions without modifying unrelated screens.
9. Provide screenshots of the implemented screen and list any remaining gaps.

## 7. STRICT DO-NOT LIST
- Do not create a different design or reinterpret the reference.
- Do not remove the left navigation or convert the layout into a conventional full-screen terminal.
- Do not move Terminal subsection items into bottom navigation.
- Do not add top tabs.
- Do not add category chips, dashboards, charts, cards, or extra panels.
- Do not change bottom navigation order or labels.
- Do not rename visible labels.
- Do not invent extra visible features.
- Do not use the screenshot as the actual app background.
- Do not use static sample output to fake a live terminal.
- Do not fabricate CPU/RAM values or Connected status.
- Do not claim implementation, build, or tests succeeded unless actually verified.

## 8. ACCEPTANCE CHECKLIST
- [ ] Screen visually matches the supplied reference.
- [ ] Header, left navigation, session strip, runtime status row, terminal canvas, toolbar, command input, and bottom navigation are in the correct positions.
- [ ] Terminal Home is selected in the left navigation.
- [ ] Terminal is selected in bottom navigation.
- [ ] Bottom navigation order is Home, Workflows, AI, App Plugin, Terminal.
- [ ] Left navigation order and labels match the reference.
- [ ] Session tabs can be selected and managed.
- [ ] Command input, Run, Copy, Paste, Clear, Expand, and AI sparkle controls work.
- [ ] Keyboard and system insets do not obscure essential controls.
- [ ] Runtime status and terminal output use real state, not fabricated values.
- [ ] Commands run only in an isolated authorized environment.
- [ ] Existing app navigation and unrelated screens remain intact.
- [ ] Build/test outcomes are reported truthfully.

**Final instruction:** Treat the user's screenshot as the exact UI/UX target. Prioritize visual fidelity first, then interaction fidelity, then runtime integration. If any detail is unclear, inspect the reference and existing project before deciding. Do not silently invent a replacement.
