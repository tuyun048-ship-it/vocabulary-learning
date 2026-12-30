# 阶段四：学习单元模块

- 日期：2026-12-25
- 目标：能创建和完成学习单元
- 状态：已完成第一版学习单元生命周期；5 分钟自动恢复已在阶段七补充

## 实现范围

按技术实施设计书 7.4 实现接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/learning/first-session` | 创建首次学习单元 |
| POST | `/api/v1/learning/review-session` | 创建复习单元 |
| GET | `/api/v1/learning/current` | 获取当前单元 |
| GET | `/api/v1/learning/sessions/{id}` | 单元详情 |
| GET | `/api/v1/learning/sessions/{id}/progress` | 单元进度 |
| GET | `/api/v1/learning/sessions/{id}/current-word` | 当前单词 |
| POST | `/api/v1/learning/sessions/{id}/complete-word` | 完成当前单词 |
| POST | `/api/v1/learning/sessions/{id}/complete` | 完成单元 |
| POST | `/api/v1/learning/sessions/{id}/exit` | 退出单元 |
| POST | `/api/v1/learning/sessions/{id}/restart` | 重新开始单元 |

请求体：

- `complete-word`：`{ "wordId": "..." }`
- `complete`、`exit`：`{ "idempotencyKey": "..." }`
- `restart`：`{ "idempotencyKey": "...", "reason": "..." }`，`reason` 可选

`complete`、`exit`、`restart` 按设计书 10.1 要求提供幂等键，写入 `idempotency_record`。相同幂等键重复请求不会重复修改状态；相同键但不同单元会返回 `COMMON_DUPLICATE_REQUEST`。

## 状态模型

- 单元类型：`FIRST_LEARNING`、`REVIEW`
- 单元状态：`ACTIVE`、`COMPLETED`、`EXITED`；`PAUSED` 已预留，当前没有暂停接口
- 运行实例状态：`ACTIVE`、`COMPLETED`、`EXITED`、`INTERRUPTED`
- 单元单词状态：`PENDING`、`IN_PROGRESS`、`COMPLETED`
- 用户单词状态：`LEARNING`、`LEARNED`、`REVIEWING`、`REVIEWED`

说明：

- 首次学习选择最多 10 个有效且尚未出现在 `user_word` 中的单词，按难度、拼写排序。
- 复习单元当前从 `user_word` 中按最近出现时间选择最多 10 个单词。这是阶段十复习计划接入前的临时策略。
- 当前 `GET current-word` 会把 `PENDING` 单词置为 `IN_PROGRESS` 并更新 `last_active_at`，为后续 5 分钟规则准备数据。
- 完成单词后，首次学习单词标记为 `LEARNED`，复习单词标记为 `REVIEWED`。
- 完成单元要求所有 `session_word` 都为 `COMPLETED`，否则返回 `LEARN_WORD_NOT_COMPLETED`。
- 重新开始会创建新的 `session_run`，旧运行实例标记为 `INTERRUPTED`，所有 `session_word` 重置并重新从第 1 个单词开始。
- 单元表使用 `@Version` 乐观锁；版本冲突返回 `DATA_VERSION_CONFLICT`。
- 数据库仍用 `DATETIME(3)` 存 UTC；接口时间字段转换为 UTC 的 ISO-8601 Instant（以 `Z` 结尾），由前端转换为本地时区。

## 代码结构

- `com.vocab.learning.controller.LearningSessionController`
- `com.vocab.learning.application.LearningSessionService`
- `com.vocab.learning.domain`：`LearningSession`、`SessionRun`、`SessionWord`、`UserWord` 及状态枚举
- `com.vocab.learning.infrastructure`：4 个学习单元仓储
- `com.vocab.learning.dto`：单元详情、进度、当前单词、运行实例、单元单词和请求对象
- `com.vocab.common.idempotency`：幂等记录实体与仓储
- `com.vocab.common.config.LocalUserContext`：Demo 本地用户标识

Controller 只调用 Application Service；写操作使用事务，读操作使用只读事务；查询路径不直接访问 Repository。

## 数据库

- 新增 `V6__seed_local_user.sql`，写入 `app_user` 的本地用户 `local`，ID 为 `11111111-1111-4111-8111-111111111111`。
- 未新增表；学习单元使用阶段二建立的 `learning_session`、`session_run`、`session_word`、`user_word`、`idempotency_record` 表。
- 阶段四时为 v6；阶段九后为 v9，仍为 22 张业务表。
- 阶段五补充：退出、重新开始、完成单元会自动写入 `learning_event`，无新增表结构。

## 验证结果

- `.\mvnw.cmd -B test`：13 个测试全部通过。
  - 学习单元接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 阶段四时删除测试库后，Flyway 从空库执行 V1-V6，`ddl-auto: validate` 通过；阶段九已再次从空库验证到 V1-V9。
- 手工冒烟验证：
  - 创建首次学习单元，返回 10 个单词。
  - 当前单词返回 `apple`，并包含词义、例句和词形。
  - 完成当前单词后进度变为 1/10。
  - 未完成全部单词时完成单元返回 422。
  - 重新开始生成 run 2，重复相同幂等键不会生成 run 3。
  - 阶段七后退出保留 `EXITED` 可恢复状态，原阶段四的“退出后当前单元返回 404”行为已调整。
  - 完成首次学习后可创建复习单元。

## 暂未实现

以下为阶段四时仍未实现的内容；其中 5 分钟规则和暂停/恢复已在阶段七补充，答题模块已在阶段六补充，第一版记忆算法已在阶段九补充。

- `initializeUser` 与 `/system` 初始化接口（本地用户已通过 V6 预置，初始化流程留待系统模块）。
- 第一版记忆算法已在阶段九完成；复习计划生成已在阶段十完成。
- 单元完成后的算法计算和下一次复习计划触发。
- 词数设置：当前固定每次最多 10 个，用户设置接口尚未实现。
- 登录与多用户：当前所有接口使用预置本地用户。
- 前端学习页面，按设计书 14.2 留到阶段十一前后端整合。

## 下一步

阶段五“事件记录”、阶段六“题目模块”、阶段七“退出和恢复”、阶段八“算法接口”、阶段九“第一版记忆算法”、阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段五记录](phase-5-learning-event-module.md)、[阶段六记录](phase-6-question-module.md)、[阶段七记录](phase-7-exit-and-recovery.md)、[阶段八记录](phase-8-algorithm-interface.md)、[阶段九记录](phase-9-first-memory-algorithm.md)、[阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。阶段四已提供单元、运行实例、当前单词和进度数据，供事件、答题、算法、复习和前端模块使用。
