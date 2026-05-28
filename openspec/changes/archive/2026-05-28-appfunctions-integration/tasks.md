## 1. 环境准备

- [ ] 1.1 Android Studio SDK Manager 下载 API 36 系统镜像（`system-images;android-36;google_apis;arm64-v8a`）
- [ ] 1.2 创建 API 36 AVD（Pixel 9 Pro，RAM 4GB），启动模拟器验证可正常运行
- [x] 1.3 在 `settings.gradle.kts` 中添加 `:note-provider` 模块

## 2. note-provider 模块搭建

- [x] 2.1 创建 `note-provider/` 目录，新建 `build.gradle.kts`（minSdk 36，compileSdk 36，依赖 framework AppFunctions API、`androidx.room`）
- [x] 2.2 新建 `AndroidManifest.xml`，声明 `AppFunctionService`（绑定权限 `BIND_APP_FUNCTION_SERVICE`）和 `MainActivity`
- [x] 2.3 创建 `Note` Room Entity 和 `NoteDao`（insert、queryAll）
- [x] 2.4 创建 `NoteDatabase`（Room 单例）
- [x] 2.5 创建 `NoteAppFunctionService`，直接继承 framework `AppFunctionService`，实现 `onExecuteFunction` 处理 `createNote`
- [x] 2.6 （合并至 2.5）
- [x] 2.7 （简化：用 GenericDocument 传参/返回，无需单独数据类）
- [x] 2.8 创建极简 `MainActivity`，`RecyclerView` 展示 Room 中所有笔记（title + 时间）

## 3. note-provider 验证

- [ ] 3.1 编译并安装 note-provider APK 到 API 36 模拟器
- [ ] 3.2 运行 `adb shell cmd app_function list-app-functions`，确认 `com.example.noteprovider/createNote` 出现在列表

## 4. voice-ime 升级依赖

- [x] 4.1 `app/build.gradle.kts` 将 `compileSdk` 升至 36，AGP/Kotlin/Gradle 升级至兼容版本
- [x] 4.2 重新编译 voice-ime，确认无编译错误

## 5. IME 意图解析与 App Function 调用

- [x] 5.1 新建 `IntentParser`：`parse(text: String): AppFunctionIntent?`，前缀"创建笔记"匹配返回 `CreateNoteIntent(title)`
- [x] 5.2 新建 `AppFunctionCaller`，封装 `AppFunctionManager.executeAppFunction` 为 suspend 函数，5 秒超时
- [x] 5.3 在 `AppFunctionCaller` 中添加 API 版本检查（`Build.VERSION.SDK_INT < 36` 时直接返回 `-1`）
- [x] 5.4 修改 `VoiceInputMethodService` 的 `onResult` 回调：识别结果先经 `IntentParser`，有意图则调用 `AppFunctionCaller`，无意图或调用失败则 `commitText`
- [x] 5.5 调用成功时通过 `Toast.makeText` 显示"笔记已创建"

## 6. 端到端测试

- [ ] 6.1 在模拟器上同时安装 note-provider 和 voice-ime，切换默认输入法为 voice-ime
- [ ] 6.2 （模拟器无语音）在 IME 代码中临时 hardcode 识别结果"创建笔记 今天的会议记录"，触发调用，验证 NoteProvider MainActivity 列表出现该笔记
- [ ] 6.3 验证降级路径：hardcode 普通文字（无"创建笔记"前缀），验证文字上屏正常
- [ ] 6.4 验证失败降级：卸载 note-provider，触发调用，验证文字上屏且不崩溃
- [ ] 6.5 恢复正常代码（移除 hardcode），重新编译提交
