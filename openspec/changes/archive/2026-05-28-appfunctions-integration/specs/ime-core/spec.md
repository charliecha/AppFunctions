## MODIFIED Requirements

### Requirement: 文字提交到输入框
IME SHALL 通过 `InputConnection` 将识别结果文字提交到当前焦点输入框。识别结果优先经过意图解析，匹配到 App Function 时执行跨 App 调用而非 commitText；无匹配意图或调用失败时降级为 commitText。

#### Scenario: 提交识别结果（无意图匹配）
- **WHEN** ASR 返回最终识别文字且未匹配任何 App Function 意图
- **THEN** 文字出现在当前焦点输入框的光标位置，原有文字保留

#### Scenario: 追加空格
- **WHEN** 识别结果提交后输入框非空
- **THEN** 在识别文字末尾追加一个空格，方便连续语音输入

#### Scenario: App Function 调用成功时不 commitText
- **WHEN** ASR 返回的识别文字匹配到 App Function 意图且调用成功
- **THEN** 不向输入框提交任何文字，仅显示 Toast 反馈

#### Scenario: App Function 调用失败时降级 commitText
- **WHEN** ASR 返回的识别文字匹配到 App Function 意图但调用失败
- **THEN** 将原始识别文字通过 commitText 上屏，行为与无意图匹配时一致
