# vocabulary-learning

英语单词学习软件 Demo。当前已完成项目骨架、词库读取模块、学习单元模块、学习事件模块、题目答题模块、退出恢复模块、算法接口模块、第一版记忆算法、复习模块、Element Plus 风格前端整合和网页端用户设置/错题即时重试：前后端可以启动，MySQL/Flyway 就绪，后端可以创建学习单元、答题、记录行为、执行 5 分钟无活动恢复，管理可替换的算法版本，并在单元完成后自动计算记忆状态和生成复习计划。完整前后端学习闭环已接入。

## 技术栈

| 部分 | 选型 |
| --- | --- |
| 后端 | JDK 21、Spring Boot 4.2.1、Spring Web MVC、Spring Data JPA、Flyway、Actuator |
| 前端 | Vue 3、TypeScript、Vite、Pinia、Vue Router、Element Plus |
| 数据库 | MySQL 8.4（`vocabulary_learning`，`utf8mb4` / `utf8mb4_0900_ai_ci`） |
| 构建 | Maven Wrapper（Maven 3.10.2）、npm |

## 目录

```text
backend/    Spring Boot 项目、Flyway 迁移脚本
frontend/   Vue 3 + Vite 项目
deploy/     docker-compose（MySQL 8.4）
docs/       文档目录
```

## 本地启动

### 1. MySQL

两种方式任选其一。

**本机 MySQL 8.4**：确保 `127.0.0.1:3306` 已启动，并可用 `root` 账号连接。开发配置默认密码为 `123456`，可通过环境变量覆盖：

```powershell
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = '你的密码'
```

**Docker**（需要安装 Docker Desktop）：

```powershell
$env:MYSQL_ROOT_PASSWORD = '123456'
docker compose -f deploy/docker-compose.yml up -d
```

### 2. 后端

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- 服务地址：<http://localhost:8080>
- 健康检查：<http://localhost:8080/actuator/health>
- 开发库不存在时会自动创建，随后 Flyway 执行 `db/migration` 下的脚本。
- 停止服务：`Ctrl+C`。

其他常用命令：

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd clean package
```

### 3. 前端

```powershell
cd frontend
npm ci
npm run dev
```

打开 <http://localhost:5173>。如果 PowerShell 禁止运行 `npm.ps1`，改用 `npm.cmd ci` 和 `npm.cmd run dev`。

前端开发服务器已把 `/api` 和 `/actuator` 代理到 `http://localhost:8080`。

## 前端页面

界面采用 Element Plus（Vue 3 的 Element UI 对应实现）风格，包含白色侧栏、浅灰页面背景、`#409EFF` 主色、卡片、表格和中文组件文案。

| 路由 | 页面 | 主要内容 |
| --- | --- | --- |
| `/` | 首页 | 当前学习、当前复习计划、当前算法和学习闭环 |
| `/words` | 词库 | 单词筛选、分页和列表 |
| `/words/:id` | 单词详情 | 词义、例句、词形、图片和发音 |
| `/learn`、`/learn/:sessionId` | 学习 | 当前单词、答题、进度、暂停/恢复/退出/重开/完成 |
| `/review` | 复习 | 当前计划、复习任务、完成任务和重建计划 |
| `/algorithms` | 算法调试 | 算法版本、切换、重算和对比 |
| `/algorithms/results` | 算法结果 | 结果筛选、历史记录和结果 JSON |
| `/settings` | 设置 | 本地用户、后端健康、当前算法、学习/复习设置 |

前端 API 层位于 `frontend/src/api`，统一处理 `/api/v1` 响应结构和业务错误；详细记录见 [阶段十一文档](docs/technical/phase-11-frontend-integration.md)。

## 词库 API

