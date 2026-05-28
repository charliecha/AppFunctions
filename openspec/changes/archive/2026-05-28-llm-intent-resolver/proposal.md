## Why

The current `IntentParser` uses brittle prefix matching ("创建笔记") that breaks on any phrasing variation and cannot generalize to new AppFunctions without code changes. Replacing it with an LLM-based intent resolver lets users speak naturally and makes the dispatcher extensible without touching rule logic.

## What Changes

- **Remove** `IntentParser.kt` entirely (rule-based prefix matching)
- **Add** `LlmIntentResolver.kt` — calls Azure OpenAI via HTTP, parses structured JSON response to determine which AppFunction to invoke
- **Add** `assets/llm_config.json` — stores endpoint, deployment, API version; API key field populated by user at deploy time
- **Modify** `VoiceInputMethodService` — replaces `IntentParser.parse()` call with `LlmIntentResolver.resolve()`, falls back to `commitText` on timeout or error

## Capabilities

### New Capabilities
- `llm-intent-resolver`: HTTP client that sends recognized speech text to Azure OpenAI (GPT-5.4) with a system prompt describing available AppFunctions, then parses the structured JSON response (`action`, `title`/`content`/`noteId`) to produce an `AppFunctionIntent`

### Modified Capabilities
- `ime-core`: Dispatch logic changes — `VoiceInputMethodService` now awaits an async LLM call (with 10 s timeout) instead of calling a synchronous parser; fallback behavior (commitText) is unchanged

## Impact

- `app/src/main/kotlin/com/example/voiceime/` — new file `LlmIntentResolver.kt`, deleted `IntentParser.kt`, updated `VoiceInputMethodService.kt`
- `app/src/main/assets/llm_config.json` — new config asset (API key left blank; operator fills in)
- `app/build.gradle.kts` — add OkHttp dependency
- No changes to `note-provider` or `AppFunctionCaller`
