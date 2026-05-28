## Why

语音输入法已具备识别用户语音并上屏的能力，下一步是让它真正成为 AI Agent——能够理解用户意图并跨 App 执行操作。Android 16 的 App Functions API 提供了系统级的跨 App 函数调用机制，且默认 IME 是一等公民调用方，现在是验证这条技术路径的最佳时机。

## What Changes

- 新建 `note-provider` 模块：独立 App，通过 `@AppFunction` 注解暴露 `createNote(title, content)` 函数，将笔记写入本地 Room 数据库，并提供简单列表界面供验证
- 修改 `voice-ime` 模块：语音识别完成后，通过 `AppFunctionManager` 调用 NoteProvider 的 `createNote` 函数，替代直接上屏文字
- 新增意图解析层：将识别结果（如"创建笔记 今天的会议记录"）拆分为函数参数（title, content）

## Capabilities

### New Capabilities

- `note-provider`: NoteProvider App 暴露 `@AppFunction`，Room 数据库存储，AppFunctionService 实现
- `appfunction-caller`: IME 通过 `AppFunctionManager` 发现并调用 App Functions，意图解析，结果反馈

### Modified Capabilities

- `ime-core`: 语音识别结果处理从直接 `commitText` 改为先尝试 App Function 调用，调用失败时降级上屏

## Impact

- 新增 `note-provider/` 模块（minSdk 36，Kotlin，Room，AppFunctions Jetpack 库）
- 修改 `app/` 模块（voice-ime）：新增 AppFunctionManager 调用逻辑
- 依赖：`androidx.appfunctions:appfunctions`（annotation + runtime），`androidx.room`
- 编译目标：compileSdk 36
- 测试环境：API 36 模拟器（需提前创建）