统一前缀 `/api/v1`，响应结构为 `code`、`message`、`data`、`traceId`，每个响应带 `X-Trace-Id` 响应头。详细说明见 [词库 API 文档](docs/api/word-api.md)。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/words` | 单词列表，支持 `keyword`、`frequencyLevel`、`difficultyLevel`、`page`、`size` |
| GET | `/api/v1/words/{id}` | 单词详情 |
| GET | `/api/v1/words/{id}/senses` | 词义列表 |
| GET | `/api/v1/words/{id}/examples` | 例句列表 |
| GET | `/api/v1/words/{id}/pronunciation` | 发音列表，可选 `accent` |
| GET | `/api/v1/words/{id}/image` | 图片列表 |

示例：

```powershell
curl.exe "http://localhost:8080/api/v1/words?keyword=app&size=10"
curl.exe "http://localhost:8080/api/v1/words/00000000-0000-4000-8000-000000000001"
```

## 学习单元 API

接口与请求体说明见 [学习单元 API 文档](docs/api/learning-api.md)。当前没有登录，接口使用预置本地用户 `local`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/learning/first-session` | 创建首次学习单元 |
| POST | `/api/v1/learning/review-session` | 创建复习单元 |
| GET | `/api/v1/learning/current` | 获取当前单元，可能返回 `EXITED`/`PAUSED` 状态 |
| GET | `/api/v1/learning/sessions/{id}` | 单元详情 |
| GET | `/api/v1/learning/sessions/{id}/progress` | 单元进度 |
| GET | `/api/v1/learning/sessions/{id}/current-word` | 当前单词 |
| POST | `/api/v1/learning/sessions/{id}/complete-word` | 完成当前单词，请求体 `{"wordId":"..."}` |
| POST | `/api/v1/learning/sessions/{id}/complete` | 完成单元，请求体 `{"idempotencyKey":"..."}` |
| POST | `/api/v1/learning/sessions/{id}/exit` | 退出单元（保留可恢复状态），请求体 `{"idempotencyKey":"..."}` |
| POST | `/api/v1/learning/sessions/{id}/restart` | 重新开始单元，请求体 `{"idempotencyKey":"...","reason":"..."}` |
| POST | `/api/v1/learning/sessions/{id}/pause` | 暂停单元，保留运行实例和进度 |
| POST | `/api/v1/learning/sessions/{id}/resume` | 恢复暂停/退出的单元，超时则重启 |

退出或暂停后单元保持可恢复；5 分钟内继续学习会保留原进度，超过 5 分钟无活动会结束旧运行实例、创建新运行实例并重置进度。暂停/恢复接口是阶段七为设计书 6.2 服务方法补充的 REST 入口。

学习单元退出、重新开始、完成和 5 分钟超时重启时，服务端会自动写入学习事件。阶段九起，首次完成单元后还会在事务提交后自动触发当前算法对当前用户全部用户单词的重算；阶段十起，重算成功后会继续生成下一版复习计划。

## 学习事件 API

接口与请求体说明见 [学习事件 API 文档](docs/api/event-api.md)。事件时间由服务端生成，`eventData` 保存为 JSON 对象。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/events` | 上报学习事件，事件类型在请求体中 |
| GET | `/api/v1/events` | 查询事件，支持 `sessionId`、`sessionRunId`、`wordId`、`eventType`、`page`、`size` |
| GET | `/api/v1/events/{id}` | 查询单个学习事件 |

支持的事件类型：`WORD_VIEW`、`AUDIO_PLAY`、`IMAGE_VIEW`、`HINT_VIEW`、`WORD_RETURN`、`SESSION_EXIT`、`SESSION_RESTART`、`SESSION_COMPLETE`、`ANSWER_SUBMITTED`。

示例：

```powershell
$body = @{ eventType = 'WORD_VIEW'; wordId = '00000000-0000-4000-8000-000000000001'; eventData = @{ source = 'word_detail' } } | ConvertTo-Json -Depth 4
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/v1/events' -ContentType 'application/json' -Body $body
```

## 题目与答题 API

接口与请求体说明见 [题目与答题 API 文档](docs/api/question-api.md)。当前实现选择题和拼写题；正确答案在提交前不会返回。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/questions/next` | 获取当前单词下一题，可选 `sessionId` |
| GET | `/api/v1/questions/{id}` | 获取题目内容 |
| POST | `/api/v1/questions/{id}/start` | 开始答题，请求体包含 `sessionId`、`sessionRunId` |
| POST | `/api/v1/questions/{id}/submit` | 提交答案，请求体包含 `sessionId`、`sessionRunId`、`answer`、`activeDurationMs`、`idempotencyKey` |
| GET | `/api/v1/attempts/{id}` | 查看答题结果 |
| GET | `/api/v1/attempts` | 查询答题历史，支持 `sessionId`、`questionId`、`wordId`、`status`、`page`、`size` |

选择题答案格式为 `{"selectedOption":"apple"}`，拼写题答案格式为 `{"answer":"apple"}`。答题提交会写入 `ANSWER_SUBMITTED` 事件；退出、重新开始、完成单元会把未提交的答题记录标记为 `ABANDONED`。

## 算法 API

