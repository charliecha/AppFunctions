# AppFunction × 输入法 — v0 架构与价值思考

## 输入法是天然的「意图入口」

用户在任何 App 里打开键盘，本质上都是在「表达意图」。传统输入法只做一件事：把意图转成文字。AppFunction 让输入法可以做第二件事：**直接执行意图**，跳过「打字 → 提交 → App 处理」的完整循环。

这个位置的独特性在于：输入法是系统里极少数**跨 App 存在**的 UI 组件。它不属于任何一个 App，却能在所有 App 里出现。这使得它可以调用任意第三方 App 的能力，而不需要用户切换上下文。

---

## 打破「App 孤岛」的关键路径

Android 生态的核心矛盾：**用户的工作流是跨 App 的，但每个 App 都是封闭的**。

用户在微信里看到内容想记到笔记 App，现在需要：复制 → 切换 App → 粘贴 → 保存。有了 AppFunction + 输入法：说一句话，直接完成。

输入法因为跨 App 的特性，天然是这个「胶水层」最合适的载体。其他候选者（快捷指令、通知栏、桌面小组件）都有各自的上下文限制，而输入法在用户最活跃的时刻出现。

---

## 对输入法商业模式的结构性影响

传统输入法的商业价值来自**流量**（用户时长、皮肤、表情包）。AppFunction 引入了一个新维度：**能力分发**。

- 第三方 App 注册 AppFunction → 输入法获得调用能力
- 用户通过输入法完成跨 App 操作 → 输入法成为效率工具而非单纯输入工具
- 高价值的 AppFunction（支付、预订、工作流）→ 输入法从流量入口变成**交易/效率入口**

这是从「工具」到「平台」的转变机会。

---

## LLM 在这里的乘数效应

单独的 AppFunction 调用是规则触发的，价值有限。但 LLM + AppFunction 的组合产生了质的变化：

**LLM 解决了「意图理解」的模糊性**，AppFunction 解决了「跨 App 执行」的权限和发现问题。两者结合后，用户不需要学习任何命令语法，说自然语言就能驱动任意注册了 AppFunction 的 App。

这实际上是**在系统层实现了一个 Agent**——输入法拿到用户意图，查询设备上有哪些能力（`AppFunctionSearchSpec()`），决策后执行。设备侧 Agent，天然离线（发现阶段）、无需切换上下文、低隐私泄露风险。

---

## v0 实现架构

```
用户语音
  │
  ▼
VoiceRecognitionManager (SpeechRecognizer, zh-CN)
  │  ASR 文字
  ▼
LlmIntentResolver
  ├── AppFunctionSearchSpec() → 查询设备上所有已注册 AppFunctions
  ├── 动态生成 system prompt（schema + 参数元数据）
  ├── Azure OpenAI gpt-5.4 → 结构化 JSON 意图
  │   {"action":"actions.intent.CREATE_NOTE","params":{"title":"...","content":""}}
  └── 超时/解析失败 → null
  │
  ▼
AppFunctionCaller.executeFunction(schemaType, params)
  ├── resolveFunction → AppFunctionMetadata（包名 + 函数 ID）
  ├── GenericDocument 构建参数（按值类型分发）
  ├── platform AppFunctionManager.executeAppFunction()
  └── CREATE_NOTE 后自动调用 openNote(-1) 刷新列表
  │
  ▼
NoteProvider AppFunctionService（Room DB 写入 / MainActivity 打开）
```

**关键设计决策：**

| 决策 | 选择 | 原因 |
|------|------|------|
| AppFunction 发现 | `AppFunctionSearchSpec()` 无参查全部 | 新增第三方 AppFunction 无需改 IME 代码 |
| Intent 表示 | `AppFunctionIntent.Execute(schemaType, params)` 通用结构 | 不对具体函数硬编码，随生态扩展 |
| HTTP 客户端 | OkHttp | Android 标准选择，suspend 友好 |
| JSON 解析 | org.json | 已内置，无需额外依赖 |
| LLM 配置 | `assets/llm_config.json`（gitignored） | API key 不进代码仓库 |
| 超时 | 10s LLM + 5s AppFunction | 超时后 commitText 降级，不阻塞用户 |

---

## 当前约束与已知问题

**`ExecuteAppFunctionResponse` hidden API**
平台限制导致 `resultDocument.getPropertyLong("id")` 始终返回 0。CREATE_NOTE 后用 `openNote(-1)` 触发列表刷新而非精确跳转。

**查询型 AppFunction 缺失**
LLM 无法凭空知道存在哪些笔记的 id，`OPEN_NOTE` 只能由用户明确说出数字 id。真正有价值的 Agent 需要先 read（`LIST_NOTES`、`SEARCH_NOTES`）再 act。

**每次 resolve 重新 discover**
`observeAppFunctions` 是 Flow，v0 每次调用都重新订阅。应缓存结果，监听变化时更新。

**模拟器 ASR 限制**
模拟器无真实麦克风输入，`NO_SPEECH_DETECTED`（Google 私有错误码 -1）。当前以长按麦克风触发硬编码文本作为调试入口，真机走真实 ASR。

---

## 这个方向真正的价值

不在于「创建笔记」这个具体功能，而在于：

**任何第三方 App 注册 AppFunction 之后，输入法无需任何代码改动就能获得调用它的能力。**

这是一个可以随生态扩展的架构，而不是一个固定功能集合。输入法从文字转换工具变成了可以感知设备能力、理解用户意图、跨 App 执行操作的系统级 Agent 入口。
