# appfunction-caller Specification

## Purpose
TBD - created by syncing change appfunctions-integration. Update Purpose after archive.
## Requirements
### Requirement: 意图解析
IME SHALL 将语音识别结果解析为 App Function 调用意图，当前仅支持"创建笔记"前缀规则。

#### Scenario: 识别到创建笔记意图
- **WHEN** 语音识别结果以"创建笔记"开头（如"创建笔记 今天的会议记录"）
- **THEN** 解析出 `createNote` 意图，title 为"今天的会议记录"，content 为空字符串

#### Scenario: 无匹配意图
- **WHEN** 语音识别结果不以任何已知前缀开头
- **THEN** 返回无意图，触发降级流程（直接 commitText）

### Requirement: 调用 App Function
IME SHALL 通过 schema 发现机制（而非硬编码包名）定位目标 App Function，再通过 `AppFunctionManager.executeAppFunction` 发起调用。

#### Scenario: schema 查询成功，调用成功
- **WHEN** 意图解析成功，且 `getAppFunctions(schema=actions.intent.CREATE_NOTE)` 返回非空列表
- **THEN** 取第一个结果的 package name 和 function ID 构造请求，调用 `executeAppFunction`，等待结果

#### Scenario: schema 查询结果为空，降级
- **WHEN** `getAppFunctions(schema=actions.intent.CREATE_NOTE)` 返回空列表
- **THEN** 捕获该情况，将原始识别文字通过 `commitText` 上屏

#### Scenario: 调用失败降级
- **WHEN** `executeAppFunction` 抛出异常（App 未安装、函数不存在、超时等）
- **THEN** 捕获异常，将原始识别文字通过 `commitText` 上屏，行为与无 App Function 时一致

#### Scenario: API 版本不支持
- **WHEN** 设备 API < 36
- **THEN** 跳过意图解析，直接 commitText，不调用 AppFunctionManager

### Requirement: 调用结果反馈
IME SHALL 在 App Function 调用完成后向用户提供可见反馈。

#### Scenario: 成功反馈
- **WHEN** App Function 调用成功返回
- **THEN** 显示 Toast 消息（如"笔记已创建"），UI 恢复 IDLE 状态

#### Scenario: 失败反馈
- **WHEN** App Function 调用失败并已降级 commitText
- **THEN** UI 恢复 IDLE 状态，无额外提示（commitText 结果即反馈）
