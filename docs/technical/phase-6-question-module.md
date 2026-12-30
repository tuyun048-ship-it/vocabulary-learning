# 阶段六：题目模块

- 日期：2026-12-26
- 目标：能答题并保存记录
- 状态：已完成题目读取、开始答题、提交答案、答题记录、幂等和答题事件

## 实现范围

按技术实施设计书 7.6 实现接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/questions/next` | 获取当前单词的下一道题，可选 `sessionId` |
| GET | `/api/v1/questions/{id}` | 获取题目内容，不返回正确答案 |
| POST | `/api/v1/questions/{id}/start` | 开始答题，创建 `IN_PROGRESS` 记录 |
| POST | `/api/v1/questions/{id}/submit` | 提交答案 |
| GET | `/api/v1/attempts/{id}` | 查看答题结果 |
| GET | `/api/v1/attempts` | 查询答题历史 |

已实现的题型策略：

- `MultipleChoiceHandler`：选择题，支持中译英和英译中方向
- `SpellingHandler`：英文拼写题

其他题型 `WORD_MATCHING`、`FILL_BLANK`、`SENTENCE_TRANSLATION`、`WORD_BLOCK_ORDERING`、`LISTENING`、`GRAMMAR` 已在枚举中保留为扩展点，当前没有 handler。

## 题目数据

新增 `V7__seed_questions.sql`，为 20 个单词各生成：

- 1 道 `MULTIPLE_CHOICE`（`WORD_RECALL`，中译英，4 个选项）
- 1 道 `SPELLING`（`SPELLING`，中文提示 + 首字母 + 字母数）

共 40 道题。选项当前保存在 `question_content.options` JSON 中；设计书将 `answer_option` 定义为可选独立表，本阶段未使用该表。

选择题内容示例：

```json
{
  "direction": "ZH_TO_EN",
  "prompt": "选择与“苹果”对应的英文单词",
  "meaningZh": "苹果",
  "options": ["apple", "book", "water", "school"]
}
```

拼写题内容示例：

```json
{
  "direction": "ZH_TO_EN",
  "prompt": "请拼写“苹果”对应的英文单词",
  "meaningZh": "苹果",
  "letterCount": 5,
  "firstLetter": "a"
}
```

提交答案格式：

- 选择题：`{"selectedOption": "apple"}`
- 拼写题：`{"answer": "apple"}`

## 答题流程与事务

1. `GET /questions/next` 只选择当前学习单元当前单词的题目，优先返回已有 `IN_PROGRESS` 记录的题目。
2. `POST /questions/{id}/start` 校验会话、运行实例、当前单词和题目归属，创建答题记录并保存正确答案快照。
3. `POST /questions/{id}/submit` 在事务内完成：状态校验、答案校验、策略评估、保存答题记录、写入 `ANSWER_SUBMITTED` 事件、更新 `user_word.last_seen_at` 和会话活跃时间、写入幂等记录。
4. 任何一步失败都会回滚，不会出现答题记录成功但事件或状态未保存的半成功情况。
5. 退出、重新开始、完成学习单元时，未提交的 `IN_PROGRESS` 答题记录会被标记为 `ABANDONED`，并把 `evidence_eligible` 设为 `false`。

### 时间与幂等

- `activeDurationMs` 以服务端 `startedAt` 到提交时间重新计算，不信任客户端耗时；客户端传入值只进入事件数据的 `clientActiveDurationMs`。
- 提交答案要求 `idempotencyKey`。重复提交相同幂等键返回原答题记录，不重复写入记录、事件或状态。
- 相同幂等键用于不同会话/运行实例/题目时返回 `COMMON_DUPLICATE_REQUEST`。
- 数据库对幂等键有唯一约束，作为并发提交的最后一道保护。
- `QuestionAttempt` 使用状态校验和悲观写锁，避免同一题被并发重复提交。

### 评估规则

- 选择题：比较 `selectedOption` 与正确答案，忽略前后空格和大小写；错误类型为 `WRONG_OPTION`，空答案为 `EMPTY_ANSWER`。
- 拼写题：忽略大小写和前后空格；完全正确时完成度为 1.0000，错误时按编辑距离计算完成度，错误类型包括 `MISSING_LETTERS`、`EXTRA_LETTERS`、`SPELLING_ERROR`、`EMPTY_ANSWER`。
- 正确答案只在提交后的答题结果中返回；题目详情和开始答题接口不暴露正确答案。

## 代码结构

- `com.vocab.question.controller.QuestionController`
- `com.vocab.question.application.QuestionService`
- `com.vocab.question.application.handler`：`QuestionHandler`、`MultipleChoiceHandler`、`SpellingHandler`、`AnswerCommand`、`QuestionResult`
- `com.vocab.question.domain`：`Question`、`QuestionAttempt`、`QuestionType`、`TargetAbility`、`QuestionAttemptStatus`
- `com.vocab.question.infrastructure`：题目和答题记录仓储
- `com.vocab.question.dto`：请求、题目、开始答题和答题结果响应

## 数据库

- 新增 `V7__seed_questions.sql`，只增加题目数据，没有新增表结构。
- Flyway 当前版本为 v9，业务表仍为 22 张。
- 题目正确答案保存为 `question.correct_answer` 的 JSON 快照；答题记录保存作答时的 `answer_content` 和 `correct_answer` 快照。
- `ANSWER_SUBMITTED` 是阶段六新增的学习事件类型。

## 验证结果

- `.\mvnw.cmd -B clean package`：28 个测试全部通过，构建成功。
  - 题目接口测试 8 个。
  - 学习事件接口测试 7 个。
  - 学习单元接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 手工冒烟验证：
  - 首次学习单元取到 `apple` 的选择题。
  - 开始答题、提交正确答案、幂等重放均成功。
  - 提交错误拼写 `appl` 返回 `MISSING_LETTERS` 和完成度 0.8。
  - 两道题提交后下一题返回 409 `QUESTION_NOT_AVAILABLE`。
  - 题目详情不包含正确答案。
  - 提交后查询到一条 `ANSWER_SUBMITTED` 事件。
  - 退出单元后未提交的答题记录变为 `ABANDONED`，`evidenceEligible` 为 false。
  - 服务端计算答题耗时，客户端 12000ms 的请求实际保存为服务端耗时。

## 暂未实现与已知限制

以下为阶段六时仍未实现的内容；5 分钟规则已在阶段七补充，算法接口已在阶段八补充，第一版记忆算法已在阶段九补充，复习模块已在阶段十补充。

- 只实现了选择题和拼写题两种题型；其余题型只有枚举扩展点，没有 handler。
- `answer_option` 独立选项表未使用，选项保存在 `question_content`。
- `cancelQuestion` 只有服务方法，没有 REST 接口；正常退出、重启、完成单元会通过服务方法放弃未提交记录。
- 答题提交不会自动完成当前单词；仍由 `POST /learning/sessions/{id}/complete-word` 完成单词。
- 第一版记忆算法已在阶段九完成；复习计划生成已在阶段十完成。
- 前端答题页面尚未接入，按设计书留到阶段十一。
- 本地用户仍无登录鉴权。

## 下一步

阶段七“退出和恢复”、阶段八“算法接口”、阶段九“第一版记忆算法”、阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段七记录](phase-7-exit-and-recovery.md)、[阶段八记录](phase-8-algorithm-interface.md)、[阶段九记录](phase-9-first-memory-algorithm.md)、[阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。阶段六的答题记录、事件和 `evidence_eligible` 已为恢复、算法、复习和前端阶段提供数据。
