# 用户设置 API

统一前缀 `/api/v1`，响应结构为 `code`、`message`、`data`、`traceId`。

使用预置本地用户；设置保存在 `user_setting` 表。

## 获取设置

```http
GET /api/v1/settings
```

成功响应：

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "learningWordLimit": 10,
    "reviewWordLimit": 10,
    "reviewTaskLimit": 20,
    "minWordLimit": 10,
    "maxWordLimit": 50
  },
  "traceId": "..."
}
```

没有用户设置行时返回默认值：

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `learningWordLimit` | 10 | 每次首次学习单词数 |
| `reviewWordLimit` | 10 | 每次复习单元单词数 |
| `reviewTaskLimit` | 20 | 每次复习计划任务数 |
| `minWordLimit` | 10 | 前端可设置下限 |
| `maxWordLimit` | 50 | 前端可设置上限 |

## 修改设置

```http
PUT /api/v1/settings
Content-Type: application/json

{
  "learningWordLimit": 12,
  "reviewWordLimit": 12,
  "reviewTaskLimit": 24
}
```

规则：

- 三个字段都必填。
- 取值范围为 10–50。
- 缺少字段、空值、小于 10 或大于 50 返回 HTTP 400。
- 修改对下一次新建的首次学习单元、复习单元或复习计划生效；当前已创建的学习单元和复习计划不变。

成功返回更新后的完整设置对象。

## 生效范围

- `learningWordLimit`：`POST /learning/first-session` 选择新单词的数量上限。
- `reviewWordLimit`：`POST /learning/review-session` 选择复习单词的数量上限。
- `reviewTaskLimit`：复习计划生成时的任务数量上限，同时写入 `planData.taskLimit`。

当前算法没有改变；目标保持率和 5 分钟规则不在此 API 中设置。
