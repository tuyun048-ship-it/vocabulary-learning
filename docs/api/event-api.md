# 学习事件 API

基础路径：`/api/v1/events`

所有接口使用预置本地用户。时间字段为 UTC 的 ISO-8601 Instant（以 `Z` 结尾）。

## 上报事件

```http
POST /api/v1/events
Content-Type: application/json

{
  "eventType": "AUDIO_PLAY",
  "sessionId": "...",
  "sessionRunId": "...",
  "wordId": "...",
  "eventData": {
    "accent": "UK",
    "playCount": 1
  }
}
```

请求字段：

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| `eventType` | 是 | 事件类型枚举 |
| `wordId` | 单词事件必填 | 单词 ID |
| `sessionId` | 会话事件必填 | 学习单元 ID |
| `sessionRunId` | 否 | 运行实例 ID，提供时必须同时提供 `sessionId` |
| `eventData` | 否 | JSON 对象，原样保存到 `event_data` |

支持的事件类型：

`WORD_VIEW`、`AUDIO_PLAY`、`IMAGE_VIEW`、`HINT_VIEW`、`WORD_RETURN`、`SESSION_EXIT`、`SESSION_RESTART`、`SESSION_COMPLETE`、`ANSWER_SUBMITTED`。

`occurredAt` 由服务端生成，不能由客户端指定；如需记录客户端时间，可放入 `eventData`。

成功响应：

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "id": "...",
    "userId": "...",
    "sessionId": null,
    "sessionRunId": null,
    "wordId": "00000000-0000-4000-8000-000000000001",
    "eventType": "WORD_VIEW",
    "occurredAt": "2026-12-25T16:07:42.126Z",
    "eventData": {
      "source": "word_detail"
    },
    "validity": "VALID",
    "createdAt": "2026-12-25T16:07:42.126Z"
  },
  "traceId": "..."
}
```

## 查询事件

```http
GET /api/v1/events
```

查询参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `sessionId` | string | 学习单元 ID |
| `sessionRunId` | string | 运行实例 ID |
| `wordId` | string | 单词 ID |
| `eventType` | string | 事件类型 |
| `page` | integer | 页码，从 0 开始，默认 0 |
| `size` | integer | 每页数量，1-100，默认 20 |

示例：

```http
GET /api/v1/events?wordId=00000000-0000-4000-8000-000000000001&eventType=WORD_VIEW&page=0&size=20
```

返回统一分页结构：`content`、`page`、`size`、`totalElements`、`totalPages`。默认按 `occurredAt` 降序。

## 事件详情

```http
GET /api/v1/events/{id}
```

不存在或不属于当前用户时返回 404，错误码 `COMMON_RESOURCE_NOT_FOUND`。

## 自动事件

以下操作由服务端自动写入事件：

- 退出单元：`SESSION_EXIT`
- 重新开始单元：`SESSION_RESTART`
- 完成单元：`SESSION_COMPLETE`
- 提交答案：`ANSWER_SUBMITTED`（阶段六由答题模块写入）
- 超过 5 分钟无活动自动重启：`SESSION_RESTART`，事件数据的 `reason` 为 `INACTIVITY_TIMEOUT`

重复的幂等请求不会重复写入自动事件。

## 错误码

| 错误码 | HTTP | 说明 |
| --- | --- | --- |
| `COMMON_INVALID_PARAM` | 400 | 参数不合法、缺少必要引用、事件类型不合法 |
| `WORD_NOT_FOUND` | 404 | 单词不存在 |
| `LEARN_SESSION_NOT_FOUND` | 404 | 学习单元不存在 |
| `LEARN_SESSION_INVALID_STATE` | 409 | 运行实例不存在等状态问题 |
| `COMMON_RESOURCE_NOT_FOUND` | 404 | 学习事件不存在 |

## 说明

- 事件只新增，不提供修改和删除接口。
- `POST /events` 当前没有幂等键；客户端重试可能产生重复事件。
- `eventData` 必须是 JSON 对象。
