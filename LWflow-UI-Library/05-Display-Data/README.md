# 05. Display & Data (`com.example.ui.library.display`)

- **Icon (`LwflowIcons`)**: `layers` (`LwflowIcons.Layers`)
- **Purpose**: Present structured workspace data cleanly via avatars, pills, filter chips, long-press tooltips, progress bars, tables, timelines, accordions, and carousels.
- **Components**: `LwflowAvatar` (Coil + initials fallback + online dot), `LwflowBadge` (`StatusPill`), `LwflowTag`, `LwflowTooltip`, `LwflowProgressIndicator`, `LwflowDataTable`, `LwflowListItem`, `LwflowTimeline`, `LwflowAccordion`, `LwflowCarousel`, `LwflowActivityFeed` + reused `MetricTile`, `LoadingSkeletonCard`, `EmptyStateCard`.
- **Properties & Defaults**: `size = 40.dp`, `badgeOnline = null`, `initiallyExpanded = false`, `circular = false`.
- **Status**: Complete & Reused.

```kotlin
LwflowAccordion(title = "Execution Timeline", initiallyExpanded = true) {
  LwflowTimeline(entries = entries)
}
```
