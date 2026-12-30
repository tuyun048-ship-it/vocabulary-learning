# 学习单元 API

基础路径：`/api/v1/learning`

所有接口使用预置本地用户，响应结构与词库接口一致。响应中的时间字段为 UTC 的 ISO-8601 Instant（以 `Z` 结尾），前端展示时转换到用户本地时区。

## 创建首次学习单元

```http
POST /api/v1/learning/first-session
```

无请求体。存在未完成的当前单元（`ACTIVE`、`PAUSED` 或 `EXITED`）时返回 `LEARN_SESSION_ALREADY_ACTIVE`（409），没有新单词时返回 `COMMON_STATE_CONFLICT`（409）。

## 创建复习单元

```http
POST /api/v1/learning/review-session
```

无请求体。当前按 `user_word.last_seen_at` 选择最多 10 个单词；没有可复习单词时返回 `COMMON_STATE_CONFLICT`（409）。

## 获取当前单元

```http
GET /api/v1/learning/current
```

没有未完成的当前单元时返回 404，错误码 `LEARN_SESSION_NOT_FOUND`。退出或暂停后的单元仍然会被返回，状态可能是 `EXITED` 或 `PAUSED`；如果超过 5 分钟没有活动，读取当前单元时会先按 5 分钟规则重启。

## 单元详情

```http
GET /api/v1/learning/sessions/{id}
```

返回：

- 单元基本信息、类型、状态、`phase`（`BASE`/`REMEDIAL`）、时间
- `totalWords`、`completedWords`、`progressPercent`、`currentSequenceNo`
- `currentRun`：当前运行实例
- `words`：按顺序排列的单元单词及其词库摘要

## 进入错题回炉

```http
POST /api/v1/learning/sessions/{id}/remedial
```

- 仅在基础单词全部完成后调用；如果当前仍是 `BASE`，服务端找出当前运行实例中每道题的最新提交结果，最新仍错误的题所在单词重新打开，`phase` 变为 `REMEDIAL`。
- 已经在 `REMEDIAL` 时调用是幂等的，直接返回当前单元详情。
- 回炉阶段 `getNext` 只返回当前单词最新仍答错的题；全部答对后再完成单词。
- 回炉阶段不限制即时重试次数，直到错题做对。

## 单元进度

```http
GET /api/v1/learning/sessions/{id}/progress
```

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "sessionId": "...",
    "sessionRunId": "...",
    "sessionType": "FIRST_LEARNING",
    "status": "ACTIVE",
    "totalWords": 10,
    "completedWords": 1,
    "progressPercent": 10.0,
    "currentSequenceNo": 2
  },
  "traceId": "..."
}
```

## 当前单词

```http
GET /api/v1/learning/sessions/{id}/current-word
```

返回当前单元单词及其完整词库详情。首次读取会把 `PENDING` 置为 `IN_PROGRESS`，并更新单元 `lastActiveAt`。如果单元处于 `EXITED`/`PAUSED` 且未超过 5 分钟，会自动恢复原进度；超过 5 分钟则先重启单元再返回新运行的第一个单词。

## 完成当前单词

```http
POST /api/v1/learning/sessions/{id}/complete-word
Content-Type: application/json

{"wordId": "00000000-0000-4000-8000-000000000001"}
```

`wordId` 必须是当前未完成单词，否则返回 `LEARN_WORD_NOT_CURRENT`（422）。成功后返回进度。单元处于 `EXITED`/`PAUSED` 时需要先恢复；超过 5 分钟会先触发重启，并返回 `LEARN_SESSION_RESTART_REQUIRED`（409），客户端应重新获取当前单元。

## 完成单元

```http
POST /api/v1/learning/sessions/{id}/complete
Content-Type: application/json

{"idempotencyKey": "complete-20261225-001"}
```

要求所有单词已完成，否则返回 `LEARN_WORD_NOT_COMPLETED`（422）。重复提交相同幂等键返回当前单元详情，不重复变更状态。单元处于 `EXITED`/`PAUSED` 时需要先恢复；超过 5 分钟会先触发重启并返回 `LEARN_SESSION_RESTART_REQUIRED`（409）。

阶段九起，首次完成单元后会在业务事务提交后用当前算法自动重算当前用户全部 `user_word`；算法失败不会回滚已完成单元，也不会删除旧算法结果。阶段十起，算法重算成功后会继续自动生成下一版复习计划，计划生成失败同样不会回滚已完成单元。

## 退出单元

```http
POST /api/v1/learning/sessions/{id}/exit
Content-Type: application/json

{"idempotencyKey": "exit-20261225-001"}
```

将单元标记为 `EXITED`，但当前运行实例保持 `ACTIVE`，单元仍可恢复。退出会放弃未提交的答题记录并写入 `SESSION_EXIT` 事件；`/learning/current` 仍会返回该单元，状态为 `EXITED`。之后可以通过 `resume`、`current-word` 或 `next` 在 5 分钟内恢复原进度；超过 5 分钟则自动重启。

## 暂停与恢复

```http
POST /api/v1/learning/sessions/{id}/pause
```

暂停当前单元，状态变为 `PAUSED`，当前运行实例和进度保留。无请求体。

```http
POST /api/v1/learning/sessions/{id}/resume
```

恢复 `PAUSED` 或 `EXITED` 的单元。5 分钟内保留原运行实例和进度；超过 5 分钟则按 5 分钟规则创建新的运行实例并重置进度。无请求体。

## 5 分钟规则

服务端使用 `learning_session.last_active_at` 判断，不使用浏览器关闭时间：

- 超过 5 分钟：当前运行实例标记为 `INTERRUPTED`，创建新运行实例，单元单词重置，进度归零，写入 `SESSION_RESTART` 事件。
- 5 分钟以内：`EXITED`/`PAUSED` 可以通过 `resume`、`current-word`、`next` 恢复原进度。
- 当前单词、下一题、开始答题、提交答案等学习动作会更新活跃时间；读取当前单元、详情和进度不会刷新活跃时间。
- 如果开始答题或提交答案的请求引用了旧运行实例，而服务端已因超时重启，接口会返回 `LEARN_SESSION_RESTART_REQUIRED`（409），客户端应重新获取当前单元。

## 重新开始单元

```http
POST /api/v1/learning/sessions/{id}/restart
Content-Type: application/json

{
  "idempotencyKey": "restart-20261225-001",
  "reason": "中断超过 5 分钟"
}
```

创建新的 `session_run`，旧运行实例标记为 `INTERRUPTED`，所有单元单词重置为 `PENDING`。`reason` 可选。

## 错误码

| 错误码 | HTTP | 说明 |
| --- | --- | --- |
| `LEARN_SESSION_NOT_FOUND` | 404 | 学习单元不存在 |
| `LEARN_SESSION_ALREADY_FINISHED` | 409 | 单元已完成 |
| `LEARN_SESSION_INVALID_STATE` | 409 | 当前状态不允许操作 |
| `LEARN_SESSION_ALREADY_ACTIVE` | 409 | 已有进行中的单元 |
| `LEARN_SESSION_RESTART_REQUIRED` | 409 | 学习单元已因超时或运行实例变化而重启，需要重新获取当前单元 |
| `LEARN_WORD_NOT_CURRENT` | 422 | 不是当前单词 |
| `LEARN_WORD_NOT_COMPLETED` | 422 | 还有单词未完成 |
| `COMMON_DUPLICATE_REQUEST` | 409 | 幂等键已用于其他请求 |
| `COMMON_STATE_CONFLICT` | 409 | 没有可用单词等状态冲突 |
| `DATA_VERSION_CONFLICT` | 409 | 乐观锁版本冲突 |
