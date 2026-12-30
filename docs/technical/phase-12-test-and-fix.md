# 阶段十二：测试和修复

- 日期：2026-12-26
- 目标：Demo 可以稳定运行
- 状态：已完成
- 结论：后端 42 个测试、前端 14 个单元测试、浏览器端到端 10 个步骤全部通过；生产依赖审计为 0 个漏洞；开发库已清理回 Demo 初始状态。
- 阶段十三补充：用户设置 API 和错题即时重试已完成，见 [阶段十三记录](phase-13-web-settings-and-retry.md)；当前后端测试为 47 个，E2E 为 11 个步骤。

## 测试环境

- JDK 21.0.13.1
- Spring Boot 4.2.1
- MySQL 8.4.13
- Node.js 24.18.0
- Microsoft Edge（本机已安装，用于浏览器端到端测试）
- 前端：Vue 3、Vite 8、Vitest 5.1.2、Element Plus 2.14.10
- 后端：JUnit 5、Spring Boot Test

## 测试工具

- 后端：Maven Wrapper，执行 `mvnw.cmd -B test`。
- 前端单元测试：Vitest，执行 `npm.cmd run test:unit:run`。
- 前端类型检查：`npm.cmd run type-check`。
- 前端生产构建：`npm.cmd run build`。
- 浏览器端到端测试：`playwright-core` 1.66.1 驱动本机 Edge，执行 `npm.cmd run test:e2e`。
- 依赖安全审计：`npm.cmd audit --audit-level=moderate`。

## 测试表格

| 编号 | 范围 | 测试项 | 方法/命令 | 结果 | 备注 |
| --- | --- | --- | --- | --- | --- |
| T01 | 后端 | 应用上下文启动 | `VocabularyApplicationTests` | 通过 | 1 个测试 |
| T02 | 后端 | 词库读取 API | `WordApiIntegrationTest` | 通过 | 5 个测试 |
| T03 | 后端 | 学习单元生命周期 | `LearningSessionApiIntegrationTest` | 通过 | 9 个测试 |
| T04 | 后端 | 学习事件 API | `LearningEventApiIntegrationTest` | 通过 | 7 个测试 |
| T05 | 后端 | 题目与答题 API | `QuestionApiIntegrationTest` | 通过 | 9 个测试 |
| T06 | 后端 | 算法版本与结果 API | `AlgorithmApiIntegrationTest` | 通过 | 4 个测试 |
| T07 | 后端 | 自适应记忆算法 | `MemoryAlgorithmApiIntegrationTest` | 通过 | 2 个测试 |
| T08 | 后端 | 复习计划与任务 API | `ReviewApiIntegrationTest` | 通过 | 5 个测试 |
| T09 | 后端 | 后端全量测试 | `mvnw.cmd -B test` | 通过 | 42 个测试，0 失败 |
| T10 | 前端 | 格式化工具单元测试 | `format.spec.ts` | 通过 | 7 个测试 |
| T11 | 前端 | 标签映射单元测试 | `labels.spec.ts` | 通过 | 4 个测试 |
| T12 | 前端 | 幂等键生成测试 | `id.spec.ts` | 通过 | 1 个测试 |
| T13 | 前端 | HTTP 错误工具测试 | `http.spec.ts` | 通过 | 2 个测试 |
| T14 | 前端 | 前端单元测试合计 | `npm.cmd run test:unit:run` | 通过 | 4 个文件，14 个测试 |
| T15 | 前端 | TypeScript/Vue 类型检查 | `npm.cmd run type-check` | 通过 | 包含 Vitest 测试类型 |
| T16 | 前端 | 生产构建 | `npm.cmd run build` | 通过 | 1,706 个模块；有主 chunk 体积提示 |
| T17 | 前端 | 依赖安全审计 | `npm.cmd audit --audit-level=moderate` | 通过 | 0 个漏洞 |
| T18 | 安全/环境 | 开发服务器健康检查 | `/actuator/health`、Vite 代理 | 通过 | 后端 `UP`，前端 200 |
| T19 | 数据库 | 测试库迁移 | 测试启动时 Flyway | 通过 | V1-V9，测试库 v9 |
| T20 | 数据库 | 开发库 E2E 数据清理 | SQL 清理业务表 | 通过 | 学习、答题、算法、复习数据清空 |
| T21 | 端到端 | 浏览器完整学习闭环 | `npm.cmd run test:e2e` | 通过 | 10 个步骤全部通过 |

## 浏览器端到端测试步骤

