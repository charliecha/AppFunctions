## Why

语音输入是 AI Agent 输入法的核心交互入口，用户通过语音表达意图，比打字更自然。利用 Android 系统内置的 `SpeechRecognizer`（Google 免费语音识别服务），可以零成本实现准确的中英文语音转文字，作为后续接入 App Functions Agent 的输入通道。

## What Changes

- 新建 Android 输入法应用，实现标准 `InputMethodService`
- 提供语音输入按钮 UI，点击后启动录音
- 使用 `SpeechRecognizer` API 调用 Google 系统级 ASR，识别结果实时显示
- 识别完成后通过 `InputConnection` 将文字上屏到当前焦点输入框
- 支持识别中途取消
- 提供麦克风权限申请引导

## Capabilities

### New Capabilities

- `ime-core`: `InputMethodService` 生命周期管理、软键盘窗口显示/隐藏、`InputConnection` 文字提交
- `voice-recognition`: `SpeechRecognizer` 集成、录音触发、实时结果回调、错误处理与重试

### Modified Capabilities

## Impact

- 新建独立 Android App 模块（Kotlin，minSdk 21）
- 依赖：Android 系统 `SpeechRecognizer`（无第三方 ASR SDK）
- 运行时权限：`RECORD_AUDIO`
- 需要设备安装 Google 语音服务（标准 Android 设备均已内置）
- 用户需在系统设置中启用并切换至本输入法
