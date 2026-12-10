# 10. Browser Components (`com.example.ui.library.browser`)

- **Icon (`LwflowIcons`)**: `globe` (`LwflowIcons.Globe`)
- **Purpose**: In-app Chrome omnibox toolbar with HTTPS lock indicator, tab strip chips, and explicit user-consent gate before browser automation.
- **Components**: `LwflowBrowserToolbar`, `LwflowBrowserTabChip`, `LwflowBrowserAutomationGateCard` (complements `ChromeHomepageComponents`).
- **Security**: Enforces explicit permission grant/revoke UI prior to DOM automation.
- **Status**: Complete & Reused.
