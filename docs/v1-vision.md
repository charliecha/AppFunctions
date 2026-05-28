# AppFunction × 输入法 — v1 路线图

## v0 验证了什么

v0 证明了技术路径的可行性：

- 输入法可以通过 `AppFunctionSearchSpec()` 动态发现设备上所有已注册的 AppFunction，无需硬编码
- LLM（Azure OpenAI）可以根据动态生成的 schema 完成意图解析，输出结构化 JSON
- `AppFunctionManager.executeAppFunction()` 可以跨进程调用第三方 App 的能力
- 后台唤起 Activity 需要绕过 Android BAL 限制，Notification + PendingIntent 是正确路径

v0 的核心价值不在于"创建笔记"这个功能，而在于证明了**任何第三方 App 注册 AppFunction 后，输入法无需改动代码就能调用它**。这是可以随生态扩展的架构。

---

## v0 的已知问题

| 问题 | 影响 | 根因 |
|------|------|------|
| `ExecuteAppFunctionResponse` hidden API | 无法读取返回值（id 始终为 0） | 平台限制，无法绕过 |
| 缺少 read 类 AppFunction | LLM 无法查询现有数据，Agent 能力受限 | NoteProvider 只有 write 操作 |
| 每次调用重新 discover | 延迟高，浪费资源 | `observeAppFunctions` 未缓存 |
| 无多步骤编排能力 | 只能执行单条指令 | 无 Agent loop，无状态管理 |
| 无用户确认机制 | 高风险操作（支付、发送消息）直接执行 | 无 intent 确认 UI |
| 通知是唯一反馈形式 | 用户体验割裂，需要离开输入法 | BAL 限制 + IME 内无原生通知 |

---

## v1 目标

**从"能用"到"好用"。**

v1 不追求扩大 AppFunction 生态覆盖，而是把现有能力做深：让 Agent 能够先读后写、多步骤推理、在输入法内给用户反馈，并建立基础的安全机制。

---

## v1 四个核心方向

### 1. Read-Then-Act：补全 Agent 的感知能力

v0 的 LLM 是盲目的——它只能执行操作，无法查询现有状态。真正有价值的 Agent 需要先读再写。

**NoteProvider 需要新增：**
- `LIST_NOTES`：返回笔记列表（id、title、时间）
- `SEARCH_NOTES`：按关键词搜索笔记内容
- `GET_NOTE`：按 id 获取完整笔记内容

有了这些，用户可以说"帮我找上次的会议记录"或"把今天的笔记加一条总结"，而不只是"新建一条笔记"。

**架构变化：**

```
用户意图
  │
  ▼
LlmIntentResolver
  ├── 第一轮：判断是否需要先查询
  │     ├── 需要 → 执行 read AppFunction → 把结果注入 context
  │     └── 不需要 → 直接构造 execute intent
  ▼
AppFunctionCaller.executeFunction()
```

### 2. AppFunction 发现结果缓存

每次 resolve 重新订阅 `observeAppFunctions` Flow 是不必要的。AppFunction 注册表不会频繁变化（只在 App 安装/卸载/更新时变化）。

**方案：**
- `LlmIntentResolver` 初始化时做一次全量 discover，结果存内存
- 监听 `observeAppFunctions` Flow 的增量变化，触发局部更新
- 冷启动首次 discover 超时降级到空列表，不阻塞用户

**预期收益：** 意图解析延迟从 ~6s（LLM 10s + discover 5s 并发）降到 ~3s（LLM 10s，discover 结果已就绪）。

### 3. IME 内联反馈 UI

当前用户体验：说完话 → 等待 → 通知栏弹出 → 点击通知 → 跳转 App。割裂感强，且用户不知道在等什么。

**v1 目标：在键盘内部完成反馈闭环。**

键盘布局增加一个结果卡片区域：
```
┌─────────────────────────────────┐
│  ✓ 笔记已创建                    │
│  "今天的会议记录"   [打开] [复制] │
└─────────────────────────────────┘
[ 🎤 点击麦克风开始语音输入        ]
```

- 执行成功后在键盘内展示结果卡片，3 秒后自动收起
- 保留"打开"按钮，点击后才触发 Notification PendingIntent（用户主动触发，绕过 BAL）
- 对于 read 类操作（搜索结果），直接在卡片内展示，不需要跳转

### 4. 意图确认机制

高风险操作（未来接入支付、消息发送等）不能直接执行。

**分级确认策略：**

| 风险等级 | 操作类型 | 处理方式 |
|---------|---------|---------|
| 低 | 创建、查询 | 直接执行，结果内联展示 |
| 中 | 修改、删除 | 键盘内弹出确认卡片 |
| 高 | 支付、发送消息 | 强制展示完整参数，需点击确认 |

风险等级由 AppFunction 的 `schema` 元数据中的 `category` 决定，或由 LLM 根据语义判断。

---

## v1 技术架构

```
用户语音 / 文字
  │
  ▼
VoiceRecognitionManager
  │  ASR 文字
  ▼
LlmIntentResolver
  ├── AppFunctionCache（内存缓存，增量更新）
  ├── 动态 system prompt（schema + read 结果）
  ├── Azure OpenAI → 结构化意图 JSON
  │   {"action": "...", "params": {...}, "requires_read": [...]}
  └── 超时降级 → commitText
  │
  ▼
AgentExecutor（新增）
  ├── 如需先 read → AppFunctionCaller.executeFunction(read) → 注入结果
  ├── 执行 write → AppFunctionCaller.executeFunction(write)
  └── 返回 AgentResult（success / error / confirmation_required）
  │
  ▼
IME ResultCard UI（键盘内联反馈）
  ├── 成功 → 展示结果卡片
  ├── 需确认 → 展示确认卡片 → 用户点击 → 继续执行
  └── 失败 → 降级 commitText
```

---

## v1 与 v0 的关键差异

| 维度 | v0 | v1 |
|------|----|----|
| AppFunction 发现 | 每次调用重新 discover | 启动时缓存，增量更新 |
| Agent 能力 | 单步 write only | read-then-act，多步推理 |
| 用户反馈 | 通知栏（需离开输入法） | 键盘内联结果卡片 |
| 安全机制 | 无 | 分级确认，高风险操作需用户确认 |
| NoteProvider | createNote + openNote | + listNotes + searchNotes + getNote |

---

## 不在 v1 范围内

- 多 App 协作编排（跨 App 的 Agent 工作流）
- 离线 LLM（设备端模型替代云端 API）
- 第三方 App 生态建设（超出 NoteProvider demo 范围）
- 持久化 Agent 会话（跨输入框的对话上下文）
- AppFunction 返回值解析（hidden API 限制未解除前无法实现）

这些是 v2 的方向。

---

## 成功标准

v1 完成的标志：

1. 用户说"帮我找上周的笔记"，键盘内展示搜索结果列表
2. 用户说"新建一条笔记叫XXX"，键盘内弹出"✓ 笔记已创建"卡片，点击可跳转
3. 长按麦克风从触发到键盘内反馈，端到端延迟 ≤ 4 秒（P90）
4. 连续 10 次触发，AppFunction discover 不重新发起网络请求
