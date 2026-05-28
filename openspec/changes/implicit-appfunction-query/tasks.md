## 1. 调研 getAppFunctions API

- [x] 1.1 确认 `AppFunctionManager.getAppFunctions(AppFunctionSearchSpec, Executor, CancellationSignal, OutcomeReceiver)` 在 API 36 SDK 中的实际签名和返回类型
- [x] 1.2 确认 `AppFunctionSearchSpec` 构造方式（Builder 参数、schema type 字段名）
- [x] 1.3 确认 `AppFunctionInfo` 的字段（package name、function ID 的获取方式）

## 2. 定义 schema 常量

- [x] 2.1 在 `AppFunctionCaller.kt` 中新增 `SCHEMA_CREATE_NOTE = "actions.intent.CREATE_NOTE"` 和 `SCHEMA_OPEN_NOTE = "actions.intent.OPEN_NOTE"` 常量
- [x] 2.2 移除 `NOTE_PROVIDER_PKG`、`CREATE_NOTE_FUNCTION_ID`、`OPEN_NOTE_FUNCTION_ID` 三个硬编码常量

## 3. 改造 AppFunctionCaller 查询逻辑

- [x] 3.1 新增 `suspend fun resolveFunction(context: Context, schemaType: String): AppFunctionInfo?`：调用 `getAppFunctions`，按 schema 查询，返回第一个结果或 null
- [x] 3.2 改造 `createNoteViaApi`：先调 `resolveFunction(SCHEMA_CREATE_NOTE)`，若 null 则 return -1L；否则用返回的 package + ID 构造 `ExecuteAppFunctionRequest`
- [x] 3.3 改造 `openNote`：先调 `resolveFunction(SCHEMA_OPEN_NOTE)`，若 null 则直接 return；否则用返回的 package + ID 构造请求
- [x] 3.4 移除 `createNoteViaShell` fallback（硬编码包名，已无意义）和相关 import

## 4. NoteProvider 声明 schema

- [x] 4.1 确认 `app_functions.xml`（或 KSP 生成的 asset）中声明 schema type 的方式（`<schema-type>` 标签或 `@AppFunction` 注解属性）
- [x] 4.2 在 `app_functions.xml` 或对应注解中为 `createNote` 声明 `schema-type = "actions.intent.CREATE_NOTE"`
- [x] 4.3 在 `app_functions.xml` 或对应注解中为 `openNote` 声明 `schema-type = "actions.intent.OPEN_NOTE"`

## 5. 验证

- [x] 5.1 构建两个 APK，安装到 API36_debug 模拟器（VoiceIME 仍需在 priv-app）
- [x] 5.2 通过 `adb shell cmd app_function list-app-functions` 确认 schema type 出现在 NoteProvider 的函数列表中
- [x] 5.3 在 NoteProvider 中打开 IME，点击麦克风，确认日志中出现 `resolveFunction` 查询成功且 package name 不再是硬编码值
- [x] 5.4 确认完整链路：createNote → Room insert → openNote → MainActivity 弹出
