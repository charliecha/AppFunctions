## Context

当前 voice-ime 语音识别结果直接通过 `InputConnection.commitText` 上屏。本次变更在此基础上增加 Agent 能力层：识别结果先尝试解析为 App Function 调用，成功则执行跨 App 操作，失败则降级为原有上屏行为。

同时新建 `note-provider` App 作为函数提供方，验证端到端链路。整个链路在 API 36 模拟器上运行。

## Goals / Non-Goals

**Goals:**
- NoteProvider App 成功向系统注册 `createNote` App Function
- IME 能通过 `AppFunctionManager` 发现并调用该函数
- 语音说"创建笔记 XXX"→ NoteProvider 数据库出现对应记录
- 调用失败时降级为 commitText，不影响基础输入体验

**Non-Goals:**
- LLM 意图理解（本次用规则解析，前缀匹配"创建笔记"）
- 多种 App Function 类型（只做 createNote 验证链路）
- App Function 发现 UI（不做函数列表展示）
- API 36 以下兼容（App Functions 系统 API 本身不支持）

## Decisions

### 决策 1：多模块项目结构

将 `note-provider` 作为独立 App 模块（`:note-provider`），而非与 IME 合并。
- 原因：App Functions 的核心价值是**跨 App** 调用，同进程调用失去验证意义
- 代价：需要分别安装两个 APK

### 决策 2：意图解析用前缀规则，不用 LLM

识别结果以"创建笔记"开头时触发，剩余文字作为 title，content 留空。
- 原因：验证 App Functions 链路本身，不引入 LLM 依赖和延迟
- 替代方案：接入云端 LLM 做 tool use → 后续迭代

### 决策 3：AppFunctionManager 调用在 IME 协程中执行

`executeAppFunction` 是异步回调，用 `suspendCancellableCoroutine` 封装为 suspend 函数，在 IME 已有的 `CoroutineScope` 内调用。
- 原因：与现有 VoiceRecognitionManager 的协程模型保持一致

### 决策 4：调用结果以 Toast 反馈，不修改输入框

App Function 调用成功后显示 Toast "笔记已创建"，不向输入框 commitText。
- 原因：操作已完成，commitText 反而会造成干扰
- 降级路径：调用失败 → commitText 原始识别文字

### 决策 5：compileSdk/targetSdk 升至 36

App Functions API（`AppFunctionManager`、`@AppFunction`）在 API 36 引入，两个模块都需要 compileSdk 36。minSdk 保持 21（IME 模块）和 36（NoteProvider 模块）。

## Risks / Trade-offs

- **[风险] AppFunctions Jetpack 库仍是 Experimental** → 接受，用于技术验证，不上生产
- **[风险] 模拟器上无法测试语音识别** → IME 改为：模拟器环境下提供文字输入框触发 App Function（或 hardcode 测试文字）
- **[风险] AppFunctionService 绑定失败** → `adb shell cmd app_function list-app-functions` 验证注册状态，调试时加详细 log
- **[Trade-off] 前缀解析过于简单** → 接受，目标是验证调用链路而非 NLU 能力
