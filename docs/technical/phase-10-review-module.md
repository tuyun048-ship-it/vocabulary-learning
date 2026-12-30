# 阶段十：复习模块

- 日期：2026-12-26
- 目标：能生成复习任务
- 状态：已完成复习计划、复习任务、自动生成、重建和幂等任务完成

## 数据库

阶段十直接使用 V4 已创建的 `review_plan` 和 `review_task`：

- `review_plan`：当前/历史复习计划，记录算法版本、计划类型、状态和计划摘要。
- `review_task`：单词某一能力维度的复习任务，记录计划时间、优先级和完成状态。
- 没有新增表，业务表仍为 22 张。
- 没有新增 Flyway 迁移，当前版本仍为 v9。

## 复习计划生成

生成触发链：

1. `completeSession` 完成单元并发布 `SessionCompletedEvent`。
2. 事务提交后，`SessionCompletedAlgorithmListener` 先执行当前算法的全量重算。
3. 算法计算成功后，同一个监听器调用 `ReviewService.generatePlanForSession`。
4. 复习计划在 `REQUIRES_NEW` 新事务中生成；计划生成失败不会影响已完成单元和算法结果。

计划类型：

| 完成单元类型 | `plan_type` |
| --- | --- |
| 首次学习单元 | `FIRST_LEARNING` |
| 复习单元 | `REVIEW` |

`POST /reviews/rebuild` 重建时保留当前计划类型；没有当前计划时使用 `REVIEW`。

### 从记忆状态选择任务

计划只使用当前 `ACTIVE` 算法版本的 `memory_state`：

- 读取当前用户 `user_word` 对应的记忆状态。
- 只使用当前结果 `confidence > 0` 的能力维度。
- 没有有效答题证据的能力不生成复习任务。
- 任务按 `priority` 降序、`scheduled_at` 升序、能力类型和用户单词排序。
- 第一版每个计划最多选择 20 个任务；任务上限固定，尚未接入用户设置。

### 计划时间

计划时间使用当前算法版本的 `targetRetention`（没有该参数时默认 `0.9`）：

```text
如果 predictedRetention <= targetRetention：立即到期
否则 timeToTarget = halfLife * log2(predictedRetention / targetRetention)
scheduledAt = calculatedAt + timeToTarget
```

`halfLife` 单位为小时，`scheduledAt` 保存为 UTC 时间。

### 任务优先级

- 如果算法结果的 `result_data.reviewPriority` 存在，直接使用该值。
- 否则使用回退公式：`confidence * exp(-timeToTarget / 24)`。
- 优先级统一限制在 0–1，并保存为 `DECIMAL(10,4)`。

### 计划替换

生成新计划时：

- 当前用户原有的 `ACTIVE` 计划全部标记为 `SUPERSEDED`。
- 旧计划不删除。
- 旧计划的任务不删除，已完成任务保留历史记录。
- 新计划状态为 `ACTIVE`。
- 如果当前没有任何可用记忆状态，仍会生成一个 0 任务的 `ACTIVE` 计划。
- 计划生成失败时事务回滚，原 `ACTIVE` 计划继续有效。

计划摘要保存在 `review_plan.plan_data`，包含：

- `algorithmName`、`algorithmVersion`
- `planType`
- `taskLimit`、`candidateCount`、`selectedCount`
- `targetRetention`、`priorityHorizonHours`
- `generatedAt`

## API

按设计书 7.8 实现：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/reviews/current` | 当前复习计划 |
| GET | `/api/v1/reviews/{id}` | 复习计划详情 |
| GET | `/api/v1/reviews/{id}/tasks` | 复习任务 |
| POST | `/api/v1/reviews/tasks/{id}/complete` | 完成复习任务 |
| POST | `/api/v1/reviews/rebuild` | 重新生成复习计划 |

任务完成接口使用 `idempotencyKey`：

- 相同幂等键重放返回原任务状态。
- 不同幂等键重复完成同一任务返回 `REVIEW_TASK_ALREADY_COMPLETED`（409）。
- 任务完成只更新 `review_task.status`，不会自动更新算法结果或记忆状态。
- 计划不会因为所有任务完成而自动变更状态；计划仍为 `ACTIVE`，直到下一次生成替换。
- 当前允许完成任务所属计划已 `SUPERSEDED` 的历史任务，任务作为历史记录保留。

`ReviewService` 还实现了 `cancelReviewPlan` 服务方法，但设计书 7.8 没有定义取消 REST 接口，阶段十未暴露该接口。

详细请求和响应见 [复习 API 文档](../api/review-api.md)。

## 代码结构

- `com.vocab.review.domain.ReviewPlan`
- `com.vocab.review.domain.ReviewTask`
- `com.vocab.review.domain.ReviewPlanStatus`
- `com.vocab.review.domain.ReviewPlanType`
- `com.vocab.review.domain.ReviewTaskStatus`
- `com.vocab.review.application.ReviewService`
- `com.vocab.review.controller.ReviewController`
- `SessionCompletedAlgorithmListener`：算法重算成功后生成复习计划
- `SessionCompletedEvent`：增加完成单元类型

## 验证结果

- `.\mvnw.cmd -B test`：42 个测试全部通过。
  - 复习接口测试 5 个。
  - 算法接口测试 4 个。
  - 第一版记忆算法测试 2 个。
  - 学习单元接口测试 9 个。
  - 题目接口测试 9 个。
  - 学习事件接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 阶段十新增测试验证：
  - 首次学习单元完成后自动生成 `FIRST_LEARNING` 计划。
  - 当前计划包含 1 个 `PENDING` 任务，单词为 `apple`，能力为 `WORD_RECALL`，优先级大于 0。
  - 重建计划将旧计划标记为 `SUPERSEDED`，旧任务仍可查询；新计划为 `ACTIVE`。
  - 相同幂等键完成复习任务可重放；不同幂等键返回 `REVIEW_TASK_ALREADY_COMPLETED`。
  - 不存在的计划返回 `REVIEW_PLAN_NOT_FOUND`，不存在的任务返回 `REVIEW_TASK_NOT_FOUND`。
  - 切换到 `baseline` 并重算后重建计划，计划记录 `baseline` 算法版本。
- 开发库无新增迁移，仍为 v9；阶段十业务数据保持在空状态。

## 暂未实现与已知限制

- 每个计划固定最多 20 个任务，尚未接入用户设置的 10–50 范围。
- 复习计划只保留“当前计划/历史计划”语义；任务全部完成后计划仍为 `ACTIVE`。
- 复习单元创建接口尚未与具体复习任务绑定，完成任务不会自动创建或推进复习单元。
- 任务完成没有写入新的 `LearningEvent` 类型，完成时间由 `idempotency_record` 记录。
- 旧计划未完成任务保持 `PENDING`，没有改为 `CANCELLED`。
- 没有后台到期扫描或定时任务；`scheduled_at` 只用于计划和前端展示。
- 计划生成失败没有独立的失败记录表，只记录日志并保留旧计划。
- 取消计划只有服务方法，没有 7.8 API 接口。
- 前端复习页面和登录鉴权尚未接入，按设计书留到阶段十一前后端整合。

## 下一步

阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。
