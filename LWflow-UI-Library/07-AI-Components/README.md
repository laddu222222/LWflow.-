# 07. AI Components (`com.example.ui.library.ai`)

- **Icon (`LwflowIcons`)**: `sparkles` (`LwflowIcons.Sparkles`)
- **Purpose**: Modular AI chat bubbles, animated streaming indicator, `@mention` composer, AI model connection & test cards, tool call summaries, prompt suggestions, and token counters.
- **Components**: `LwflowAiMessageBubble`, `LwflowStreamingCursor`, `LwflowAiComposer`, `LwflowAiModelConnectionCard`, `LwflowToolExecutionCard`, `LwflowPromptSuggestionsBar`, `LwflowTokenCounterPill` (paired with `PluginMentionComponents`).
- **Architectural Boundary**: Strictly separates AI Chat UI from automatic Workflow execution.
- **Status**: Complete & Reused.

```kotlin
LwflowAiComposer(value = prompt, onValueChange = { prompt = it }, onSend = onSend, isSending = busy)
```
