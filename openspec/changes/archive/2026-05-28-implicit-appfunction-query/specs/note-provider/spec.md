## MODIFIED Requirements

### Requirement: 注册 createNote App Function
NoteProvider App SHALL 通过 `@AppFunction` 注解向 Android 系统注册 `createNote` 函数，并在 `app_functions.xml` 中声明 schema type `actions.intent.CREATE_NOTE`，使其可被按 schema 查询发现。

#### Scenario: 函数注册成功
- **WHEN** NoteProvider APK 安装到 API 36 及以上设备
- **THEN** `adb shell cmd app_function list-app-functions` 输出中包含 `com.example.noteprovider/createNote`

#### Scenario: 按 schema 可被发现
- **WHEN** 调用方通过 `AppFunctionSearchSpec(schemaType="actions.intent.CREATE_NOTE")` 查询
- **THEN** 返回的列表中包含 NoteProvider 的 createNote function，且包含正确的 package name 和 function ID

### Requirement: 注册 openNote App Function
NoteProvider App SHALL 通过 `@AppFunction` 注解向 Android 系统注册 `openNote` 函数，并在 `app_functions.xml` 中声明 schema type `actions.intent.OPEN_NOTE`，使其可被按 schema 查询发现。

#### Scenario: 按 schema 可被发现
- **WHEN** 调用方通过 `AppFunctionSearchSpec(schemaType="actions.intent.OPEN_NOTE")` 查询
- **THEN** 返回的列表中包含 NoteProvider 的 openNote function
