# 阶段十四：12 种题型、完整纠错、错题回炉与自动答题流程

## 范围

本阶段按 `F:\单词Daimyo\技术实施设计书.md` 和 `F:\单词Daimyo\单词模块Demo.md` 的题型范围实现 12 种题型，并补齐即时纠错、单元结束错题回炉、3 词关系缓冲随机掉落和少点击答题流程。其他功能暂不处理：

- 不做独立“单词拼写”题；历史 `SPELLING` 题保留但在 V10 中设为 `INACTIVE`。
- 两个听力题（听力配对、听力拼句）当前使用文字模式，不播放音频、不依赖 TTS。
- 不新增发音、图片、首次初始化、真实登录、复习计划与学习单元联动。
- 算法仍为 `adaptive v1.0.0`，不替换算法。

## 12 种题型

| 题型 | 交互 | 基础/掉落 |
| --- | --- | --- |
| 中英词汇配对 `WORD_MATCHING` | 每行中文选择对应英文 | 掉落 |
| 中英词汇配对听力版 `WORD_MATCHING_LISTENING` | 文字模式，选择英文 | 掉落 |
| 中译英词汇选择 `MULTIPLE_CHOICE` | 选择英文单词 | 基础 |
| 词义选择 `MEANING_CHOICE` | 选择中文释义 | 掉落 |
| 中译英键盘填空 `FILL_BLANK` | 输入英文单词 | 基础 |
| 选词填空 `CONTEXT_FILL` | 选择补全句子的单词 | 掉落 |
| 语法多项填空 `GRAMMAR` | 多个空分别选择 | 掉落 |
| 情景对话补全 `DIALOGUE_COMPLETION` | 选择答语 | 掉落 |
| 听力拼句 `LISTENING` | 文字模式，点击词块排序 | 掉落 |
| 英译中句子翻译 `SENTENCE_TRANSLATION` | 选择正确译文 | 掉落 |
| 英译中词块排序 `WORD_BLOCK_ORDERING` | 点击词块排序 | 掉落 |
| 中译英句子输入 `SENTENCE_INPUT` | 输入英文句子 | 掉落 |

当前基础题固定为 `FILL_BLANK + MULTIPLE_CHOICE`，首次学习先首拼；其余 10 种作为关系缓冲掉落题使用。这是本阶段的实现选择，便于在 10 个单词的单元中稳定演示全部 12 种题型。

## 内容与判分

- `Question.questionContent` 保存题目内容，`Question.correctAnswer` 保存答案；接口返回题目时不返回正确答案。
- 选项类使用 `selectedOption`，文本类使用 `answer`，配对类使用 `matches`，多空类使用 `answers`，排序/词块使用 `orderedBlocks`。
- 文本题先归一化大小写、空白和标点；未完全正确时按编辑距离计算完成度。
- 配对题按匹配成功的组数计算完成度，排序题按位置匹配数计算完成度。
- 历史 `SPELLING` 题不再由 `getNextQuestion` 返回；`SpellingHandler` 保留用于兼容旧数据。

## 即时纠错

- 首次学习答错最多重试 **2 次**，复习答错最多重试 **1 次**。
- 第一次提交 `evidenceEligible=true`，后续重试 `evidenceEligible=false`，不参与算法证据。
- `retryAvailable` 随答题结果返回：错误且仍可重试时为 `true`。
- `startQuestion` 的 `retry=true` 触发重试；服务端按会话类型限制次数，不能只靠前端按钮控制。

## 单元结束错题回炉

- `learning_session` 新增 `phase`：`BASE`、`REMEDIAL`。
- 基础阶段完成后调用 `POST /api/v1/learning/sessions/{id}/remedial`。
- 回炉依据当前运行实例中每道题的**最新提交结果**：最新仍错误的题所在单词重新打开，已即时纠正的题不进入回炉。
- 回炉阶段 `getNextQuestion` 只返回当前单词中仍错误的题，且允许自动重新开始；直到该单词没有错误题才允许完成单词。
- 回炉结束后前端显示“所有单词已完成”，再完成整个单元。

