# 算法 API

基础路径：`/api/v1`

当前使用预置本地用户。响应结构与词库接口一致；时间字段为 UTC 的 ISO-8601 Instant。

## 算法版本列表

```http
GET /api/v1/algorithms
```

返回所有算法版本，按创建时间升序。字段：

- `id`、`algorithmName`、`version`
- `parameters`：算法参数
- `status`：`ACTIVE`、`INACTIVE`、`DEPRECATED`
- `description`
- `createdAt`
- `current`：是否为当前算法

## 当前算法

```http
GET /api/v1/algorithms/current
```

返回当前 `ACTIVE` 算法。没有启用中的算法时返回 404 `ALGORITHM_NOT_FOUND`。

## 切换算法

```http
POST /api/v1/algorithms/{id}/activate
```

无请求体。将其他 `ACTIVE` 版本改为 `INACTIVE`，目标版本设为 `ACTIVE`。切换不删除任何历史算法结果。目标版本不存在返回 404 `ALGORITHM_NOT_FOUND`；目标算法无法创建返回 409 `ALGORITHM_SWITCH_FAILED`。

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "id": "00000000-0000-4000-8000-000000008002",
    "algorithmName": "conservative",
    "version": "1.0.0",
    "status": "ACTIVE",
    "current": true
  },
  "traceId": "..."
}
```

## 重新计算

```http
POST /api/v1/algorithms/recalculate
Content-Type: application/json

{
  "algorithmVersionId": "00000000-0000-4000-8000-000000008001",
  "userWordId": "用户单词 ID"
}
```

请求体和两个字段都可选：

- 不传 `algorithmVersionId`：使用当前算法。
- 传 `algorithmVersionId`：计算指定版本，可以是未激活版本，便于对比。
- 不传 `userWordId`：重算当前用户全部 `user_word`。
- 传 `userWordId`：只重算一个用户单词。

每次重算计算 7 种 `TargetAbility`，为每个能力插入新的 `algorithm_result`，并更新 `memory_state` 的当前结果。重复调用会生成新的结果记录，历史记录保留。

阶段九起，单元完成时也会自动触发一次当前算法的全量重算，不需要客户端调用本接口。自动计算在单元事务提交后的独立事务中执行；计算失败不会回滚已完成单元，旧结果保留。阶段十起，算法重算成功后会自动生成下一版复习计划。

响应：

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "algorithmVersionId": "00000000-0000-4000-8000-000000008001",
    "algorithmName": "baseline",
    "version": "1.0.0",
    "algorithmActive": true,
    "userWordCount": 10,
    "abilityCount": 7,
    "resultCount": 70,
    "calculatedAt": "2026-12-26T02:00:00.000Z"
  },
  "traceId": "..."
}
```

## 第一版自适应记忆算法

阶段九新增 `adaptive` 版本 `1.0.0`，V9 迁移后为当前算法。它使用：

```text
R = 2^(-Δ/H)
```

- 首次有效答题：根据完成度 `completionRate` 和速度因子估算初始半衰期。
- 后续有效答题：根据观察质量与预测保持率的差异调整半衰期。
- 最终输出预测保持率、半衰期、置信度和 `reviewPriority`。
- 只使用当前能力维度、`SUBMITTED` 且 `evidence_eligible = true` 的答题证据。
- `halfLife` 单位为小时，`targetRetention` 默认 0.9。

`reviewPriority` 和 `timeToTargetHours` 等诊断字段保存在 `resultData` 中；阶段十复习模块将使用这些数据生成复习任务。详细公式见 [阶段九记录](../technical/phase-9-first-memory-algorithm.md)。

## 查询算法结果

```http
GET /api/v1/algorithms/results
```

查询参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `algorithmVersionId` | string | 算法版本 ID，可选；不传时返回全部版本 |
| `userWordId` | string | 用户单词 ID，可选 |
| `abilityType` | string | 能力类型，可选 |
| `page` | integer | 页码，默认 0 |
| `size` | integer | 每页数量，1-100，默认 20 |

结果按 `calculatedAt` 倒序。每条结果字段：

- `id`、`userWordId`、`wordId`、`wordSpelling`
- `algorithmVersionId`、`algorithmName`、`version`
- `algorithmVersionStatus`、`algorithmActive`
- `abilityType`
- `predictedRetention`、`halfLife`、`confidence`
- `calculatedAt`、`inputEventCursor`、`resultData`
- `current`：是否是当前 `memory_state.current_result_id` 指向的结果
- `lastTestedAt`：当前结果时返回最近一次有效测试时间
- `resultData`：第一版自适应算法包含 `eligibleAttemptCount`、`correctAttemptCount`、`initialHalfLifeHours`、`halfLifeHours`、`timeToTargetHours`、`reviewPriority` 等诊断字段

## 对比算法

```http
GET /api/v1/algorithms/compare?versionA={id}&versionB={id}
```

`versionA`、`versionB` 必填，值为算法版本 ID；`abilityType` 可选。

响应按 `(userWordId, abilityType)` 对齐两个版本的当前记忆状态。某一侧没有结果时对应 `resultA`/`resultB` 为 `null`；差值方向为 A − B。

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "versionA": {
      "id": "...",
      "algorithmName": "baseline",
      "version": "1.0.0",
      "current": false
    },
    "versionB": {
      "id": "...",
      "algorithmName": "conservative",
      "version": "1.0.0",
      "current": true
    },
    "totalItems": 10,
    "items": [
      {
        "userWordId": "...",
        "wordId": "...",
        "wordSpelling": "apple",
        "abilityType": "WORD_RECALL",
        "resultA": {
          "predictedRetention": 0.999999,
          "halfLife": 36.0000,
          "confidence": 0.200000,
          "current": true
        },
        "resultB": {
          "predictedRetention": 0.999999,
          "halfLife": 18.0000,
          "confidence": 0.100000,
          "current": true
        },
        "predictedRetentionDelta": 0.000000,
        "halfLifeDelta": 18.0000,
        "confidenceDelta": 0.100000
      }
    ]
  },
  "traceId": "..."
}
```

示例中 `resultA`/`resultB` 只展示关键字段，实际响应包含完整结果字段。

## 错误码

| 错误码 | HTTP | 说明 |
| --- | --- | --- |
| `ALGORITHM_NOT_FOUND` | 404 | 算法版本不存在，或当前没有启用算法 |
| `ALGORITHM_VERSION_INVALID` | 422 | 算法实现未注册或参数不合法 |
| `ALGORITHM_CALCULATION_FAILED` | 500 | 算法计算失败 |
| `ALGORITHM_SWITCH_FAILED` | 409 | 算法切换失败 |
| `ALGORITHM_RESULT_NOT_FOUND` | 404 | 算法结果不存在（预留） |
| `COMMON_INVALID_PARAM` | 400 | 参数不合法 |
| `COMMON_RESOURCE_NOT_FOUND` | 404 | 用户单词等资源不存在 |

## 说明

- 当前 `adaptive` 是阶段九第一版自适应记忆算法，`baseline`、`conservative` 是阶段八接口验证基线；三个版本和各自结果都保留。
- 阶段九起，单元完成会自动触发当前算法对当前用户全部 `user_word` 的重算；`/algorithms/recalculate` 仍可用于手动重算指定版本。
- 切换算法不会删除旧版本结果；重新计算会生成新的 `algorithm_result` 并移动 `memory_state` 当前指针。
- 自动计算和手动计算都在独立事务中执行，失败时回滚本次算法结果，旧结果保留；目前没有持久化的失败记录表。
