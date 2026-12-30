# 阶段五：学习事件模块

- 日期：2026-12-26
- 目标：能保存学习行为
- 状态：已完成事件上报、查询、详情和会话生命周期自动事件

## 实现范围

按技术实施设计书 7.5 实现接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/events` | 上报学习事件，事件类型在请求体中 |
| GET | `/api/v1/events` | 分页查询学习事件 |
| GET | `/api/v1/events/{id}` | 查询单个学习事件 |

支持的事件类型：

| 事件类型 | 说明 |
| --- | --- |
| `WORD_VIEW` | 查看单词 |
| `AUDIO_PLAY` | 播放发音 |
| `IMAGE_VIEW` | 查看图片 |
| `HINT_VIEW` | 查看提示 |
| `WORD_RETURN` | 返回上一个单词详情 |
| `SESSION_EXIT` | 退出学习单元 |
| `SESSION_RESTART` | 重新开始学习单元 |
| `SESSION_COMPLETE` | 完成学习单元 |
| `ANSWER_SUBMITTED` | 提交答案（阶段六补充，由答题模块自动写入） |

`SESSION_COMPLETE` 是为满足设计书 9.5“单元完成时保存单元完成事件”补充的类型；其余类型对应设计书 6.3 的方法清单。

### 上报规则

- 事件时间 `occurredAt` 和创建时间 `createdAt` 由服务端生成，统一使用 UTC，并截断到毫秒；不接收浏览器时间作为事件时间。
- `validity` 当前固定为 `VALID`。
- `eventData` 是可选 JSON 对象，保存到 `learning_event.event_data` JSON 列。
- 单词事件（`WORD_VIEW`、`AUDIO_PLAY`、`IMAGE_VIEW`、`HINT_VIEW`、`WORD_RETURN`）要求 `wordId`，并校验单词存在。
- 会话事件（`SESSION_EXIT`、`SESSION_RESTART`、`SESSION_COMPLETE`）要求 `sessionId`，并校验会话存在且属于当前用户。
- 提供 `sessionRunId` 时必须提供 `sessionId`，并校验运行实例属于该会话。
- 只新增事件，没有修改和删除接口。

### 查询规则

- 支持 `sessionId`、`sessionRunId`、`wordId`、`eventType` 过滤。
- 分页参数 `page` 从 0 开始，`size` 为 1 到 100。
- 默认按 `occurredAt` 降序、`id` 降序排列。
- 查询和详情都限定为当前本地用户的事件。
- 事件不存在时返回 404，错误码 `COMMON_RESOURCE_NOT_FOUND`。

## 自动事件

以下学习单元操作在同一个事务内自动写入学习事件：

| 操作 | 事件 | 关联信息 |
| --- | --- | --- |
| 退出单元 | `SESSION_EXIT` | 当前运行实例、当前未完成单词、来源 `learning_session` |
| 重新开始单元 | `SESSION_RESTART` | 新运行实例、`previousRunId`、可选 `reason` |
| 完成单元 | `SESSION_COMPLETE` | 被完成的运行实例、来源 `learning_session` |

幂等重放不会重复写入自动事件。如果事件写入失败，退出、重启或完成事务会整体回滚，不会出现“状态成功但事件丢失”的结果。

## 代码结构

- `com.vocab.learning.controller.LearningEventController`
- `com.vocab.learning.application.LearningEventService`
- `com.vocab.learning.domain.LearningEvent`、`LearningEventType`
- `com.vocab.learning.infrastructure.LearningEventRepository`
- `com.vocab.learning.dto`：事件命令、上报请求、查询对象和响应
- `LearningSessionService` 在退出、重启、完成单元时调用 `LearningEventService`

## 数据库

- 使用阶段二创建的 `learning_event` 表，没有新增迁移。
- 阶段五时为 v6；阶段九后当前为 v9，业务表仍为 22 张。
- `event_data` 使用 Hibernate JSON 映射为 `Map<String, Object>`，数据库实际类型为 JSON 对象，不是 JSON 字符串。

## 验证结果

- `.\mvnw.cmd -B clean package`：20 个测试全部通过，构建成功。
  - 学习事件接口测试 7 个。
  - 学习单元接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 手工冒烟验证：
  - `WORD_VIEW` 带嵌套 `eventData` 上报成功，响应中的 `eventData` 为 JSON 对象。
  - 数据库 `JSON_TYPE(event_data)` 返回 `OBJECT`。
  - 事件列表按 `wordId`、`eventType` 查询和分页正常。
  - 退出单元后自动生成一条 `SESSION_EXIT`，重复幂等请求不会重复生成。
  - 事件详情和不存在事件的 404 响应正常。
  - 缺少必要引用、未知单词、未知会话、未知事件类型均返回对应错误。

## 暂未实现与已知限制

- `POST /events` 当前没有幂等键；设计书 10.1 没有把事件上报列入必须幂等的接口，客户端网络重试可能产生重复事件。
- 查询暂不支持时间范围、`validity` 过滤和全文条件。
- `eventData` 当前限定为 JSON 对象，不支持顶层数组或标量。
- 学习事件已作为 `MemoryInput` 的一部分提供给算法模块；答题事件已在阶段六接入，第一版记忆算法已在阶段九实现。
- 没有显式的“单元开始”事件；当前通过 `learning_session` 记录单元开始。
- 前端事件上报页面尚未接入，按设计书留到阶段十一。
- 本地用户仍无登录鉴权。

## 下一步

阶段六“题目模块”、阶段七“退出和恢复”、阶段八“算法接口”、阶段九“第一版记忆算法”、阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段六记录](phase-6-question-module.md)、[阶段七记录](phase-7-exit-and-recovery.md)、[阶段八记录](phase-8-algorithm-interface.md)、[阶段九记录](phase-9-first-memory-algorithm.md)、[阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。阶段五的事件上报、查询和自动事件已为答题、恢复、算法、复习和前端模块提供记录基础。
