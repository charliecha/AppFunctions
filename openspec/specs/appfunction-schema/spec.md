# appfunction-schema Specification

## Purpose
定义 App Function capability schema 标准，供调用方通过 schema type 发现和调用跨 App 函数。

## Requirements

### Requirement: 定义 createNote capability schema
系统 SHALL 以 `actions.intent.CREATE_NOTE` 作为 createNote App Function 的标准 schema type，用于跨 app 发现和调用。

#### Scenario: schema 可被查询
- **WHEN** 调用方通过 `AppFunctionSearchSpec` 指定 schema type `actions.intent.CREATE_NOTE` 查询
- **THEN** 所有声明了该 schema 的 App Function 出现在结果列表中

#### Scenario: schema 参数契约
- **WHEN** 调用方按 schema 构造请求参数
- **THEN** 参数包含 `title: String`（必填）和 `content: String`（可选，默认空字符串）

### Requirement: 定义 openNote capability schema
系统 SHALL 以 `actions.intent.OPEN_NOTE` 作为 openNote App Function 的标准 schema type。

#### Scenario: schema 可被查询
- **WHEN** 调用方通过 `AppFunctionSearchSpec` 指定 schema type `actions.intent.OPEN_NOTE` 查询
- **THEN** 所有声明了该 schema 的 App Function 出现在结果列表中

#### Scenario: schema 参数契约
- **WHEN** 调用方按 schema 构造请求参数
- **THEN** 参数包含 `noteId: Long`（必填）
