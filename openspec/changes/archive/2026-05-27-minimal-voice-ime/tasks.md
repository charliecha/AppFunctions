## 1. 项目初始化

- [x] 1.1 创建 Android 项目，包名 `com.example.voiceime`，minSdk 21，Kotlin
- [x] 1.2 在 `AndroidManifest.xml` 声明 `InputMethodService`、`RECORD_AUDIO` 权限、权限申请用 `PermissionActivity`
- [x] 1.3 创建 `res/xml/method.xml`（IME 元数据）和 `res/xml/keyboard.xml`（空，占位）
- [x] 1.4 确认项目能编译通过

## 2. IME 核心框架

- [x] 2.1 创建 `VoiceInputMethodService : InputMethodService()`，重写 `onCreateInputView` 返回语音键盘 View
- [x] 2.2 实现 `onStartInputView` / `onFinishInputView` 生命周期，初始化和销毁 `SpeechRecognizer`
- [x] 2.3 实现 `commitText(text: String)` 工具函数，通过 `currentInputConnection` 提交文字并追加空格
- [x] 2.4 手动安装 APK，在系统设置中启用并切换至本输入法，验证键盘能弹出

## 3. 语音键盘 UI

- [x] 3.1 创建 `voice_keyboard.xml` 布局：麦克风按钮（`ImageButton`）+ 状态文字（`TextView`）
- [x] 3.2 定义三种 UI 状态：`IDLE`、`LISTENING`、`ERROR`，用枚举表示
- [x] 3.3 实现 `updateUiState(state)` 函数，按状态切换按钮图标、文字内容、按钮可用性
- [x] 3.4 ASR 不可用时（`isRecognitionAvailable` = false）初始化即进入 `DISABLED` 状态

## 4. 运行时权限申请

- [x] 4.1 创建透明 `PermissionActivity`，在 `onCreate` 中调用 `requestPermissions(RECORD_AUDIO)`
- [x] 4.2 在 `onRequestPermissionsResult` 中将结果通过 `LocalBroadcastManager` 广播给 IME Service
- [x] 4.3 在 IME 中注册广播接收器，权限授予后自动触发开始录音，拒绝后更新 UI 提示

## 5. SpeechRecognizer 集成

- [x] 5.1 创建 `VoiceRecognitionManager`，封装 `SpeechRecognizer` 的创建、启动、停止、销毁
- [x] 5.2 实现 `RecognitionListener`：`onPartialResults` 更新 UI 中间结果，`onResults` 触发 `commitText`
- [x] 5.3 实现 `onError` 错误映射：`ERROR_NETWORK*` → 网络错误提示，`ERROR_SPEECH_TIMEOUT / NO_MATCH` → 未识别提示，其他 → 通用提示
- [x] 5.4 实现麦克风按钮点击逻辑：idle 时检查权限 → 开始录音；listening 时调用 `stopListening` 取消

## 6. 集成测试

- [x] 6.1 在真机上打开任意 App 的输入框，切换至本输入法，完成一次完整语音识别并验证文字上屏
- [x] 6.2 测试网络断开场景，验证错误提示出现且按钮可重试
- [x] 6.3 测试拒绝麦克风权限场景，验证提示文字正确
- [x] 6.4 测试快速点击取消，验证 UI 能正确恢复 idle 状态且不崩溃
