# 题目与答题 API

基础路径：`/api/v1`

当前使用预置本地用户，响应结构与词库接口一致。时间字段为 UTC 的 ISO-8601 Instant。

## 获取下一题

```http
GET /api/v1/questions/next
GET /api/v1/questions/next?sessionId={sessionId}
```

`sessionId` 可选；不传时使用当前用户未完成的学习单元。只返回当前单元、当前单词的题目，且不返回正确答案。如果单元处于 `EXITED`/`PAUSED` 且未超过 5 分钟，会自动恢复原进度；超过 5 分钟会先按 5 分钟规则重启。

示例响应中的题目内容：

```json
{
  "id": "00000000-0000-4000-8000-000000004001",
  "wordId": "00000000-0000-4000-8000-000000000001",
  "senseId": "00000000-0000-4000-8000-000000001001",
  "questionType": "MULTIPLE_CHOICE",
  "targetAbility": "WORD_RECALL",
  "difficultyLevel": 1,
  "questionContent": {
    "direction": "ZH_TO_EN",
    "prompt": "选择与“苹果”对应的英文单词",
    "meaningZh": "苹果",
    "options": ["apple", "book", "water", "school"]
  },
  "contentVersion": 1,
  "status": "ACTIVE"
}
```

当前单词的题目全部提交后返回 409，错误码 `QUESTION_NOT_AVAILABLE`；此时可以调用学习单元的 `complete-word`。

## 题目详情

```http
GET /api/v1/questions/{id}
```

只返回题目内容，不返回正确答案。题目不存在返回 404 `QUESTION_NOT_FOUND`。

## 开始答题

```http
POST /api/v1/questions/{id}/start
Content-Type: application/json

{
  "sessionId": "...",
  "sessionRunId": "...",
  "retry": false
}
```

`retry` 可选，缺省按 false 处理。只有最新答题记录为错误时才可重试；首次学习最多重试 2 次，复习最多重试 1 次，回炉阶段可一直重试到做对。重试记录 `evidenceEligible=false`，不参与记忆算法证据；达到上限后再次请求返回 409 `QUESTION_ALREADY_SUBMITTED`。首次学习/复习阶段需要显式 `retry=true`；回炉阶段可自动重新开始错误题。

成功返回：

```json
{
  "attemptId": "...",
  "sessionId": "...",
  "sessionRunId": "...",
  "questionId": "...",
  "status": "IN_PROGRESS",
  "startedAt": "2026-12-25T16:24:07.815Z",
  "question": {
    "id": "...",
    "questionType": "MULTIPLE_CHOICE",
    "questionContent": {}
  }
}
```

同一题重复开始会返回同一个 `IN_PROGRESS` 记录；已经提交且未请求即时重试的题返回 409 `QUESTION_ALREADY_SUBMITTED`。单元处于 `EXITED`/`PAUSED` 且未超过 5 分钟时返回 `LEARN_SESSION_INVALID_STATE`，需要先恢复；超过 5 分钟会先触发重启并返回 `LEARN_SESSION_RESTART_REQUIRED`。

## 提交答案

```http
POST /api/v1/questions/{id}/submit
Content-Type: application/json

{
  "sessionId": "...",
  "sessionRunId": "...",
  "answer": {
    "selectedOption": "apple"
  },
  "activeDurationMs": 12000,
  "idempotencyKey": "answer-20261226-001"
}
```

答案格式：

- 选项类：`{"selectedOption": "apple"}`
- 文本类：`{"answer": "apple"}`
- 配对类：`{"matches": {"苹果": "apple", "书": "book"}}`
- 多空语法类：`{"answers": ["came", "comes", "learn"]}`
- 排序/词块类：`{"orderedBlocks": ["Please", "speak", "slowly."]}`

`activeDurationMs` 是客户端声明值，服务端会重新按答题记录的开始时间到提交时间计算实际耗时，并以服务端耗时为准。客户端值只进入 `ANSWER_SUBMITTED` 事件数据。

