## Context

Android 提供系统级 `SpeechRecognizer` API，底层调用 Google 语音识别服务（Google app 内置），无需额外付费或集成第三方 SDK。输入法（`InputMethodService`）是 Android 上唯一能在任意 App 输入框中直接提交文字的组件。本设计将两者结合，构建一个极简语音 IME。

当前状态：全新项目，无历史代码。

## Goals / Non-Goals

**Goals:**
- 实现可安装、可切换的 Android 输入法
- 点击麦克风按钮 → 调用 Google ASR → 识别结果上屏
- 实时显示识别中间结果（partial results）
- 处理权限申请、ASR 不可用等异常场景

**Non-Goals:**
- 键盘打字功能（纯语音输入，不做 QWERTY）
- 自定义 ASR 模型或离线识别
- 多语言手动切换（跟随系统语言）
- 自动标点、断句优化

## Decisions

### 决策 1：使用 `SpeechRecognizer` 而非 `RecognizerIntent`

`RecognizerIntent` 会跳出输入法弹出系统对话框，用户体验割裂。`SpeechRecognizer` 可在 IME 进程内静默运行，UI 完全由我们控制。
- 代价：需要自己处理 `RECORD_AUDIO` 权限
- 替代方案：`RecognizerIntent` — 被排除，因为会中断输入流

### 决策 2：IME UI 只有一个按钮

极简原则。软键盘 View 只显示一个麦克风图标按钮 + 识别状态文字。状态分三种：idle / listening / result。
- 代价：无法打字，依赖语音质量
- 替代方案：语音 + 键盘混合 — 超出本次范围

### 决策 3：权限申请通过 Settings 引导，不在 IME 内弹窗

`InputMethodService` 没有 Activity 上下文，无法直接调用 `requestPermissions`。在用户首次点击麦克风时，若无权限，启动一个透明 `Activity` 来申请权限，完成后关闭。
- 替代方案：直接在 manifest 声明并依赖系统在安装时授权 — 不可行，`RECORD_AUDIO` 是运行时权限

### 决策 4：SpeechRecognizer 生命周期绑定 IME 窗口

在 `onStartInputView` 创建 `SpeechRecognizer`，在 `onFinishInputView` 销毁，避免后台持续占用麦克风。

## Risks / Trade-offs

- **[风险] 设备无 Google 服务** → 在 `SpeechRecognizer.isRecognitionAvailable()` 返回 false 时，显示提示文字"设备不支持语音识别"，按钮置灰
- **[风险] 网络不可用** → ASR 返回 `ERROR_NETWORK`，展示错误提示，允许重试
- **[风险] `RECORD_AUDIO` 被拒绝** → 透明 Activity 申请失败后显示 Toast 引导去设置页
- **[Trade-off] 无离线模式** → 接受，目标是验证技术路径，离线 ASR 是后续优化项
