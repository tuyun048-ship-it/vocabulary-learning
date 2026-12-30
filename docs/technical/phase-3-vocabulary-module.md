# 阶段三：词库模块

- 日期：2026-12-25
- 目标：能加载单词和词义
- 状态：已完成读取接口、种子词库和集成测试

## 实现范围

### 接口

按技术实施设计书 7.3 实现以下接口，统一前缀 `/api/v1`：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/words` | 单词列表，支持关键字、频级、难度和分页 |
| GET | `/words/{id}` | 单词详情 |
| GET | `/words/{id}/senses` | 词义列表 |
| GET | `/words/{id}/examples` | 例句列表 |
| GET | `/words/{id}/pronunciation` | 发音列表，可选 `accent` 过滤 |
| GET | `/words/{id}/image` | 图片列表 |

统一响应结构为 `code`、`message`、`data`、`traceId`；错误响应使用设计书 8.3 的错误码，例如 `WORD_NOT_FOUND`、`COMMON_INVALID_PARAM`。每个响应都带 `X-Trace-Id` 响应头。

单词列表支持：

- `page`：从 0 开始，默认 0。
- `size`：1 到 100，默认 20。
- `keyword`：按拼写模糊匹配。
- `frequencyLevel`：频级精确匹配。
- `difficultyLevel`：1 到 10。

### 代码结构

- `com.vocab.vocabulary.controller.WordController`
- `com.vocab.vocabulary.application.VocabularyService`
- `com.vocab.vocabulary.domain`：`Word`、`WordSense`、`WordForm`、`ExampleSentence`、`WordImage`、`Pronunciation`
- `com.vocab.vocabulary.infrastructure`：6 个 Spring Data JPA 仓储
- `com.vocab.vocabulary.dto`：列表、详情、词义、例句、发音、图片、词形响应
- `com.vocab.common`：`ApiResponse`、`PageResponse`、`ErrorCode`、`BusinessException`、`GlobalExceptionHandler`、`TraceIdFilter`

接口只调用 Application Service，不直接访问 Repository。服务为只读事务。

### 数据库

- 新增 `V5__seed_initial_vocabulary.sql`。
- 预置数据：20 个单词、26 条词义、25 条例句、10 条词形。
- 表结构不变，仍为 22 张业务表。
- JPA 继续使用 `ddl-auto: validate`；`CHAR(36)`、`TEXT`、`TINYINT` 列通过显式 JDBC 类型映射与现有表结构匹配。

## 验证结果

- `.\mvnw.cmd -B test`：6 个测试全部通过（1 个上下文测试 + 5 个词库接口测试）。
- 测试库从空库执行 V1-V5，Flyway 迁移成功。
- 手动验证：
  - 单词列表返回 `apple` 及其主词义“苹果”。
  - `book` 详情返回 2 条词义、2 条例句和词形 `books`。
  - 不存在的单词返回 404、错误码 `WORD_NOT_FOUND` 和 traceId。
  - `size=101` 返回 400、错误码 `COMMON_INVALID_PARAM`。
  - 未知路径返回 404、错误码 `COMMON_RESOURCE_NOT_FOUND`。
- 开发库 `vocabulary_learning` 已应用 V5，当前有 20 个单词。

## 暂未实现

- 设计书 6.1 中的 `createWord`、`updateWord`、`addWordSense`、`addExampleSentence` 尚未实现；7.3 只定义了读取接口，写接口和导入流程留待词库管理/导入阶段确认。
- 发音与图片表已支持读取，但 V5 未预置音频和图片资源；接口对种子单词返回空列表。
- 系统初始化接口（`/system/bootstrap`、`/system/initialize`）未实现；阶段四已通过 V6 预置本地用户，算法版本等初始化数据仍未预置。
- 前端尚未展示词库，按设计书 14.2 留到阶段十一前后端整合。
- `keyword` 当前只匹配拼写，不匹配中文词义。

## 下一步

阶段四“学习单元模块”、阶段五“学习事件模块”、阶段六“题目模块”、阶段七“退出和恢复”、阶段八“算法接口”、阶段九“第一版记忆算法”、阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段四记录](phase-4-learning-session-module.md)、[阶段五记录](phase-5-learning-event-module.md)、[阶段六记录](phase-6-question-module.md)、[阶段七记录](phase-7-exit-and-recovery.md)、[阶段八记录](phase-8-algorithm-interface.md)、[阶段九记录](phase-9-first-memory-algorithm.md)、[阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)。设计书阶段一至阶段十二全部完成。阶段三的只读 API 已为后续学习流程提供词库数据。
