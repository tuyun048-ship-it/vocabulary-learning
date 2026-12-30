# 阶段七：退出和恢复

- 日期：2026-12-26
- 目标：能处理 5 分钟规则
- 状态：已完成退出保留、暂停/恢复和 5 分钟无活动自动重启

## 状态语义

| 状态 | 含义 |
| --- | --- |
| `ACTIVE` | 正在学习 |
| `PAUSED` | 已暂停，保留当前运行实例和进度 |
| `EXITED` | 用户退出了学习界面，但单元仍可恢复 |
| `COMPLETED` | 单元已完成 |

退出和暂停不再结束当前 `SessionRun`，也不再设置 `endedAt`。`endedAt` 只在单元完成时设置。`EXITED` 和 `PAUSED` 都仍被视为当前学习单元，避免用户离开后丢失进度。

## 5 分钟规则

规则依据服务端 `learning_session.last_active_at`，不依赖浏览器关闭时间，阈值固定为 5 分钟。

超过 5 分钟时：

1. 当前 `SessionRun` 结束并标记为 `INTERRUPTED`。
2. 创建新的 `SessionRun`，`run_number` 加 1，`restart_reason` 为 `INACTIVITY_TIMEOUT`。
3. 所有 `session_word` 重置为 `PENDING`，进度重新计算。
4. 旧运行实例中未提交的 `question_attempt` 标记为 `ABANDONED`，`evidence_eligible` 设为 `false`。
5. 单元恢复为 `ACTIVE`，`last_active_at` 更新为当前时间。
6. 写入一条 `SESSION_RESTART` 学习事件，事件数据包含 `reason`、`source` 和 `previousRunId`。

检查时机：

| 入口 | 行为 |
| --- | --- |
| `GET /learning/current`、`GET /learning/sessions/{id}`、`GET /learning/sessions/{id}/progress` | 超时则重启；未超时保留 `EXITED`/`PAUSED` 状态 |
| `GET /current-word`、`GET /questions/next` | 超时重启；未超时且处于退出/暂停则恢复原进度 |
| `POST /questions/{id}/submit`、`POST /questions/{id}/start`、`POST /learning/sessions/{id}/complete-word`、`POST /learning/sessions/{id}/complete` | 超时重启并返回 `LEARN_SESSION_RESTART_REQUIRED`；退出/暂停但未超时则返回 `LEARN_SESSION_INVALID_STATE`，需要先恢复 |
| `POST /exit`、`POST /pause` | 超时则先按 5 分钟规则重启，然后标记为退出/暂停 |
| `POST /resume` | 未超时恢复原运行实例；超时则重启 |

超时重启在请求引用的运行实例已经不是当前实例时，事务仍会提交重启状态，然后返回 `LEARN_SESSION_RESTART_REQUIRED`，客户端应重新获取当前单元。该行为通过 `SessionRestartRequiredException` 和 `noRollbackFor` 实现。

## 退出规则

`POST /learning/sessions/{id}/exit`：

- 当前单元标记为 `EXITED`。
- 当前 `SessionRun` 保持 `ACTIVE`。
- 未提交答题记录标记为 `ABANDONED`。
- 写入 `SESSION_EXIT` 事件，记录当前运行实例和当前未完成单词。
- 幂等重放不会重复写入事件。
- 退出后的单元仍是当前单元，可通过 `resume` 或 `current-word` 继续；超过 5 分钟则自动重启。

## 暂停和恢复

阶段七补充了以下接口，用于对应设计书 6.2 中已经定义但 7.4 API 表遗漏的暂停/恢复方法：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/learning/sessions/{id}/pause` | 暂停当前单元，保留运行实例和进度 |
| POST | `/api/v1/learning/sessions/{id}/resume` | 恢复暂停/退出的单元；超时则重启 |

暂停不会结束运行实例；恢复在 5 分钟内保留原进度，超过 5 分钟则按重启规则运行。

## 服务端时间修正

阶段七发现并修复了一个时间问题：JVM 默认时区为 Asia/Shanghai，而 JDBC 连接时区为 UTC，导致 `LocalDateTime` 写入 MySQL 时偏移 8 小时。现在应用入口将 JVM 默认时区固定为 UTC，数据库实际存储 UTC 时间，接口时间字段返回带 `Z` 的 UTC Instant。

## 代码结构

- `com.vocab.learning.application.LearningSessionRecoveryService`
- `com.vocab.learning.application.SessionRestartRequiredException`
- `com.vocab.question.application.QuestionAttemptAbandonService`
- `LearningSessionService`：退出、暂停、恢复、5 分钟检查
- `QuestionService`：取题/开始/提交时应用 5 分钟检查
- `LearningSessionController`：新增 pause/resume 接口

## 数据库

- 阶段七没有新增迁移，当时 Flyway 为 v7；阶段八、阶段九新增 V8、V9 后当前为 v9。
- 业务表仍为 22 张。
- 依赖已有字段：`learning_session.last_active_at`、`session_run.restart_reason`、`session_word.status`、`question_attempt.evidence_eligible`。

## 验证结果

- `.\mvnw.cmd -B clean package`：31 个测试全部通过，构建成功。
  - 学习单元接口测试 9 个。
  - 题目接口测试 9 个。
  - 学习事件接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 新增阶段七测试验证：
  - 退出后单元状态为 `EXITED`，当前单元仍可查询，运行实例保持 `ACTIVE`。
  - 5 分钟内恢复保持原运行实例和进度。
  - 将 `last_active_at` 调整到 6 分钟前，下一次当前单元访问自动创建 run 2，旧 run 变为 `INTERRUPTED`，进度归零。
  - 5 分钟重启写入 `SESSION_RESTART` 事件，`reason` 为 `INACTIVITY_TIMEOUT`。
  - 暂停/恢复保持进度和运行实例。
  - 题目提交遇到超时重启时返回 `LEARN_SESSION_RESTART_REQUIRED`，重启状态和旧答题记录的 `ABANDONED` 状态已提交。

## 暂未实现与已知限制

- 5 分钟检查是“下次访问时检查”，没有后台定时任务；如果用户不再访问，数据库不会主动在 5 分钟整点创建新 run。
- 前端退出确认弹窗和恢复页面尚未接入，按设计书留到阶段十一。
- 暂停/恢复接口不在原 7.4 API 表中，是阶段七为阶段目标补充的接口。
- 本地用户仍无登录鉴权。
- 阶段八已完成算法接口，阶段九已完成第一版记忆算法。

## 下一步

阶段八“算法接口”、阶段九“第一版记忆算法”、阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段八记录](phase-8-algorithm-interface.md)、[阶段九记录](phase-9-first-memory-algorithm.md)、[阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。
