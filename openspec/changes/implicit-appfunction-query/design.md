## Context

当前 `AppFunctionCaller` 通过硬编码常量 `NOTE_PROVIDER_PKG = "com.example.noteprovider"` 和 `CREATE_NOTE_FUNCTION_ID` 直接构建 `ExecuteAppFunctionRequest`。这使调用方与特定 app 的包名绑定，无法适配第三方笔记应用，也与 AppFunction 框架的发现能力脱节。

Android AppFunction 框架提供了 `AppFunctionManager.getAppFunctions(AppFunctionSearchSpec)` API，支持按 **schema type** 查询所有声明了该 schema 的 function，返回 `AppFunctionInfo` 列表（含 package name 和 function ID）。调用方只需约定 schema 名称，无需硬编码包名。

## Goals / Non-Goals

**Goals:**
- 定义 `actions.intent.CREATE_NOTE` / `actions.intent.OPEN_NOTE` 作为跨 app 协议 schema
- `AppFunctionCaller` 通过 schema 查询发现满足条件的 function，运行时取第一个可用结果发起调用
- NoteProvider `@AppFunction` 声明补充 schema 标识
- 消除 `NOTE_PROVIDER_PKG`、`CREATE_NOTE_FUNCTION_ID`、`OPEN_NOTE_FUNCTION_ID` 硬编码

**Non-Goals:**
- 多结果 UI 选择器（发现多个 provider 时自动取第一个，不展示选择对话框）
- schema 版本管理
- 跨设备 / 云端 function 发现

## Decisions

### Decision 1：schema type 字符串格式

使用 `actions.intent.CREATE_NOTE` / `actions.intent.OPEN_NOTE`，对齐 Google Actions on Google 及 Android App Actions 的命名惯例。

备选：`com.example.appfunction.createNote`（包名前缀）——被否，与具体实现绑定，失去通用性。

### Decision 2：查询时机

在每次调用前实时查询（`getAppFunctions` → 取第一个结果 → `executeAppFunction`），而非启动时缓存。

备选：启动时缓存并监听 package 变化——被否，增加复杂度；AppFunction 调用频率低，实时查询延迟可接受（<100ms）。

### Decision 3：多 provider 策略

发现多个满足 schema 的 provider 时，取列表第一项（系统返回顺序，通常按 install 时间）。

备选：弹出选择器——被否，IME 弹 dialog 体验差；未来可扩展为用户偏好设置。

### Decision 4：`@AppFunction` schema 声明方式

`androidx.appfunctions` 库当前通过 `AppFunctionSchemaDefinition` 注解或 KSP 生成的 metadata 传递 schema。在 API 36 preview 阶段，最可靠的方式是在 `app_functions.xml` asset 中手动声明 `<schema-type>`，等库稳定后迁移到注解驱动。

## Risks / Trade-offs

- **`getAppFunctions` API 可用性**：该 API 在 API 36 中存在但文档尚不完整 → 先查 SDK source，fallback 到仍使用硬编码（以 `BuildConfig` flag 控制）
- **发现延迟**：每次调用前多一次 IPC 查询，估计 <50ms → 在 `withTimeout(5_000)` 内可接受，影响可忽略
- **无 provider 时行为**：查询结果为空 → 降级到 `commitText`，与现有失败路径一致
