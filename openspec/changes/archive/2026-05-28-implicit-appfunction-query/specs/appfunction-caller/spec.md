## MODIFIED Requirements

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
