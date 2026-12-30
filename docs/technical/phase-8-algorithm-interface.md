# 阶段八：算法接口

- 日期：2026-12-26
- 目标：能替换算法实现
- 状态：已完成算法接口、版本管理、算法切换、重算、结果查询和版本对比

## 实现内容

### 算法接口

按设计书 6.5 建立独立于业务控制的算法接口：

```java
public interface MemoryAlgorithm {
    String getAlgorithmName();
    String getVersion();
    MemoryResult calculate(MemoryInput input);
}
```

输入输出模型：

- `MemoryInput`：`userWordId`、答题证据、学习事件证据、`abilityType`、`calculationTime`
- `AttemptEvidence`：答题记录不可变快照，包含是否有效证据、是否正确、目标能力、提交时间、耗时、错误类型
- `LearningEventEvidence`：学习事件不可变快照
- `MemoryResult`：`predictedRetention`、`halfLife`、`confidence`、`details`

算法实现只读取证据快照，不依赖 Controller，也不会修改原始 `question_attempt` 或 `learning_event`。

### 可替换实现

`MemoryAlgorithmFactory` 按 `algorithm_name` 注册实现，`MemoryAlgorithmRegistry` 在计算时根据数据库中的 `algorithm_version` 创建算法：

| 算法名 | 版本 | 阶段八时状态 | 说明 |
| --- | --- | --- | --- |
| `baseline` | `1.0.0` | `ACTIVE` | 简单正确率与时间衰减 |
| `conservative` | `1.0.0` | `INACTIVE` | 只使用最近若干次有效答题，半衰期和置信度更保守 |

两个实现都是阶段八的接口验证基线，**不是阶段九的正式记忆算法**。

阶段九新增 V9 后，当前算法为 `adaptive`，`baseline` 和 `conservative` 均保留为 `INACTIVE`，阶段八生成的算法结果不删除。

算法参数从 `algorithm_version.parameters` 读取，不散落在算法类中：

- `baseline`：`baseHalfLifeHours`、`retentionFloor`、`confidenceBase`、`confidencePerAttempt`
- `conservative`：在基线参数上增加 `maxConfidence`、`recentAttemptWindow`

### 版本管理和切换

- `algorithm_version.status` 中只有一个版本是 `ACTIVE`。
- `POST /algorithms/{id}/activate` 会先把其他 `ACTIVE` 版本改为 `INACTIVE`，再激活目标版本。
- 切换算法不会删除旧版本的 `algorithm_result` 和 `memory_state`。
- 当前算法通过 `/algorithms/current` 查询。
- 切换前会验证目标版本的算法实现和参数是否可以创建。

### 重算

`POST /algorithms/recalculate` 支持：

- 不传 `algorithmVersionId`：使用当前算法。
- 传 `algorithmVersionId`：计算指定版本，可以是未激活版本，用于对比。
- 不传 `userWordId`：重算当前用户的全部 `user_word`。
- 传 `userWordId`：只重算指定用户单词。

每次重算：

1. 读取当前用户所有学习会话的答题记录，以及每个单词的学习事件。
2. 对每个用户单词的 7 种 `TargetAbility` 分别构造 `MemoryInput`。
3. 调用算法并校验结果范围。
4. 插入新的 `algorithm_result`，记录 `algorithm_version_id`、`input_event_cursor` 和 `result_data`。
5. 更新 `memory_state.current_result_id`、`last_tested_at`、`updated_at`。

阶段八对每个用户单词的 7 种能力都生成结果；没有对应有效答题的能力置信度为 0。阶段九可以根据正式算法调整能力范围的策略。

### 失败处理

- 算法版本不存在：`ALGORITHM_NOT_FOUND`（404）。
- 算法实现未注册或参数不合法：`ALGORITHM_VERSION_INVALID`（422）；切换时返回 `ALGORITHM_SWITCH_FAILED`（409）。
- 计算过程中抛异常或结果越界：记录错误日志，事务回滚，返回 `ALGORITHM_CALCULATION_FAILED`（500）。
- 新计算失败不会提交半成品，也不会破坏旧版本结果。