## 3 词关系缓冲与随机掉落

新增 5 个关系词：`afternoon`、`teach`、`teaching`、`talk`、`say`（现有 20 + 5 = 25 个词）。

| 组 | 类型 | 词 |
| --- | --- | --- |
| `A001` | SIMILAR | morning / evening / afternoon |
| `A002` | ROOT | teacher / teach / teaching |
| `A003` | SYNONYM | speak / talk / say |
| `A004` | RELATED | question / answer / practice |

- 一个词的基础题全部提交后进入所属关系组缓冲。
- 同一用户、同一组激活词达到 3 个时，从该组当前词的可掉落题型中随机抽一道综合题。
- 题目显示在基础题之后；答对把当前词从缓冲移出，答错保留当前词。
- 缓冲和掉落题分别保存在 `relation_buffer`、`relation_drop`；同一关系组最多触发一次掉落，避免同一单元内无限循环。
- 掉落题的 `relation_drop` 使用 `REQUIRES_NEW` 事务写入，避免基础题耗尽返回 409 时把缓冲写入回滚。
- 第一次学习默认 10 个词排入 apple、afternoon 等前 10 个词，因此“时间相似词”组会在首个单元触发一道语法掉落题；其余组在后续单元触发。

## 少点击流程

- 题目加载后自动 `startQuestion`，不再需要“开始答题”。
- 答对后约 650ms 自动进入下一题。
- 答错后展示结果；有重试机会时约 1400ms 自动进入同一题重试表单。
- 单词题目耗尽后约 800ms 自动完成当前单词并进入下一词。
- 基础阶段结束后自动调用回炉接口；无错题时直接进入完成状态。
- 仍保留“提交答案”“下一题”“再试一次”“完成当前单词”作为手动兜底，自动化定时器在离开页面时清理。

## API 变化

- `POST /api/v1/questions/{id}/start`：`retry` 仍可用，重试上限由会话类型决定。
- `POST /api/v1/questions/{id}/submit`：响应新增 `retryAvailable`。
- `POST /api/v1/learning/sessions/{id}/remedial`：进入错题回炉，返回 `SessionDetailResponse`。
- `GET /api/v1/learning/sessions/{id}`：响应新增 `phase`。
- 新题型题目、25 个词及关系数据由 Flyway `V10` 写入；`V11` 调整 apple 难度，使 apple 保持为首次学习第一个词。

## 数据库

- `V10__expand_question_types_and_relations.sql`：新增 5 个词、相关词义/例句、25 道基础填空题、5 道新词选择题、12 道关系掉落题、关系组/缓冲表；停用历史拼写题；新增 `learning_session.phase`。
- `V11__keep_apple_as_first_word.sql`：将 apple 难度调为 0，保持既有学习入口。
- 当前业务表 26 张，Flyway 版本 v11，单词 25 个。

## 测试与验证

- 后端 51 个测试通过，新增 `QuestionTypeHandlerIntegrationTest`（12 种题型的真实种子题正误判分）、`LearningDropAndRemedialIntegrationTest`（3 词触发/答对移出/答错保留、单元结束错题回炉直到做对）和复习阶段只允许 1 次即时重试的测试。
- 前端 18 个单元测试通过，新增 `question.spec.ts` 覆盖统一答案完整性、请求体和结果展示。
- 端到端脚本覆盖自动开始、首题错误重试、10 词自动答题、关系掉落语法题、自动错题回炉、完成单元和复习/算法页面。
- 原有设置、算法、词库、事件和复习测试仍通过。

## 已知限制

- 听力题仅文字模式。
- 关系组一处掉落只触发一次；答错保留在缓冲但不会在同一单元再次自动掉落，后续由错题回炉处理。
- 基础题目前为填空题 + 选择题，复习与首次学习共用；如果后续需要复习基础题改为词义选择/词块排序，只需调整基础题型筛选。
- 首次纠错与回炉规则依赖“最新提交结果”，第一轮正确后再次错误、或重试后正确的情况按最新结果判断。
