# 词库 API

基础路径：`/api/v1`

## 统一响应

成功：

```json
{
  "code": "00000",
  "message": "success",
  "data": {},
  "traceId": "6f0f0c2e-..."
}
```

失败：

```json
{
  "code": "WORD_NOT_FOUND",
  "message": "单词不存在",
  "data": null,
  "traceId": "6f0f0c2e-..."
}
```

每个响应都带有 `X-Trace-Id` 响应头。当前阶段使用的错误码：

| 错误码 | HTTP | 说明 |
| --- | --- | --- |
| `COMMON_INVALID_PARAM` | 400 | 参数不合法 |
| `COMMON_RESOURCE_NOT_FOUND` | 404 | 路径或资源不存在 |
| `WORD_NOT_FOUND` | 404 | 单词不存在 |
| `COMMON_INTERNAL_ERROR` | 500 | 系统内部错误 |

## 单词列表

```http
GET /api/v1/words
```

查询参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `keyword` | string | 否 | 按单词拼写模糊搜索，最长 100 |
| `frequencyLevel` | string | 否 | 频级，例如 `HIGH`，最长 30 |
| `difficultyLevel` | integer | 否 | 难度，1-10 |
| `page` | integer | 否 | 页码，从 0 开始，默认 0 |
| `size` | integer | 否 | 每页数量，1-100，默认 20 |

示例：

```http
GET /api/v1/words?keyword=app&page=0&size=10
```

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "content": [
      {
        "id": "00000000-0000-4000-8000-000000000001",
        "spelling": "apple",
        "phoneticUk": "/ˈæpl/",
        "phoneticUs": "/ˈæpl/",
        "difficultyLevel": 1,
        "frequencyLevel": "HIGH",
        "primaryMeaningZh": "苹果",
        "primaryPartOfSpeech": "n."
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1
  },
  "traceId": "..."
}
```

## 单词详情

```http
GET /api/v1/words/{id}
```

`data` 包含：

- `id`、`spelling`、`phoneticUk`、`phoneticUs`
- `difficultyLevel`、`frequencyLevel`、`contentVersion`、`status`
- `senses`：词义列表，按 `priority` 升序
- `examples`：例句列表
- `pronunciations`：发音列表
- `images`：图片列表
- `forms`：词形列表

示例单词 ID：`00000000-0000-4000-8000-000000000001`（apple）。

## 子资源

```http
GET /api/v1/words/{id}/senses
GET /api/v1/words/{id}/examples
GET /api/v1/words/{id}/pronunciation
GET /api/v1/words/{id}/image
```

`pronunciation` 支持可选查询参数 `accent`，例如 `?accent=UK`。当前种子数据未包含音频和图片，相关接口返回空数组。

## 错误示例

```http
GET /api/v1/words/00000000-0000-4000-8000-999999999999
```

```json
{
  "code": "WORD_NOT_FOUND",
  "message": "单词不存在",
  "data": null,
  "traceId": "..."
}
```

HTTP 状态码为 404。