接口与请求体说明见 [算法 API 文档](docs/api/algorithm-api.md)。算法通过 `MemoryAlgorithm` 接口和数据库 `algorithm_version` 解耦，当前有 `adaptive`（阶段九第一版记忆算法）、`baseline`、`conservative`（阶段八接口验证基线）三个版本。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/algorithms` | 算法版本列表 |
| GET | `/api/v1/algorithms/current` | 当前启用的算法 |
| POST | `/api/v1/algorithms/{id}/activate` | 切换算法，不删除旧结果 |
| POST | `/api/v1/algorithms/recalculate` | 重新计算，可选算法版本和用户单词 |
| GET | `/api/v1/algorithms/results` | 查询历史算法结果，支持版本、用户单词、能力、分页 |
| GET | `/api/v1/algorithms/compare` | 对比两个版本的当前记忆状态 |

重算会为每个用户单词的 7 种能力生成结果，并更新 `memory_state` 当前结果指针；算法计算失败时事务回滚，旧版本结果保留。阶段九起，单元完成会在提交后自动触发当前算法对全部用户单词的重算，仍可调用 `/algorithms/recalculate` 手动重算指定版本。重算成功后会自动生成下一版复习计划。

## 复习 API

接口与请求体说明见 [复习 API 文档](docs/api/review-api.md)。复习计划基于当前算法版本的记忆状态生成，计划类型分为 `FIRST_LEARNING` 和 `REVIEW`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/reviews/current` | 当前复习计划 |
| GET | `/api/v1/reviews/{id}` | 复习计划详情 |
| GET | `/api/v1/reviews/{id}/tasks` | 复习任务列表 |
| POST | `/api/v1/reviews/tasks/{id}/complete` | 完成复习任务，请求体 `{"idempotencyKey":"..."}` |
| POST | `/api/v1/reviews/rebuild` | 重新生成复习计划 |

复习计划在单元完成且算法重算成功后自动生成；旧计划标记为 `SUPERSEDED`，旧任务不删除。每个计划最多生成用户配置的 `reviewTaskLimit` 个任务（默认 20），只选择置信度大于 0 的记忆状态。

## 设置 API

接口说明见 [设置 API 文档](docs/api/settings-api.md)。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/settings` | 获取学习/复习数量和复习计划任务数 |
| PUT | `/api/v1/settings` | 修改设置，范围 10–50 |

阶段十三还增加了错题即时重试：`POST /api/v1/questions/{id}/start` 支持 `retry=true`，重试记录标记为 `evidenceEligible=false`，不参与算法证据。详细说明见 [题目与答题 API](docs/api/question-api.md)。

阶段十四完成 12 种题型（不含独立单词拼写）、首次学习 2 次/复习 1 次的即时纠错、单元结束错题回炉、3 词关系缓冲随机掉落和自动开始/自动下一题流程；听力题使用文字模式。答题结果新增 `retryAvailable`，单元详情新增 `phase`，新增 `POST /api/v1/learning/sessions/{id}/remedial`。完整说明见 [阶段十四记录](docs/technical/phase-14-twelve-question-types-and-auto-flow.md)。

## 数据库

- 迁移脚本：`backend/src/main/resources/db/migration`，按 `V1` 到 `V11` 顺序执行。
- `spring.jpa.hibernate.ddl-auto` 固定为 `validate`，表结构只由 Flyway 管理。
- 开发阶段需要重建库时，可先停止后端，删除 `vocabulary_learning` 库，再重新启动后端。
- 当前迁移创建 26 张业务表，覆盖词库、学习、事件/题目、算法、复习和关系缓冲六个部分。
- `V5` 预置 20 个高频单词、26 条词义、25 条例句和 10 条词形；`V10` 再新增 5 个关系词；发音和图片资源暂未预置。
- `V6` 预置 Demo 本地用户 `local`，ID 为 `11111111-1111-4111-8111-111111111111`。
- 阶段五使用 V2 建立的 `learning_event` 表，没有新增迁移。
- `V7` 预置 40 道题（20 道选择题、20 道拼写题），只增加题目数据，没有新增表结构。
- `V8` 预置 `baseline` 和 `conservative` 两个可切换算法版本，只增加版本数据，没有新增表结构。
- `V9` 预置第一版自适应记忆算法 `adaptive`，并将它设为当前算法；阶段八版本和结果保留。
- 阶段十直接使用 V4 创建的 `review_plan` 和 `review_task`，没有新增迁移。
- 阶段十一为前端整合，没有新增数据库迁移。
- 阶段十二为测试和修复，没有新增数据库迁移。
- 阶段十三使用已有的 `user_setting` 表，没有新增数据库迁移。
- `V10` 停用历史拼写题，新增 12 种题型内容、5 个关系词、关系组/关系缓冲/关系掉落表和 `learning_session.phase`。
- `V11` 调整 apple 难度，保持 apple 为首次学习第一个词；V10 新增的 afternoon 紧随其后，使时间相似词组在首个单元即可触发掉落。

## 测试

```powershell
# 后端全量测试
cd backend
.\mvnw.cmd -B test

