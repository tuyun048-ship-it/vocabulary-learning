# 阶段九：第一版记忆算法

- 日期：2026-12-26
- 目标：能计算记忆状态
- 状态：已完成第一版自适应记忆算法，并接入单元完成后的自动计算

## 实现内容

### 第一版算法版本

新增算法版本：

| 算法名 | 版本 | 状态 | 说明 |
| --- | --- | --- | --- |
| `adaptive` | `1.0.0` | `ACTIVE` | 第一版自适应记忆算法 |
| `baseline` | `1.0.0` | `INACTIVE` | 阶段八接口基线 |
| `conservative` | `1.0.0` | `INACTIVE` | 阶段八接口基线 |

V9 迁移把原有 `ACTIVE` 版本改为 `INACTIVE`，并插入 `adaptive`。阶段八的算法版本和算法结果都保留。

### 计算模型

保持率沿用 Demo 的模型：

```text
R = 2^(-Δ/H)
```

- `R`：预测记忆保持率
- `Δ`：距离上次有效检测的时间
- `H`：半衰期，单位为小时

算法只使用当前能力维度的有效答题证据：

- `status = SUBMITTED`
- `evidence_eligible = true`
- `target_ability = 当前能力`
- `submittedAt` 非空

## 首次作答

首次有效答题使用完成度和响应速度估算初始半衰期：

```text
speedFactor = min(1, referenceDurationMs / activeDurationMs)
quality = completionRate * speedFactor
H0 = minInitialHalfLifeHours * (maxInitialHalfLifeHours / minInitialHalfLifeHours)^quality
```

首次作答质量与初始半衰期的近似关系：

| 首次质量 | 初始半衰期 |
| --- | --- |
| 1 | 240 小时（约 10 天） |
| 0.5 | 约 13.4 小时 |
| 0 | 0.75 小时（45 分钟） |

该映射与 Demo 中的冷启动假设大致对应，仍属于第一版待验证参数。

## 后续作答

后续有效答题先按当前半衰期预测作答前保持率：

```text
R_before = 2^(-Δ/H)
```

再根据观察质量与预测保持率的差异调整半衰期：

```text
H = clamp(H * (1 + adaptivity * (quality - R_before)), minHalfLifeHours, maxHalfLifeHours)
```

- 在较长间隔后答对，`quality` 高于预测保持率，半衰期增加。
- 在较短间隔后答错，`quality` 低于预测保持率，半衰期减少。
- 这不是按“答对加固定天数、答错减固定天数”的规则，而是连续质量与预测差异的更新。

## 最终输出

```text
R_now = 2^(-Δ_now/H)
confidence = 1 - exp(-evidenceCount / confidenceScale)
timeToTargetHours = H * log2(1 / targetRetention)
reviewPriority = confidence * exp(-timeToTargetHours / priorityHorizonHours)
```

- 目标保持率 `targetRetention = 0.9`。
- `confidence` 只反映有效证据数量，不把答错误判为“不确定”。
- `reviewPriority` 暂存在 `algorithm_result.result_data` 中，供阶段十复习任务生成使用。
- `halfLife` 当前计算结果统一为小时。

## 参数

V9 中 `adaptive` 的参数：

| 参数 | 值 | 含义 |
| --- | --- | --- |
| `minInitialHalfLifeHours` | 0.75 | 首次质量最低时的初始半衰期 |
| `maxInitialHalfLifeHours` | 240 | 首次质量最高时的初始半衰期 |
| `minHalfLifeHours` | 0.1667 | 后续半衰期下限 |
| `maxHalfLifeHours` | 8760 | 后续半衰期上限 |
| `referenceDurationMs` | 8000 | 速度因子参考耗时 |
| `adaptivity` | 0.8 | 半衰期调整强度 |
| `confidenceScale` | 3.0 | 置信度增长尺度 |
| `targetRetention` | 0.9 | 目标保持率 |
| `priorityHorizonHours` | 24.0 | 复习优先级参考窗口 |