| 步骤 | 测试项 | 结果 | 耗时 |
| --- | --- | --- | --- |
| E01 | 首页加载、空状态和当前算法 | 通过 | 2,343 ms |
| E02 | 开始首次学习并加载当前单词 | 通过 | 1,364 ms |
| E03 | 暂停与恢复学习单元 | 通过 | 392 ms |
| E04 | 完整学习 10 个单词并答题 | 通过 | 11,521 ms |
| E05 | 完成学习单元并生成复习计划 | 通过 | 1,527 ms |
| E06 | 复习计划展示与完成任务 | 通过 | 2,114 ms |
| E07 | 算法版本与结果页面 | 通过 | 2,396 ms |
| E08 | 词库列表与单词详情 | 通过 | 1,492 ms |
| E09 | 设置页面与后端健康检查 | 通过 | 558 ms |
| E10 | 完成后首页展示当前复习计划 | 通过 | 492 ms |

端到端测试实际执行内容：

- 从首页点击“开始首次学习”创建 10 个单词的学习单元。
- 在浏览器中暂停并恢复学习单元。
- 逐个完成 10 个单词的选择题和拼写题，共答题 20 次，全部校验为“回答正确”。
- 完成学习单元，后端生成 20 条复习任务和 70 条算法结果。
- 在复习页完成任务，并通过 API 确认 `completedTaskCount` 增加。
- 访问算法页、算法结果页、词库页、单词详情页、设置页。
- 完成后返回首页，确认没有进行中的单元且当前复习计划展示正常。

E2E 截图保存在 `frontend/e2e/screenshots/`，包括首页、学习、复习、算法、词库、详情和设置页面。

## 修复项

| 修复 | 原因 | 结果 |
| --- | --- | --- |
| 移除未使用的 `@vue/test-utils` | 该开发依赖通过 `js-beautify` 引入 5 个 moderate 漏洞，项目实际不需要组件挂载测试 | 依赖审计从 5 个漏洞降为 0 |
| 移除 `vite-plugin-vue-devtools` | Vue DevTools 悬浮按钮遮挡学习页的“开始答题”按钮，影响 Demo 界面 | 配置和依赖均已移除；页面无悬浮按钮 |
| 新增 4 个前端测试文件 | 阶段十一没有前端自动化测试 | 14 个单元测试通过 |
| 新增 Playwright E2E 脚本 | 仅靠接口测试无法验证真实页面交互 | 10 个端到端步骤通过 |
| E2E 截图等待标签动画 | Element Plus 标签有入场动画，立即截图会出现能力列短暂空白 | 等待动画后截图，复习任务能力标签显示完整 |
| 增加测试脚本 | 方便重复验证 | `test:unit:run`、`test:e2e` 可执行 |

## 测试运行方式

```powershell
# 后端测试
cd backend
.\mvnw.cmd -B test

# 前端单元测试
cd frontend
npm.cmd run test:unit:run

# 前端类型检查和生产构建
npm.cmd run type-check
npm.cmd run build

# 依赖审计
npm.cmd audit --audit-level=moderate

# 浏览器端到端测试
# 需要先启动后端 8080 和前端 5173，并且使用干净的开发库
npm.cmd run test:e2e
```

E2E 默认使用本机 Edge：

```powershell
$env:E2E_BROWSER_PATH = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
npm.cmd run test:e2e
```

## 测试后数据清理

E2E 会向开发库写入学习单元、用户单词、学习事件、答题记录、算法结果、记忆状态、复习计划和复习任务。测试后需要清理：

```sql
USE vocabulary_learning;
DELETE FROM review_task;
DELETE FROM review_plan;
DELETE FROM algorithm_result;
DELETE FROM memory_state;
DELETE FROM question_attempt;
DELETE FROM learning_event;
DELETE FROM idempotency_record;
DELETE FROM session_word;
DELETE FROM session_run;
DELETE FROM learning_session;
DELETE FROM user_word;
```

清理后确认 `adaptive` 仍是唯一启用算法。

## 已知限制

- 前端生产构建主入口 JS 约 1,037.53 kB（gzip 约 334.92 kB）。Element Plus 仍为全量引入，Vite 有 500 kB chunk 提示，但不影响运行。
- E2E 依赖本机 Edge 和已启动的前后端；测试数据需手动清理。
- 后端测试使用独立测试库 `vocabulary_learning_test`，开发库 `vocabulary_learning` 用于 Demo 和 E2E。
- 没有登录鉴权、用户设置 API、系统初始化 API；设置页保持只读。
- 发音和图片种子数据尚未提供。
- 复习单元创建尚未与具体复习任务绑定。
- 阶段十二没有重新打包后端 jar；后端验证方式为全量 `mvn test`。

## 最终状态

- 后端 42 个测试通过。
- 阶段十二没有新增数据库迁移，Flyway 版本仍为 v9。
- 前端 14 个单元测试通过。
- 前端类型检查、生产构建通过。
- 浏览器端到端 10 个步骤通过。
- `npm audit` 为 0 个漏洞。
- 开发库业务数据已清空，当前算法为 `adaptive v1.0.0`。
- 设计书阶段一至阶段十二全部完成。

下一步可选工作：Element Plus 按需引入、后端打包发布、自动化 E2E 数据清理、补充发音和图片数据，以及接入真实用户和设置 API。