`idempotencyKey` 必填。重复提交相同幂等键返回原答题记录。单元处于 `EXITED`/`PAUSED` 且未超过 5 分钟时返回 `LEARN_SESSION_INVALID_STATE`，需要先恢复；超过 5 分钟会先触发重启并返回 `LEARN_SESSION_RESTART_REQUIRED`。

成功响应包含：

- `answerContent`、`correctAnswer` 快照
- `isCorrect`、`errorType`、`completionRate`
- `activeDurationMs`
- `status`、`evidenceEligible`、`retryAvailable`
  - 首次作答：`evidenceEligible=true`。
  - 即时重试：`evidenceEligible=false`，不参与算法证据。
  - `retryAvailable=true` 表示当前错误题仍可继续重试；达到首次学习 2 次/复习 1 次上限后为 false。
- `startedAt`、`submittedAt`、`createdAt`

## 答题结果

```http
GET /api/v1/attempts/{id}
```

返回单条答题记录。提交前不返回正确答案；提交后返回正确答案快照。

## 答题历史

```http
GET /api/v1/attempts
```

查询参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `sessionId` | string | 学习单元 ID |
| `questionId` | string | 题目 ID |
| `wordId` | string | 单词 ID |
| `status` | string | `IN_PROGRESS`、`SUBMITTED`、`ABANDONED`、`VOID` |
| `page` | integer | 页码，默认 0 |
| `size` | integer | 每页数量，1-100，默认 20 |

不传 `sessionId` 时返回当前用户所有学习单元的答题记录。默认按创建时间倒序。

## 错误码

| 错误码 | HTTP | 说明 |
| --- | --- | --- |
| `QUESTION_NOT_FOUND` | 404 | 题目不存在 |
| `QUESTION_INVALID` | 422 | 题目配置错误 |
| `QUESTION_ALREADY_SUBMITTED` | 409 | 已经提交答案 |
| `QUESTION_ATTEMPT_NOT_FOUND` | 404 | 答题记录不存在 |
| `QUESTION_ANSWER_INVALID` | 422 | 答案格式错误 |
| `QUESTION_NOT_AVAILABLE` | 409 | 当前题目不可作答、未开始或题目已全部提交 |
| `LEARN_SESSION_INVALID_STATE` | 409 | 学习单元状态不允许答题，需要先恢复 |
| `LEARN_SESSION_RESTART_REQUIRED` | 409 | 学习单元已因超时或运行实例变化而重启，需要重新获取当前单元 |
| `COMMON_DUPLICATE_REQUEST` | 409 | 幂等键已用于其他请求 |

## 说明

- 当前活跃题型为 12 种：`WORD_MATCHING`、`WORD_MATCHING_LISTENING`、`MULTIPLE_CHOICE`、`MEANING_CHOICE`、`FILL_BLANK`、`CONTEXT_FILL`、`GRAMMAR`、`DIALOGUE_COMPLETION`、`SENTENCE_TRANSLATION`、`WORD_BLOCK_ORDERING`、`LISTENING`、`SENTENCE_INPUT`。历史 `SPELLING` 题保留但已停用。
- 当前基础题固定为 `FILL_BLANK + MULTIPLE_CHOICE`；其余 10 种作为 3 词关系缓冲掉落题使用。
- 一个词的基础题完成后，3 词关系缓冲满员会掉落综合题；掉落的答对移出当前词、答错保留当前词。
- 单元进入 `REMEDIAL` 后，`getNext` 只返回当前单词最新仍答错的题。
- 答题提交不会自动完成当前单词，仍需调用学习单元的 `complete-word`；前端会自动调用这些接口。
- 退出、重新开始、完成单元和 5 分钟超时重启会把未提交的答题记录标记为 `ABANDONED`。
- 答题成功会写入 `ANSWER_SUBMITTED` 学习事件。
- 5 分钟规则由服务端 `learning_session.last_active_at` 判断；答题请求引用旧运行实例时返回 `LEARN_SESSION_RESTART_REQUIRED`。
