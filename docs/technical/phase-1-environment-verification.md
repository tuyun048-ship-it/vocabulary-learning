``# 阶段一：环境与骨架验证记录

- 日期：2026-12-25
- 范围：技术实施设计书 15.1 环境验收
- 机器：Windows 11
- JDK：Temurin 21.0.13.1
- Maven Wrapper：Maven 3.10.2
- Spring Boot：4.2.1
- Node.js：24.18.0
- MySQL：8.4.13（本机 Windows 服务）

## 验证结果

| 验收项 | 结果 | 验证方式 |
| --- | --- | --- |
| JDK 21 可以运行 | 通过 | `java -version` 输出 21.0.13.1 |
| Maven Wrapper 可以正常构建 | 通过 | `.\mvnw.cmd -B clean package` 输出 BUILD SUCCESS |
| Spring Boot 可以启动 | 通过 | `.\mvnw.cmd spring-boot:run`，8080 端口启动，`/actuator/health` 返回 `{"status":"UP"}` |
| Vue 可以启动 | 通过 | `npm.cmd run build` 成功；`npm.cmd run dev` 启动 5173 端口，`main.ts`、`App.vue` 正常编译 |
| MySQL 可以启动 | 通过（本机服务） | 服务状态 Running，127.0.0.1:3306 可连接，版本 8.4.13 |
| Flyway 可以自动创建数据库结构 | 通过 | 空库启动后执行 V1-V4，创建 22 张业务表和 `flyway_schema_history` |

补充结果：

- 后端测试：1 个测试通过，测试库 `vocabulary_learning_test` 由 Flyway 从空库创建。
- 前端 lint：`oxlint` 0 error、1 warning（CSS 副作用导入）；`eslint` 0 error。
- 数据库字符集：`utf8mb4`；排序规则：`utf8mb4_0900_ai_ci`。
- 开发库由 JDBC 的 `createDatabaseIfNotExist=true` 自动创建，随后 Flyway 执行迁移。

## 本次修复内容

1. 填充 `V1`-`V4` Flyway 迁移脚本（原文件均为 0 字节）。
2. 修正后端测试类包名并迁移至 `com.vocab`，测试使用 `test` profile。
3. 填充前端 `main.ts`，新增 `App.vue`、基础样式和 `.oxlintrc.json`，修复损坏的 ESLint 忽略配置。
4. 填充 `deploy/docker-compose.yml`（原文件只有空的 `services:`）。
5. 开发/测试 JDBC URL 对齐 `UTC`，并允许自动建库。
6. 版本号调整为 `0.1.0-SNAPSHOT`，补充 README 和忽略规则。

## 数据库重置说明

修复前 `vocabulary_learning` 库中只有 `flyway_schema_history`（4 条空脚本记录），没有任何业务表。为了让 Flyway 重新执行修复后的脚本，删除了该库并由应用启动时自动重建，没有删除业务数据。

## 与设计书的差异和限制

- Spring Boot 实际版本为 4.2.1（设计书基线 4.2.0）。
- Maven Wrapper 使用 Maven 3.10.2（设计书建议 3.9.x）。
- 本机未安装 Docker，MySQL 使用本机 8.4 服务；`deploy/docker-compose.yml` 已补全，但未做 Docker 运行验证。
- 新增 `word_form` 表以及 `learning_session.version` 字段；部分词库表补充了外键。其余字段按设计书 5.3 执行。
- 阶段一完成时只完成环境骨架；设计书 15.2 中初始化、答题、算法、复习等业务验收项尚未实现。词库读取模块已在阶段三补充，见 [阶段三记录](phase-3-vocabulary-module.md)；学习单元模块已在阶段四补充，见 [阶段四记录](phase-4-learning-session-module.md)。

## 已知待办

1. 安装 Docker Desktop 后验证 `docker compose -f deploy/docker-compose.yml up -d`。
2. 补充算法版本等初始化数据；本地用户已在阶段四通过 V6 预置。
3. 阶段十二测试和修复已完成，设计书阶段一至阶段十二全部完成。
