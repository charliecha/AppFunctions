## 1. Dependencies & Config

- [x] 1.1 Add `com.squareup.okhttp3:okhttp:4.12.0` to `app/build.gradle.kts`
- [x] 1.2 Create `app/src/main/assets/llm_config.json` with blank `apiKey` and correct `baseUrl`, `deployment`, `apiVersion`

## 2. AppFunctionIntent Sealed Class

- [x] 2.1 Create `app/src/main/kotlin/com/example/voiceime/AppFunctionIntent.kt` with sealed class: `CreateNote(title, content)`, `OpenNote(noteId)`, `None`

## 3. LlmIntentResolver

- [x] 3.1 Create `LlmIntentResolver.kt` — reads `llm_config.json` from assets in constructor; logs and stores null config on failure
- [x] 3.2 Implement `suspend fun resolve(text: String): AppFunctionIntent?` — builds Azure OpenAI Chat Completion request with system prompt listing createNote/openNote schemas
- [x] 3.3 Parse LLM JSON response: map `action=create_note` → `CreateNote`, `action=open_note` → `OpenNote`, `action=none` → `null`; catch parse exceptions and return `null`
- [x] 3.4 Wrap HTTP call in `withTimeout(10_000)` and catch all exceptions, returning `null` on any failure

## 4. VoiceInputMethodService Integration

- [x] 4.1 Instantiate `LlmIntentResolver` (lazy, once per service lifecycle) in `VoiceInputMethodService`
- [x] 4.2 Replace `IntentParser.parse(text)` call with `LlmIntentResolver.resolve(text)` (suspend call in existing coroutine scope)
- [x] 4.3 Add `when` branch for `AppFunctionIntent.None` → commitText (same as current fallback)
- [x] 4.4 Remove import of `IntentParser` from `VoiceInputMethodService`

## 5. Cleanup

- [x] 5.1 Delete `app/src/main/kotlin/com/example/voiceime/IntentParser.kt`
- [x] 5.2 Verify build compiles cleanly (`./gradlew :app:assembleDebug`)
