# voice-recognition Specification

## Purpose
TBD - created by archiving change minimal-voice-ime. Update Purpose after archive.
## Requirements
### Requirement: 麦克风权限申请
系统 SHALL 在首次使用语音输入前获取 `RECORD_AUDIO` 运行时权限。

#### Scenario: 首次点击麦克风无权限
- **WHEN** 用户首次点击麦克风按钮且未授予 `RECORD_AUDIO` 权限
- **THEN** 系统弹出权限申请对话框

#### Scenario: 用户拒绝权限
- **WHEN** 用户拒绝 `RECORD_AUDIO` 权限申请
- **THEN** 显示提示"需要麦克风权限才能使用语音输入"，按钮保持可点击以便重试

#### Scenario: 权限已授予
- **WHEN** 用户已授予 `RECORD_AUDIO` 权限
- **THEN** 点击麦克风按钮直接开始录音，不再弹出权限对话框

### Requirement: ASR 可用性检测
系统 SHALL 在启动时检测设备是否支持 `SpeechRecognizer`。

#### Scenario: 设备不支持语音识别
- **WHEN** `SpeechRecognizer.isRecognitionAvailable()` 返回 false
- **THEN** 麦克风按钮置灰，显示文字"设备不支持语音识别"

#### Scenario: 设备支持语音识别
- **WHEN** `SpeechRecognizer.isRecognitionAvailable()` 返回 true
- **THEN** 麦克风按钮可用，显示 idle 状态

### Requirement: 语音识别流程
系统 SHALL 响应用户操作完成"录音 → 识别 → 上屏"完整流程。

#### Scenario: 开始录音
- **WHEN** 用户点击麦克风按钮（idle 状态）
- **THEN** 按钮变为"聆听中"状态，`SpeechRecognizer` 开始监听，UI 显示动效

#### Scenario: 实时显示中间结果
- **WHEN** `onPartialResults` 回调触发
- **THEN** UI 文字区域实时更新显示当前识别中的内容（灰色斜体）

#### Scenario: 识别成功上屏
- **WHEN** `onResults` 回调返回最终结果
- **THEN** 取置信度最高的结果，通过 `InputConnection.commitText` 提交，UI 恢复 idle 状态

#### Scenario: 取消识别
- **WHEN** 用户在"聆听中"状态再次点击按钮
- **THEN** 调用 `SpeechRecognizer.stopListening()`，丢弃已有结果，UI 恢复 idle 状态

### Requirement: ASR 错误处理
系统 SHALL 对常见 ASR 错误给出用户可理解的提示。

#### Scenario: 网络错误
- **WHEN** `onError` 返回 `ERROR_NETWORK` 或 `ERROR_NETWORK_TIMEOUT`
- **THEN** 显示"网络不可用，请检查连接后重试"，UI 恢复 idle 状态

#### Scenario: 未检测到语音
- **WHEN** `onError` 返回 `ERROR_SPEECH_TIMEOUT` 或 `ERROR_NO_MATCH`
- **THEN** 显示"未识别到语音，请重试"，UI 恢复 idle 状态

#### Scenario: 其他错误
- **WHEN** `onError` 返回其他错误码
- **THEN** 显示"识别失败，请重试"，UI 恢复 idle 状态

