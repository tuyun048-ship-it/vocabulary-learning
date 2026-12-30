# 阶段十三（补充）：网页端用户设置与错题即时重试

- 日期：2026-12-27
- 目标：在现有网页端保留手机端设计功能的基础上，补齐用户设置和错题即时纠错
- 状态：已完成
- 约束：算法保持当前过渡版本；本轮不做发音/图片资源和首次初始化

## 本轮范围

### 已实现

1. 用户设置：学习单词数、复习单词数、复习计划任务数，范围 10–50。
2. 设置页读写：GET/PUT `/api/v1/settings`，支持保存和恢复默认值。
3. 设置生效：
   - 首次学习单元按 `learningWordLimit` 选择单词。
   - 复习单元按 `reviewWordLimit` 选择单词。
   - 复习计划按 `reviewTaskLimit` 生成任务。
4. 错题即时重试：
   - 首次答错后，前端显示正确答案和“再试一次”。
   - 重试请求携带 `retry=true`。
   - 重试记录 `evidenceEligible=false`，不参与算法证据。
   - 一次错误只允许一次即时重试；重试后的错误记录不会再次提供重试入口。

### 本轮不做

- 发音/图片资源。
- 首次初始化 `/system/bootstrap`、`/system/initialize`。
- 算法替换或算法参数调整。
- “首见 2 次机会、其他 1 次机会”等更细的尝试次数规则。
- 单元结束后错题循环到做对。
- 更多题型。
- 登录和多用户。

## 后端变更

### 用户设置

新增：

- `settings/domain/UserSetting.java`
- `settings/infrastructure/UserSettingRepository.java`
- `settings/application/SettingsService.java`
- `settings/controller/SettingsController.java`
- `settings/dto/SettingsResponse.java`
- `settings/dto/UpdateSettingsRequest.java`

设置键：

| 键 | 默认值 | 说明 |
| --- | --- | --- |
| `learning.wordLimit` | 10 | 每次首次学习单词数 |
| `review.wordLimit` | 10 | 每次复习单元单词数 |
| `review.taskLimit` | 20 | 复习计划任务数 |

- 使用已有的 `user_setting` 表，没有新增 Flyway 迁移。
- 设置值以 `{"value": 数字}` 的 JSON 形式保存。
- 没有设置行时使用默认值。
- 范围为 10–50，超出范围由参数校验拒绝。
- 设置修改对下一次新建学习单元、复习单元或复习计划生效；当前进行中的状态不变。

### 错题即时重试

修改：

- `StartQuestionRequest` 增加 `Boolean retry`，缺省按 false 处理。
- `QuestionAttempt.markRetry()` 将重试记录标记为 `evidenceEligible=false`。
- `QuestionAttempt.markSubmitted()` 不再把证据标记强制改回 true，保留首次答题/重试的原始标记。
- `QuestionService.startQuestion()`：
  - 只有最新提交记录答错、证据标记为 true 且请求 `retry=true` 时，才创建重试尝试。
  - 重试尝试创建成功后，后续再次请求 retry 会返回 `QUESTION_ALREADY_SUBMITTED`。

算法没有修改；重试记录通过 `evidenceEligible=false` 与算法隔离。

## 前端变更

- 新增 `src/api/settings.ts`。
- `SettingsView.vue` 增加可编辑表单：首次学习单词数、复习单词数、复习计划任务数。
- 设置页支持保存、恢复默认值和后端错误重试。
- `LearningView.vue` 增加：
  - 答错后的“再试一次”按钮。
  - 重试结果提示“本次即时重试不参与记忆算法证据”。
- `api/questions.ts` 的 `startQuestion` 请求体支持 `retry`。
- 没有改动整体 Element Plus 网页布局。

## 测试结果

| 测试 | 结果 | 说明 |
| --- | --- | --- |
| 后端全量测试 | 通过 | 47 个测试，0 失败 |
| 设置 API 集成测试 | 通过 | 默认值、更新、10–50 校验、首次学习/复习单词数 |
| 错题重试集成测试 | 通过 | 重试一次、证据标记为 false、不能无限重试 |
| 前端单元测试 | 通过 | 14 个测试 |
| 前端类型检查 | 通过 | `vue-tsc --build` |
| 前端生产构建 | 通过 | 1,707 个模块；有 Element Plus 主 chunk 提示 |
| 浏览器端到端 | 通过 | 11 个步骤 |
| 开发库清理 | 通过 | 业务数据和设置数据已清理 |

### 浏览器端到端步骤

| 步骤 | 测试项 | 结果 |
| --- | --- | --- |
| 1 | 首页加载、空状态和当前算法 | 通过 |
| 2 | 设置复习计划任务数为 12 | 通过 |
| 3 | 开始首次学习并加载当前单词 | 通过 |
| 4 | 暂停与恢复学习单元 | 通过 |
| 5 | 完整学习 10 个单词并答题 | 通过 |
| 6 | 完成学习单元并生成复习计划 | 通过 |
| 7 | 复习计划展示与完成任务 | 通过 |
| 8 | 算法版本与结果页面 | 通过 |
| 9 | 词库列表与单词详情 | 通过 |
| 10 | 设置页面、设置保存与后端健康检查 | 通过 |
| 11 | 完成后首页展示当前复习计划 | 通过 |

E2E 额外验证：

- 首个选择题先提交错误答案，确认出现“再试一次”。
- 点击重试后提交正确答案，确认页面显示“本次即时重试不参与记忆算法证据”。
- 完成 10 个单词后，复习计划任务数和 `planData.taskLimit` 均为设置的 12。
- 设置页修改 12/12/24 后刷新仍保留；恢复默认值后保存回 10/10/20。

## 测试后数据

E2E 结束后已清理：

- `review_task`
- `review_plan`
- `algorithm_result`
- `memory_state`
- `question_attempt`
- `learning_event`
- `idempotency_record`
- `session_word`
- `session_run`
- `learning_session`
- `user_word`
- `user_setting`

当前开发库没有测试业务数据，算法仍为 `adaptive v1.0.0`。

## 已知限制

- 即时重试目前只支持“首次答错后重试一次”，尚未实现“首见 2 次、其他 1 次”的完整规则，也没有单元结束前的错题循环。
- 设置页只开放三项数量设置；目标保持率、5 分钟规则等仍由算法或服务端固定策略控制。
- 发音/图片、首次初始化、更多题型和真实登录不在本轮范围。
- Element Plus 仍为全量引入，生产构建有主 chunk 体积提示。
- 设置修改只影响下一次新建的学习单元、复习单元或复习计划。
