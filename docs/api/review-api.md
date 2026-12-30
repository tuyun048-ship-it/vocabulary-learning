# 复习 API

基础路径：`/api/v1`

当前使用预置本地用户。响应结构与词库接口一致；时间字段为 UTC 的 ISO-8601 Instant。

## 获取当前复习计划

```http
GET /api/v1/reviews/current
```

返回当前 `ACTIVE` 计划。没有当前计划时返回 404 `REVIEW_PLAN_NOT_FOUND`。

计划字段：

- `id`、`userId`
- `algorithmVersionId`、`algorithmName`、`algorithmVersion`
- `planType`：`FIRST_LEARNING` 或 `REVIEW`
- `status`：`ACTIVE`、`SUPERSEDED`、`CANCELLED`
- `generatedAt`、`createdAt`
- `planData`：`taskLimit`、`candidateCount`、`selectedCount`、`targetRetention` 等
- `taskCount`、`pendingTaskCount`、`completedTaskCount`
- `nextScheduledAt`：尚未完成任务中最早的计划时间

## 复习计划详情

```http
GET /api/v1/reviews/{id}
```

返回指定计划详情。计划不存在或不属于当前用户时返回 404 `REVIEW_PLAN_NOT_FOUND`。

## 复习任务列表

```http
GET /api/v1/reviews/{id}/tasks
```

返回该计划全部任务，按 `priority` 降序、`scheduledAt` 升序。任务字段：

- `id`、`planId`
- `userWordId`、`wordId`、`wordSpelling`
- `abilityType`
- `scheduledAt`：计划复习时间
- `priority`：0–1，保留 4 位小数
- `status`：`PENDING`、`COMPLETED`
- `createdAt`

## 完成复习任务

```http
POST /api/v1/reviews/tasks/{id}/complete
Content-Type: application/json

{"idempotencyKey": "review-task-20261226-001"}
```

请求体包含 `idempotencyKey`，必填：

- 相同幂等键重放返回已完成的任务。
- 不同幂等键重复完成同一任务返回 409 `REVIEW_TASK_ALREADY_COMPLETED`。
- 任务不存在或不属于当前用户返回 404 `REVIEW_TASK_NOT_FOUND`。
- 任务完成不会自动更新算法结果、记忆状态或复习计划状态。

响应示例：

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "id": "复习任务 ID",
    "planId": "计划 ID",
    "userWordId": "用户单词 ID",
    "wordId": "单词 ID",
    "wordSpelling": "apple",
    "abilityType": "WORD_RECALL",
    "scheduledAt": "2026-12-28T02:00:00.000Z",
    "priority": 0.0620,
    "status": "COMPLETED",
    "createdAt": "2026-12-26T14:00:00.000Z"
  },
  "traceId": "..."
}
```

## 重新生成复习计划

```http
POST /api/v1/reviews/rebuild
```

无请求体。按当前启用的算法版本和当前记忆状态生成新计划：

- 旧 `ACTIVE` 计划标记为 `SUPERSEDED`。
- 旧计划任务不删除。
- 新计划为 `ACTIVE`。
- 新计划保留当前计划类型；没有当前计划时使用 `REVIEW`。
- 每个计划最多选择 20 个任务。

## 生成规则

单元完成后，服务端在算法重算成功后自动生成下一版计划：

- 首次学习单元完成生成 `FIRST_LEARNING` 计划。
- 复习单元完成生成 `REVIEW` 计划。
- 算法计算失败时不生成计划，完成单元不受影响。
- 计划只使用当前算法版本、`confidence > 0` 的记忆状态。
- 计划时间为达到目标保持率的时间，目标保持率默认 0.9。
- 优先级优先使用算法结果的 `reviewPriority`，否则按半衰期和置信度回退计算。

## 错误码

| 错误码 | HTTP | 说明 |
| --- | --- | --- |
| `REVIEW_PLAN_NOT_FOUND` | 404 | 复习计划不存在或不属于当前用户 |
| `REVIEW_TASK_NOT_FOUND` | 404 | 复习任务不存在或不属于当前用户 |
| `REVIEW_TASK_ALREADY_COMPLETED` | 409 | 复习任务已完成 |
| `REVIEW_PLAN_GENERATION_FAILED` | 500 | 复习计划生成失败 |
| `COMMON_DUPLICATE_REQUEST` | 409 | 幂等键已用于其他请求 |
| `COMMON_INVALID_PARAM` | 400 | 参数不合法 |

## 说明

- 当前每个计划固定最多 20 个任务，尚未接入用户设置。
- 旧计划未完成任务保留为 `PENDING`，计划仍保留历史记录。
- 复习单元创建与具体复习任务尚未绑定。
- 任务完成不写入新的学习事件类型，完成时间记录在幂等记录中。
- 计划生成失败不会删除旧计划或旧任务。
- 没有后台到期扫描；`scheduledAt` 目前用于计划展示和后续前端筛选。
- `cancelReviewPlan` 只有服务方法，7.8 未定义取消 API。
