# llm-intent-resolver Specification

## Purpose
LLM-based intent resolver that interprets ASR-recognized speech text and determines which AppFunction to invoke, replacing rule-based prefix matching.

## Requirements

### Requirement: LLM 意图解析
`LlmIntentResolver` SHALL 接收 ASR 识别文字，向 Azure OpenAI 发送 Chat Completion 请求，并将返回的结构化 JSON 解析为 `AppFunctionIntent`。

#### Scenario: 识别文字触发 createNote
- **WHEN** LLM 返回 `{"action": "create_note", "title": "...", "content": "..."}`
- **THEN** resolver 返回 `AppFunctionIntent.CreateNote(title, content)`

#### Scenario: 识别文字触发 openNote
- **WHEN** LLM 返回 `{"action": "open_note", "noteId": 3}`
- **THEN** resolver 返回 `AppFunctionIntent.OpenNote(noteId = 3)`

#### Scenario: 识别文字无匹配意图
- **WHEN** LLM 返回 `{"action": "none"}`
- **THEN** resolver 返回 `null`，调用方降级为 commitText

#### Scenario: LLM 调用超时
- **WHEN** HTTP 请求超过 10 s 未返回
- **THEN** resolver 捕获超时异常并返回 `null`，调用方降级为 commitText

#### Scenario: LLM 返回格式错误
- **WHEN** HTTP 响应体不是合法 JSON 或缺少 `action` 字段
- **THEN** resolver 捕获解析异常并返回 `null`，调用方降级为 commitText

### Requirement: 配置从 assets 读取
`LlmIntentResolver` SHALL 在初始化时从 `assets/llm_config.json` 读取 `baseUrl`、`deployment`、`apiVersion`、`apiKey` 字段，不得在代码中硬编码。

#### Scenario: 配置文件存在
- **WHEN** `assets/llm_config.json` 存在且包含必要字段
- **THEN** resolver 使用该配置构建请求 URL 和认证头

#### Scenario: 配置文件缺失或字段不完整
- **WHEN** `assets/llm_config.json` 不存在或字段缺失
- **THEN** resolver 在初始化时记录错误日志并在 `resolve()` 调用时返回 `null`
