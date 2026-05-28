# note-provider Specification

## Purpose
TBD - created by syncing change appfunctions-integration. Update Purpose after archive.
## Requirements
### Requirement: 注册 createNote App Function
NoteProvider App SHALL 通过 `@AppFunction` 注解向 Android 系统注册 `createNote` 函数，并在 `app_functions.xml` 中声明 schema type `actions.intent.CREATE_NOTE`，使其可被按 schema 查询发现。

#### Scenario: 函数注册成功
- **WHEN** NoteProvider APK 安装到 API 36 及以上设备
- **THEN** `adb shell cmd app_function list-app-functions` 输出中包含 `com.example.noteprovider/createNote`

#### Scenario: 按 CREATE_NOTE schema 可被发现

- **WHEN** 调用方通过 `AppFunctionSearchSpec(schemaType="actions.intent.CREATE_NOTE")` 查询
- **THEN** 返回的列表中包含 NoteProvider 的 createNote function，且包含正确的 package name 和 function ID

### Requirement: 注册 openNote App Function

NoteProvider App SHALL 通过 `@AppFunction` 注解向 Android 系统注册 `openNote` 函数，并在 `app_functions.xml` 中声明 schema type `actions.intent.OPEN_NOTE`，使其可被按 schema 查询发现。

#### Scenario: 按 OPEN_NOTE schema 可被发现

- **WHEN** 调用方通过 `AppFunctionSearchSpec(schemaType="actions.intent.OPEN_NOTE")` 查询
- **THEN** 返回的列表中包含 NoteProvider 的 openNote function

### Requirement: 执行 createNote 创建笔记
NoteProvider SHALL 在收到 `createNote` 调用时将笔记写入本地 Room 数据库并返回笔记 ID。

#### Scenario: 成功创建笔记
- **WHEN** 调用方发送 `createNote(title="会议记录", content="今天讨论了...")` 请求
- **THEN** Room 数据库中新增一条对应记录，函数返回包含笔记 ID 的响应

#### Scenario: 空 title 拒绝
- **WHEN** 调用方发送 `createNote(title="", content="...")` 请求
- **THEN** 函数抛出 `AppFunctionException` 并附带错误描述

### Requirement: 笔记列表界面
NoteProvider SHALL 提供一个 Activity 展示所有已创建的笔记，用于验证 App Function 调用结果。

#### Scenario: 查看笔记列表
- **WHEN** 用户打开 NoteProvider App
- **THEN** 界面显示所有笔记的 title 和创建时间，按时间倒序排列
