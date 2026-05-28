## Why

`AppFunctionCaller` 当前硬编码了 `NOTE_PROVIDER_PKG` 和 function ID，与 NoteProvider 形成显式耦合。AppFunction 的设计意图之一是让调用方通过标准 schema 发现能力提供者，而无需提前知道包名——当前实现放弃了这一优势，也使第三方笔记 app 无法被发现和调用。

## What Changes

- 定义标准 capability schema：`actions.intent.CREATE_NOTE` / `actions.intent.OPEN_NOTE`，作为 function 的语义标识
- `AppFunctionCaller` 改为先通过 `AppFunctionManager.getAppFunctions()` 按 schema 查询，运行时发现满足条件的 app，再发起调用
- NoteProvider 在 `@AppFunction` 注解上声明对应的 schema，使自己可被发现
- 移除 `NOTE_PROVIDER_PKG` / `CREATE_NOTE_FUNCTION_ID` / `OPEN_NOTE_FUNCTION_ID` 硬编码常量

## Capabilities

### New Capabilities

- `appfunction-schema`: 定义 createNote / openNote 的标准 capability schema 及参数契约

### Modified Capabilities

- `appfunction-caller`: 查询模式从显式（package + ID）改为隐式（schema 发现 + 运行时选择）
- `note-provider`: 在 AppFunction 声明上补充 schema 标识，使自己可被隐式发现

## Impact

- `app/src/main/kotlin/com/example/voiceime/AppFunctionCaller.kt`：重写查询与调用逻辑
- `note-provider/src/main/kotlin/com/example/noteprovider/NoteAppFunctionService.kt`：`@AppFunction` 注解补充 schema 元数据
- 无 API 破坏性变更；调用链行为不变，仅解耦发现机制
