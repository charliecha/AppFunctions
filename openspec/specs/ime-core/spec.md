# ime-core Specification

## Purpose
TBD - created by archiving change minimal-voice-ime. Update Purpose after archive.
## Requirements
### Requirement: IME 注册与启用
系统 SHALL 能够在"语言和输入法"设置中发现并启用本输入法。

#### Scenario: 用户启用输入法
- **WHEN** 用户进入系统设置 → 语言和输入法 → 管理键盘
- **THEN** 列表中显示本输入法，用户可将其打开

#### Scenario: 用户切换到本输入法
- **WHEN** 用户长按输入框或通过系统切换器选择本输入法
- **THEN** 本输入法的键盘窗口弹出，替换原有输入法

### Requirement: 软键盘窗口显示
IME SHALL 在任意 App 的输入框获得焦点时显示软键盘窗口。

#### Scenario: 输入框获得焦点
- **WHEN** 用户点击任意 App 中的文本输入框
- **THEN** 本 IME 的软键盘窗口从屏幕底部弹出

#### Scenario: 输入框失去焦点
- **WHEN** 用户点击非输入区域或按返回键
- **THEN** 软键盘窗口收起隐藏

### Requirement: 文字提交到输入框
IME SHALL 通过 `InputConnection` 将识别结果文字提交到当前焦点输入框。

#### Scenario: 提交识别结果
- **WHEN** ASR 返回最终识别文字
- **THEN** 文字出现在当前焦点输入框的光标位置，原有文字保留

#### Scenario: 追加空格
- **WHEN** 识别结果提交后输入框非空
- **THEN** 在识别文字末尾追加一个空格，方便连续语音输入

