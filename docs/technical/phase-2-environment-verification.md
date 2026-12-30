# 阶段二：MySQL 与 Flyway 验证记录

- 日期：2026-12-26
- 范围：技术实施设计书阶段二“MySQL 和 Flyway”，验收目标“数据库可以自动创建”
- MySQL：8.4.13（本机 Windows 服务，127.0.0.1:3306）
- 数据库：`vocabulary_learning`
- 字符集：`utf8mb4`
- 排序规则：`utf8mb4_0900_ai_ci`
- 连接配置：默认 `root` / `123456`，可通过 `DB_USERNAME`、`DB_PASSWORD` 覆盖

> 本记录在阶段十完成后更新。阶段二当时建立的是 22 张业务表；后续 V5-V9 是数据迁移，不改变表结构。阶段十复用 V4 创建的复习表，没有新增迁移。

## 迁移脚本

| 脚本 | 内容 |
| --- | --- |
| `V1__create_core_tables.sql` | 词库与用户核心表：`word`、`word_sense`、`word_form`、`example_sentence`、`word_image`、`pronunciation`、`app_user` |
| `V2__create_learning_tables.sql` | 学习、事件、题目、系统表：`user_word`、`learning_session`、`session_word`、`session_run`、`learning_event`、`question`、`answer_option`、`question_attempt`、`user_setting`、`idempotency_record` |
| `V3__create_algorithm_tables.sql` | 算法表：`algorithm_version`、`algorithm_result`、`memory_state` |
| `V4__create_review_tables.sql` | 复习表：`review_plan`、`review_task` |
| `V5__seed_initial_vocabulary.sql` | 初始词库：20 个单词、26 条词义、25 条例句、10 条词形 |
| `V6__seed_local_user.sql` | Demo 本地用户，用户名 `local` |
| `V7__seed_questions.sql` | 初始题目：40 道题（20 道选择题、20 道拼写题） |
| `V8__seed_algorithm_versions.sql` | 阶段八算法版本：`baseline` 和 `conservative` 两个可切换基线版本 |
| `V9__seed_adaptive_memory_algorithm.sql` | 阶段九第一版记忆算法：`adaptive`，设为当前算法 |

V1-V4 共创建 22 张业务表；Flyway 另外创建 `flyway_schema_history`。

## 验证结果

| 验证项 | 结果 | 证据 |
| --- | --- | --- |
| MySQL 8.4 可连接 | 通过 | `SELECT VERSION()` 返回 8.4.13 |
| 数据库字符集/排序规则 | 通过 | `utf8mb4` / `utf8mb4_0900_ai_ci` |
| 空库自动创建数据库 | 通过 | 开发/测试 JDBC URL 使用 `createDatabaseIfNotExist=true` |
| Flyway 从空库执行迁移 | 通过 | 删除 `vocabulary_learning_test` 后运行测试，Flyway 从 `<< Empty Schema >>` 依次执行 V1-V9 |
| 22 张业务表 | 通过 | `information_schema.TABLES` 查询，排除 `flyway_schema_history` 后为 22 张 |
| 迁移历史 | 通过 | `flyway_schema_history` 成功记录 9 条，当前版本 v9 |
| JPA 表结构校验 | 通过 | `spring.jpa.hibernate.ddl-auto: validate`，Spring Boot 启动成功 |
| 迁移脚本锁定 | 通过 | 历史脚本校验和校验成功，不修改已执行脚本 |

最近一次从空库验证的命令：

```powershell
# 仅删除测试库，开发库不受影响
mysql -h 127.0.0.1 -u root -p -e "DROP DATABASE IF EXISTS vocabulary_learning_test;"
cd D:\Java666\vocabulary-learning\backend
.\mvnw.cmd -B test
```

测试日志显示：

```text
Current version of schema `vocabulary_learning_test`: << Empty Schema >>
Migrating schema `vocabulary_learning_test` to version "1 - create core tables"
...
Migrating schema `vocabulary_learning_test` to version "6 - seed local user"
Migrating schema `vocabulary_learning_test` to version "7 - seed questions"
Migrating schema `vocabulary_learning_test` to version "8 - seed algorithm versions"
Migrating schema `vocabulary_learning_test` to version "9 - seed adaptive memory algorithm"
Successfully applied 9 migrations to schema `vocabulary_learning_test`, now at version v9
```

## 说明与限制

- Flyway 负责创建和升级**表结构**；`vocabulary_learning` 数据库本身由 MySQL（Docker 的 `MYSQL_DATABASE`）或 JDBC 的 `createDatabaseIfNotExist=true` 创建。Flyway 不会凭空创建数据库。
- 本机没有安装 Docker，`deploy/docker-compose.yml` 已按设计书补全，但容器启动路径未做运行验证；当前使用的是本机 MySQL 8.4 服务。
- 开发库重建只用于开发阶段。正式环境不使用删除数据库或自动降级脚本，只通过新的 Flyway 迁移向前修复。
- 应用层使用 UTC 写时间，开发/测试连接串已设置 `serverTimezone=UTC`。
- 阶段七将 JVM 默认时区固定为 UTC，避免 JDBC 驱动对 `LocalDateTime` 再次换算；数据库实际存储 UTC 时间。
- 阶段八新增 V8 只预置算法版本数据；阶段九新增 V9 只预置第一版记忆算法版本；算法表仍使用 V3 创建的 3 张表。
- 阶段十没有新增迁移，直接使用 V4 创建的 `review_plan`、`review_task`。
- 阶段十一为前端整合，没有新增数据库迁移。
- 阶段十二为测试和修复，没有新增数据库迁移。
- 测试需要本机 MySQL 运行，并通过 `DB_USERNAME`/`DB_PASSWORD` 提供可用的数据库账号。
