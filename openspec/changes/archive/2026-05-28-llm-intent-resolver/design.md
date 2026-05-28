## Context

`VoiceInputMethodService` currently calls `IntentParser.parse(text)` — a synchronous, rule-based matcher that checks if recognized speech starts with "创建笔记". This is brittle and non-extensible. The goal is to replace it with an async LLM call that understands natural language and returns a structured intent.

Azure OpenAI endpoint: `https://gpt-input-engine2.openai.azure.com/`, deployment `gpt-5.4`, API version `2025-04-01-preview`. Config (endpoint, deployment, api-version, api-key) lives in `app/src/main/assets/llm_config.json` so the APK can be reconfigured without recompilation.

## Goals / Non-Goals

**Goals:**
- Replace `IntentParser` with `LlmIntentResolver` that calls Azure OpenAI and parses a structured JSON response
- Support `create_note`, `open_note`, and `none` actions in the response
- 10 s timeout with automatic fallback to `commitText`
- Config (base URL, deployment, API version, API key) read from `assets/llm_config.json` at runtime
- Use OkHttp for HTTP (already common on Android; avoids `HttpURLConnection` boilerplate)

**Non-Goals:**
- Streaming responses (single-shot chat completion only)
- Caching or batching LLM requests
- UI for configuring the LLM endpoint
- Supporting LLM providers other than Azure OpenAI (OpenAI-compatible interface is fine as-is)

## Decisions

### Decision: OkHttp over HttpURLConnection
OkHttp is the de-facto Android HTTP client, has a clean suspend-compatible API via `enqueue` + `suspendCancellableCoroutine`, and handles redirects, connection pooling, and TLS out of the box. `HttpURLConnection` would require more boilerplate with no benefit.

### Decision: `org.json` for JSON parsing (no new dependency)
`org.json` is bundled with Android. Parsing the two-field LLM response (`action`, optional `title`/`content`/`noteId`) doesn't justify adding `kotlinx.serialization` or `gson`. For the outgoing request body we build the JSON string manually (small, fixed structure).

### Decision: Config in `assets/llm_config.json`, API key not in source
Keeping the API key out of version control and out of code is a security baseline. The asset file is read at runtime and never committed with a real key. The app reads it once per `LlmIntentResolver` instantiation.

### Decision: Sealed class `AppFunctionIntent` as the resolver output
```
sealed class AppFunctionIntent {
    data class CreateNote(val title: String, val content: String) : AppFunctionIntent()
    data class OpenNote(val noteId: Long) : AppFunctionIntent()
    object None : AppFunctionIntent()
}
```
`VoiceInputMethodService` switches on this type, matching the existing pattern where it called `IntentParser`. Returning `null` on timeout/error lets the caller always fall back to `commitText`.

### Decision: System prompt enumerates AppFunctions with parameter names
The system prompt tells the model exactly which actions are available and what JSON shape to return. This is more reliable than letting the model guess format. The prompt is inlined in `LlmIntentResolver` (not configurable) because it is tightly coupled to the sealed class structure.

## Risks / Trade-offs

- **Network latency** → 10 s timeout caps the worst case; user hears "committing text" if it fires
- **API key exposure** → key is in the APK assets (readable if device is rooted or APK extracted); acceptable for a prototype; production would use a proxy
- **LLM hallucination / wrong JSON** → `catch` block on JSON parse falls back to `commitText`, no crash
- **First-request cold start** → Azure OpenAI warm-up can be 1–3 s; nothing to do about it for a prototype
- **`openNote` requires a numeric ID** → LLM cannot invent IDs it hasn't seen; we only call `openNote` when the model returns a valid integer; otherwise fall back to `commitText`

## Migration Plan

1. Add OkHttp to `app/build.gradle.kts`
2. Create `assets/llm_config.json` (blank key)
3. Add `LlmIntentResolver.kt` + `AppFunctionIntent.kt`
4. Update `VoiceInputMethodService` to call resolver instead of parser
5. Delete `IntentParser.kt`
6. Build & flash; fill in API key in `llm_config.json` on device or rebuild with populated key