阶段八没有新增“算法失败记录表”；失败状态通过接口错误和日志体现，没有持久化的失败标记。

### 结果查询和对比

- `GET /algorithms/results`：按版本、用户单词、能力分页查询所有历史结果；`current` 表示该结果是否是当前记忆状态的结果，`algorithmActive` 表示版本是否为当前算法。
- `GET /algorithms/compare`：比较两个版本的当前记忆状态，按 `(userWordId, abilityType)` 对齐，`versionA` 和 `versionB` 均为算法版本 ID；差值方向是 A − B。

## 数据库

- 使用 V3 已创建的 `algorithm_version`、`algorithm_result`、`memory_state`。
- 没有新增表，业务表仍为 22 张。
- 阶段八新增 V8 数据迁移，预置 `baseline` 和 `conservative` 两个算法版本。
- 阶段八时 Flyway 为 v8；阶段九新增 V9 后当前为 v9。

## REST API

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/algorithms` | 算法版本列表 |
| GET | `/api/v1/algorithms/current` | 当前算法 |
| POST | `/api/v1/algorithms/{id}/activate` | 切换算法 |
| POST | `/api/v1/algorithms/recalculate` | 重算，可选算法版本和用户单词 |
| GET | `/api/v1/algorithms/results` | 查询历史结果 |
| GET | `/api/v1/algorithms/compare` | 对比两个版本的当前记忆状态 |

详细请求和响应见 [算法 API 文档](../api/algorithm-api.md)。

## 代码结构

- `com.vocab.algorithm.domain.MemoryAlgorithm`
- `com.vocab.algorithm.domain.MemoryInput`
- `com.vocab.algorithm.domain.MemoryResult`
- `com.vocab.algorithm.domain.AttemptEvidence`
- `com.vocab.algorithm.domain.LearningEventEvidence`
- `com.vocab.algorithm.domain.AlgorithmVersion`
- `com.vocab.algorithm.domain.AlgorithmResult`
- `com.vocab.algorithm.domain.MemoryState`
- `com.vocab.algorithm.application.AlgorithmService`
- `com.vocab.algorithm.application.MemoryAlgorithmRegistry`
- `com.vocab.algorithm.application.algorithm.BaselineMemoryAlgorithm`
- `com.vocab.algorithm.application.algorithm.ConservativeBaselineMemoryAlgorithm`
- `com.vocab.algorithm.controller.AlgorithmController`

## 验证结果

- 阶段八时测试库被删除后重新创建，Flyway 从空库依次执行 V1-V8，8 个迁移全部成功；阶段九后继续验证到 V1-V9。
- 阶段八时 `.\mvnw.cmd -B clean package`：35 个测试全部通过，构建成功；阶段九新增 2 个测试后总数为 37。
  - 算法接口测试 4 个。
  - 学习单元接口测试 9 个。
  - 题目接口测试 9 个。
  - 学习事件接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 新算法测试验证：
  - 算法版本列表和当前算法可查询。
  - 只重算一个用户单词生成 7 个能力结果。
  - 全量重算生成 70 个结果（10 个用户单词 × 7 种能力）。
  - 切换算法后旧版本结果仍可查询。
  - 两个版本对同一单词同一能力给出不同半衰期和置信度。
  - 对比接口返回 A − B 的差值。
  - 切换回原算法后结果仍保留。
  - 未知算法版本返回 `ALGORITHM_NOT_FOUND`。

## 暂未实现与已知限制

- 阶段八时单元完成时自动触发算法计算尚未接入，通过 `/algorithms/recalculate` 手动触发；阶段九已接入 after-commit 自动计算，设计书 9.5 的独立任务表仍未建立。
- 两个算法都是接口基线，不是最终记忆算法；阶段九已实现第一版 `adaptive` 记忆算法。
- 所有 7 种能力都会生成结果，没有有效答题的能力置信度为 0。
- 算法失败没有持久化失败记录表，只返回错误并记录日志。
- 前端算法调试页面尚未接入，按设计书留到后续阶段。
- 本地用户仍无登录鉴权。

## 下一步

阶段九“第一版记忆算法”、阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段九记录](phase-9-first-memory-algorithm.md)、[阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。