参数全部从数据库 `algorithm_version.parameters` 读取。

## 单元完成后自动计算

阶段九接入设计书 9.5 的两阶段流程：

1. `LearningSessionService.completeSession` 在业务事务内完成单元状态、`SessionRun`、完成事件和幂等记录。
2. 事务内发布 `SessionCompletedEvent`。
3. 事务提交后，`SessionCompletedAlgorithmListener` 使用 `@TransactionalEventListener(phase = AFTER_COMMIT)` 运行。
4. 监听器调用 `AlgorithmService.recalculate`，该方法使用 `REQUIRES_NEW` 新事务，按当前算法重算当前用户全部 `user_word`。
5. 计算成功时保存新的 `algorithm_result` 并更新 `memory_state`。

失败处理：

- 监听器捕获算法计算异常并记录日志。
- 已完成单元不会被回滚。
- 算法计算的新事务回滚，旧版本结果保留。
- 幂等重放完成请求不会重复发布完成事件。
- 退出、暂停、重新开始和未完成单元不会触发自动计算。

当前没有独立算法计算任务表和失败记录表，自动计算使用 after-commit 监听器同步执行；算法失败通过接口错误、日志和旧结果保留来体现。

## 能力维度

重算继续覆盖 7 种 `TargetAbility`：

- 有有效答题的能力使用该能力的证据。
- 没有有效答题的能力生成 0 置信度状态，首次半衰期为下限值，`predictedRetention` 为 0。
- 不同能力维度分别保存 `algorithm_result` 和 `memory_state`。

## 验证结果

- 删除测试库后重新执行 V1-V9，9 个迁移全部成功，当前版本 v9。
- 阶段九时 `.\mvnw.cmd -B clean package`：37 个测试全部通过，构建成功；阶段十新增 5 个复习测试后总数为 42。
  - 算法接口测试 4 个。
  - 第一版记忆算法测试 2 个。
  - 学习单元接口测试 9 个。
  - 题目接口测试 9 个。
  - 学习事件接口测试 7 个。
  - 词库接口测试 5 个。
  - Spring 上下文测试 1 个。
- 阶段九新增测试验证：
  - 单元完成后无需手动调用重算 API，自动生成 70 条自适应算法结果和 70 条记忆状态。
  - 首次答对后 `halfLife > 0.75`、`confidence > 0.2`、预测保持率大于 0。
  - 本次测试中首次答对生成 `halfLife = 240.0000`、`confidence = 0.283469`、`reviewPriority = 0.061996`。
  - 复习单元中再次答错后，最新结果的有效证据数为 2，正确数为 1。
  - 第二次结果相比第一次半衰期下降、置信度上升、复习优先级上升。

## 暂未实现与已知限制

- 第一版算法是启发式实现，参数来自 Demo 的初始假设，尚未用模拟数据或真实用户数据校准。
- 速度因子使用固定参考耗时 `referenceDurationMs`，尚未使用用户同题型历史中位耗时。
- 当前没有实现 Demo 中的候选曲线权重集合；阶段九使用连续半衰期更新。
- 学习事件只计入诊断信息，不作为保持率公式输入。
- 每个单词仍计算 7 种能力；没有有效证据的能力置信度为 0。
- 复习优先级只写入 `result_data`，阶段十尚未生成复习任务。
- 没有独立的算法计算任务表、失败记录表；自动计算是同步 after-commit。
- 前端算法调试页面和登录鉴权尚未接入。

## 下一步

阶段十“复习模块”、阶段十一“前后端整合”和阶段十二“测试和修复”已完成，分别见 [阶段十记录](phase-10-review-module.md)、[阶段十一记录](phase-11-frontend-integration.md)、[阶段十二记录](phase-12-test-and-fix.md)；设计书阶段一至阶段十二全部完成。