# 前端单元测试
cd frontend
npm.cmd run test:unit:run

# 前端类型检查与生产构建
npm.cmd run type-check
npm.cmd run build

# 依赖安全审计
npm.cmd audit --audit-level=moderate

# 浏览器端到端测试
# 需要先启动后端 8080 和前端 5173，并使用干净的开发库
npm.cmd run test:e2e
```

浏览器端到端测试使用本机 Edge 和 `playwright-core`，不需要下载 Playwright 浏览器。测试表格见 [阶段十二记录](docs/technical/phase-12-test-and-fix.md)；阶段十三的设置和即时重试用例见 [阶段十三记录](docs/technical/phase-13-web-settings-and-retry.md)；阶段十四自动答题、关系掉落和错题回炉见 [阶段十四记录](docs/technical/phase-14-twelve-question-types-and-auto-flow.md)。

## 当前验证状态

- JDK 21 可用。
- Maven Wrapper 可以构建后端。
- Spring Boot 可以启动，Actuator 健康检查可用。
- Flyway 可以自动创建业务表并执行数据迁移。
- 前端开发服务器可以启动，Element Plus 界面已与后端 API 联调。
- `npm run type-check` 和 `npm run build` 通过；页面按路由懒加载。
- MySQL 8.4 可以连接。
- 后端 51 个测试通过。
- 前端 18 个单元测试通过。
- 浏览器端到端 11 个步骤通过，覆盖自动开始学习、暂停/恢复、10 个单词自动答题、首题错误重试、关系掉落语法题、自动错题回炉、完成单元、复习、算法和设置页。
- 用户设置 API（学习/复习单词数和复习计划任务数，10–50）已接入，首次学习、复习单元和复习计划按设置生效。
- `npm audit` 为 0 个漏洞。
- Flyway 已验证从空库执行 V1-V11，当前版本 v11。
- 后端和前端开发服务器已联调验证：`http://localhost:8080` 和 `http://127.0.0.1:5173`。
- E2E 生成的开发库业务数据已清理，当前算法为 `adaptive v1.0.0`。

## 完成状态

阶段一至阶段十四已完成，阶段十四为 12 种题型与自动答题流程，详见 [阶段十四记录](docs/technical/phase-14-twelve-question-types-and-auto-flow.md)。后续可选工作包括 Element Plus 按需引入、后端打包发布、自动化 E2E 数据清理、补充发音和图片资源、真实登录和多用户，以及听力题接入真实音频。

## 文档

- [阶段一：环境与骨架验证](docs/technical/phase-1-environment-verification.md)
- [阶段二：MySQL 与 Flyway 验证](docs/technical/phase-2-environment-verification.md)
- [阶段三：词库模块](docs/technical/phase-3-vocabulary-module.md)
- [阶段四：学习单元模块](docs/technical/phase-4-learning-session-module.md)
- [阶段五：学习事件模块](docs/technical/phase-5-learning-event-module.md)
- [阶段六：题目模块](docs/technical/phase-6-question-module.md)
- [阶段七：退出和恢复](docs/technical/phase-7-exit-and-recovery.md)
- [阶段八：算法接口](docs/technical/phase-8-algorithm-interface.md)
- [阶段九：第一版记忆算法](docs/technical/phase-9-first-memory-algorithm.md)
- [阶段十：复习模块](docs/technical/phase-10-review-module.md)
- [阶段十一：前后端整合](docs/technical/phase-11-frontend-integration.md)
- [阶段十二：测试和修复](docs/technical/phase-12-test-and-fix.md)
- [阶段十三：网页端用户设置与错题即时重试](docs/technical/phase-13-web-settings-and-retry.md)
- [阶段十四：12 种题型、完整纠错、错题回炉与自动答题](docs/technical/phase-14-twelve-question-types-and-auto-flow.md)
- [词库 API](docs/api/word-api.md)
- [学习单元 API](docs/api/learning-api.md)
- [学习事件 API](docs/api/event-api.md)
- [题目与答题 API](docs/api/question-api.md)
- [算法 API](docs/api/algorithm-api.md)
- [复习 API](docs/api/review-api.md)
- [设置 API](docs/api/settings-api.md)
