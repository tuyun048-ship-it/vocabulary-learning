-- V10: 12 种题型、关系词与 3 词关系缓冲。
-- 说明：SPELLING 题目保留历史记录但不再参与学习；新增少量关系词和题目。

INSERT INTO word (
    id, spelling, phonetic_uk, phonetic_us, difficulty_level, frequency_level,
    content_version, status, created_at, updated_at
) VALUES
('00000000-0000-4000-8000-000000000021', 'afternoon', '/ˌɑːftəˈnuːn/', '/ˌæftərˈnuːn/', 1, 'HIGH', 1, 'ACTIVE', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000000022', 'teach', '/tiːtʃ/', '/tiːtʃ/', 2, 'HIGH', 1, 'ACTIVE', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000000023', 'teaching', '/ˈtiːtʃɪŋ/', '/ˈtiːtʃɪŋ/', 2, 'HIGH', 1, 'ACTIVE', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000000024', 'talk', '/tɔːk/', '/tɔːk/', 2, 'HIGH', 1, 'ACTIVE', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000000025', 'say', '/seɪ/', '/seɪ/', 2, 'HIGH', 1, 'ACTIVE', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3));

INSERT INTO word_sense (
    id, word_id, meaning_zh, part_of_speech, priority, is_primary, content_version, created_at
) VALUES
('00000000-0000-4000-8000-000000001021', '00000000-0000-4000-8000-000000000021', '下午', 'n.', 1, TRUE, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000001022', '00000000-0000-4000-8000-000000000022', '教；讲授', 'v.', 1, TRUE, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000001023', '00000000-0000-4000-8000-000000000023', '教学', 'n.', 1, TRUE, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000001024', '00000000-0000-4000-8000-000000000024', '交谈；说话', 'v.', 1, TRUE, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000001025', '00000000-0000-4000-8000-000000000025', '说；讲', 'v.', 1, TRUE, 1, UTC_TIMESTAMP(3));

INSERT INTO example_sentence (
    id, word_id, sense_id, sentence_en, sentence_zh, difficulty_level,
    content_version, created_at
) VALUES
('00000000-0000-4000-8000-000000002121', '00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000001021', 'We have a class in the afternoon.', '我们下午有一节课。', 1, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000002122', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000001022', 'I teach English every day.', '我每天教英语。', 1, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000002123', '00000000-0000-4000-8000-000000000023', '00000000-0000-4000-8000-000000001023', 'Teaching is a difficult job.', '教学是一项困难的工作。', 1, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000002124', '00000000-0000-4000-8000-000000000024', '00000000-0000-4000-8000-000000001024', 'Let''s talk about it.', '我们谈谈这件事吧。', 1, 1, UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000002125', '00000000-0000-4000-8000-000000000025', '00000000-0000-4000-8000-000000001025', 'What did you say?', '你说什么？', 1, 1, UTC_TIMESTAMP(3));

-- 历史单词拼写题保留记录，但不再作为学习题目。
UPDATE question SET status = 'INACTIVE' WHERE question_type = 'SPELLING';

-- 新单词的基础选择题。
INSERT INTO question (
    id, word_id, sense_id, question_type, target_ability, difficulty_level,
    question_content, correct_answer, content_version, status, created_at
) VALUES
('00000000-0000-4000-8000-000000004021', '00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000001021', 'MULTIPLE_CHOICE', 'WORD_RECALL', 1, '{"direction":"ZH_TO_EN","prompt":"选择与“下午”对应的英文单词","meaningZh":"下午","options":["afternoon","evening","morning","water"]}', '{"selectedOption":"afternoon"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000004022', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000001022', 'MULTIPLE_CHOICE', 'WORD_RECALL', 2, '{"direction":"ZH_TO_EN","prompt":"选择与“教；讲授”对应的英文单词","meaningZh":"教；讲授","options":["teacher","teach","teaching","talk"]}', '{"selectedOption":"teach"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000004023', '00000000-0000-4000-8000-000000000023', '00000000-0000-4000-8000-000000001023', 'MULTIPLE_CHOICE', 'WORD_RECALL', 2, '{"direction":"ZH_TO_EN","prompt":"选择与“教学”对应的英文单词","meaningZh":"教学","options":["teach","teacher","teaching","school"]}', '{"selectedOption":"teaching"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000004024', '00000000-0000-4000-8000-000000000024', '00000000-0000-4000-8000-000000001024', 'MULTIPLE_CHOICE', 'WORD_RECALL', 2, '{"direction":"ZH_TO_EN","prompt":"选择与“交谈；说话”对应的英文单词","meaningZh":"交谈；说话","options":["say","talk","speak","tell"]}', '{"selectedOption":"talk"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000004025', '00000000-0000-4000-8000-000000000025', '00000000-0000-4000-8000-000000001025', 'MULTIPLE_CHOICE', 'WORD_RECALL', 2, '{"direction":"ZH_TO_EN","prompt":"选择与“说；讲”对应的英文单词","meaningZh":"说；讲","options":["talk","say","speak","tell"]}', '{"selectedOption":"say"}', 1, 'ACTIVE', UTC_TIMESTAMP(3));

-- 基础首拼题：全部 25 个单词，每种一个【中译英键盘填空】。
INSERT INTO question (
    id, word_id, sense_id, question_type, target_ability, difficulty_level,
    question_content, correct_answer, content_version, status, created_at
) VALUES
('00000000-0000-4000-8000-000000006001', '00000000-0000-4000-8000-000000000001', '00000000-0000-4000-8000-000000001001', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我每天吃一个苹果。","sentenceEn":"I eat an ____ every day.","meaningZh":"苹果","firstLetter":"a","letterCount":5}', '{"answer":"apple"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006002', '00000000-0000-4000-8000-000000000002', '00000000-0000-4000-8000-000000001002', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"这本书很有趣。","sentenceEn":"This ____ is very interesting.","meaningZh":"书；书本","firstLetter":"b","letterCount":4}', '{"answer":"book"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006003', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000001003', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"请给我一杯水。","sentenceEn":"Please give me a glass of ____.","meaningZh":"水","firstLetter":"w","letterCount":5}', '{"answer":"water"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006004', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000001004', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我的学校离家很近。","sentenceEn":"My ____ is near my home.","meaningZh":"学校","firstLetter":"s","letterCount":6}', '{"answer":"school"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006005', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000001005', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"她是我最好的朋友。","sentenceEn":"She is my best ____.","meaningZh":"朋友","firstLetter":"f","letterCount":6}', '{"answer":"friend"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006006', '00000000-0000-4000-8000-000000000006', '00000000-0000-4000-8000-000000001006', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我爱我的家人。","sentenceEn":"I love my ____.","meaningZh":"家庭；家人","firstLetter":"f","letterCount":6}', '{"answer":"family"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006007', '00000000-0000-4000-8000-000000000007', '00000000-0000-4000-8000-000000001007', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我们的老师非常和蔼。","sentenceEn":"Our ____ is very kind.","meaningZh":"教师；老师","firstLetter":"t","letterCount":7}', '{"answer":"teacher"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006008', '00000000-0000-4000-8000-000000000008', '00000000-0000-4000-8000-000000001008', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"他是个好学生。","sentenceEn":"He is a good ____.","meaningZh":"学生","firstLetter":"s","letterCount":7}', '{"answer":"student"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006009', '00000000-0000-4000-8000-000000000009', '00000000-0000-4000-8000-000000001009', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我早上起得很早。","sentenceEn":"I get up early in the ____.","meaningZh":"早晨；上午","firstLetter":"m","letterCount":7}', '{"answer":"morning"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006010', '00000000-0000-4000-8000-000000000010', '00000000-0000-4000-8000-000000001010', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我们晚上经常散步。","sentenceEn":"We often take a walk in the ____.","meaningZh":"傍晚；晚上","firstLetter":"e","letterCount":7}', '{"answer":"evening"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006011', '00000000-0000-4000-8000-000000000011', '00000000-0000-4000-8000-000000001011', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"春天的花园很美。","sentenceEn":"The garden is ____ in spring.","meaningZh":"美丽的；漂亮的","firstLetter":"b","letterCount":9}', '{"answer":"beautiful"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006012', '00000000-0000-4000-8000-000000000012', '00000000-0000-4000-8000-000000001012', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"学好英语很重要。","sentenceEn":"It is ____ to learn English well.","meaningZh":"重要的","firstLetter":"i","letterCount":9}', '{"answer":"important"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006013', '00000000-0000-4000-8000-000000000013', '00000000-0000-4000-8000-000000001013', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我记得你的名字。","sentenceEn":"I ____ your name.","meaningZh":"记得；想起","firstLetter":"r","letterCount":8}', '{"answer":"remember"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006014', '00000000-0000-4000-8000-000000000014', '00000000-0000-4000-8000-000000001014', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"熟能生巧。","sentenceEn":"____ makes perfect.","meaningZh":"练习；实践","firstLetter":"p","letterCount":8}', '{"answer":"practice"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006015', '00000000-0000-4000-8000-000000000015', '00000000-0000-4000-8000-000000001015', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"英语是一门有用的语言。","sentenceEn":"English is a useful ____.","meaningZh":"语言","firstLetter":"l","letterCount":8}', '{"answer":"language"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006016', '00000000-0000-4000-8000-000000000016', '00000000-0000-4000-8000-000000001016', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我可以问你一个问题吗？","sentenceEn":"May I ask you a ____?","meaningZh":"问题","firstLetter":"q","letterCount":8}', '{"answer":"question"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006017', '00000000-0000-4000-8000-000000000017', '00000000-0000-4000-8000-000000001017', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我不知道答案。","sentenceEn":"I don''t know the ____.","meaningZh":"回答；答案","firstLetter":"a","letterCount":6}', '{"answer":"answer"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006018', '00000000-0000-4000-8000-000000000018', '00000000-0000-4000-8000-000000001018', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"认真听老师讲。","sentenceEn":"____ to the teacher carefully.","meaningZh":"听；倾听","firstLetter":"l","letterCount":6}', '{"answer":"listen"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006019', '00000000-0000-4000-8000-000000000019', '00000000-0000-4000-8000-000000001019', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"请说慢一点。","sentenceEn":"Please ____ slowly.","meaningZh":"说；讲；发言","firstLetter":"s","letterCount":5}', '{"answer":"speak"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006020', '00000000-0000-4000-8000-000000000020', '00000000-0000-4000-8000-000000001020', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我想环游世界。","sentenceEn":"I want to ____ around the world.","meaningZh":"旅行","firstLetter":"t","letterCount":6}', '{"answer":"travel"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006021', '00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000001021', 'FILL_BLANK', 'SPELLING', 1, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我们下午有一节课。","sentenceEn":"We have a class in the ____.","meaningZh":"下午","firstLetter":"a","letterCount":9}', '{"answer":"afternoon"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006022', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000001022', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我每天教英语。","sentenceEn":"I ____ English every day.","meaningZh":"教；讲授","firstLetter":"t","letterCount":5}', '{"answer":"teach"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006023', '00000000-0000-4000-8000-000000000023', '00000000-0000-4000-8000-000000001023', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"教学是一项困难的工作。","sentenceEn":"____ is a difficult job.","meaningZh":"教学","firstLetter":"t","letterCount":8}', '{"answer":"teaching"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006024', '00000000-0000-4000-8000-000000000024', '00000000-0000-4000-8000-000000001024', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"我们谈谈这件事吧。","sentenceEn":"Let''s ____ about it.","meaningZh":"交谈；说话","firstLetter":"t","letterCount":4}', '{"answer":"talk"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000006025', '00000000-0000-4000-8000-000000000025', '00000000-0000-4000-8000-000000001025', 'FILL_BLANK', 'SPELLING', 2, '{"direction":"ZH_TO_EN","prompt":"根据中文和英文句子填空","sentenceZh":"你说什么？","sentenceEn":"What did you ____?","meaningZh":"说；讲","firstLetter":"s","letterCount":3}', '{"answer":"say"}', 1, 'ACTIVE', UTC_TIMESTAMP(3));

-- 关系掉落题：每个关系词至少一道综合题。
INSERT INTO question (
    id, word_id, sense_id, question_type, target_ability, difficulty_level,
    question_content, correct_answer, content_version, status, created_at
) VALUES
('00000000-0000-4000-8000-000000007001', '00000000-0000-4000-8000-000000000009', '00000000-0000-4000-8000-000000001009', 'GRAMMAR', 'GRAMMAR', 2, '{"prompt":"选择正确的词形补全句子","blanks":[{"sentence":"He ____ home late yesterday.","options":["came","coming","comes","come"]},{"sentence":"She ____ to school by bus every day.","options":["come","comes","came","coming"]},{"sentence":"They ____ English now.","options":["learn","learns","learned","learning"]}]}', '{"answers":["came","comes","learn"]}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007002', '00000000-0000-4000-8000-000000000010', '00000000-0000-4000-8000-000000001010', 'DIALOGUE_COMPLETION', 'CONTEXT_USAGE', 2, '{"prompt":"选择正确的答语补全对话","dialogue":[{"role":"A","text":"When does our flight land?"},{"role":"B","text":"____"}],"options":["We''ll be in New York in forty minutes.","I like apples.","She is a teacher.","It is a nice day."]}', '{"selectedOption":"We''ll be in New York in forty minutes."}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007003', '00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000001021', 'CONTEXT_FILL', 'CONTEXT_USAGE', 1, '{"prompt":"选择正确的单词补全句子","sentence":"We have a class in the ____.","options":["afternoon","morning","evening","night"]}', '{"selectedOption":"afternoon"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007004', '00000000-0000-4000-8000-000000000007', '00000000-0000-4000-8000-000000001007', 'SENTENCE_TRANSLATION', 'SENTENCE_TRANSLATION', 1, '{"prompt":"选择正确的译文","sentenceEn":"Our teacher is very kind.","options":["我们的老师非常和蔼。","我们的学校离家很近。","他是个好学生。","她是我最好的朋友。"]}', '{"selectedOption":"我们的老师非常和蔼。"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007005', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000001022', 'WORD_BLOCK_ORDERING', 'SENTENCE_TRANSLATION', 2, '{"prompt":"按正确顺序排列中文词块","sentenceEn":"I teach English every day.","blocks":["我","每天","教","英语。","说"]}', '{"orderedBlocks":["我","每天","教","英语。"]}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007006', '00000000-0000-4000-8000-000000000023', '00000000-0000-4000-8000-000000001023', 'SENTENCE_INPUT', 'SENTENCE_TRANSLATION', 2, '{"prompt":"请用英文写出这个句子","sentenceZh":"教学是一项困难的工作。"}', '{"answer":"Teaching is a difficult job."}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007007', '00000000-0000-4000-8000-000000000019', '00000000-0000-4000-8000-000000001019', 'LISTENING', 'LISTENING', 2, '{"mode":"TEXT","prompt":"把词块排成完整句子","audioText":"Please speak slowly.","blocks":["Please","speak","slowly.","listen"]}', '{"orderedBlocks":["Please","speak","slowly."]}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007008', '00000000-0000-4000-8000-000000000024', '00000000-0000-4000-8000-000000001024', 'WORD_MATCHING', 'WORD_RECALL', 2, '{"prompt":"把中文和英文配对","pairs":[{"left":"交谈","right":"talk"},{"left":"说","right":"say"},{"left":"听","right":"listen"}]}', '{"matches":{"交谈":"talk","说":"say","听":"listen"}}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007009', '00000000-0000-4000-8000-000000000025', '00000000-0000-4000-8000-000000001025', 'WORD_MATCHING_LISTENING', 'LISTENING', 2, '{"mode":"TEXT","prompt":"把听力文本和中文配对（文字模式）","pairs":[{"left":"说","right":"say"},{"left":"交谈","right":"talk"},{"left":"听","right":"listen"}]}', '{"matches":{"说":"say","交谈":"talk","听":"listen"}}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007010', '00000000-0000-4000-8000-000000000017', '00000000-0000-4000-8000-000000001017', 'MEANING_CHOICE', 'MEANING_RECOGNITION', 2, '{"prompt":"选择“answer”的中文释义","word":"answer","options":["回答；答案","问题","练习","记得"]}', '{"selectedOption":"回答；答案"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007011', '00000000-0000-4000-8000-000000000016', '00000000-0000-4000-8000-000000001016', 'SENTENCE_TRANSLATION', 'SENTENCE_TRANSLATION', 2, '{"prompt":"选择正确的译文","sentenceEn":"May I ask you a question?","options":["我可以问你一个问题吗？","请回答我的问题。","我不知道答案。","我们谈谈这件事吧。"]}', '{"selectedOption":"我可以问你一个问题吗？"}', 1, 'ACTIVE', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-000000007012', '00000000-0000-4000-8000-000000000014', '00000000-0000-4000-8000-000000001014', 'CONTEXT_FILL', 'CONTEXT_USAGE', 2, '{"prompt":"选择正确的单词补全句子","sentence":"____ makes perfect.","options":["Practice","Book","Water","Travel"]}', '{"selectedOption":"Practice"}', 1, 'ACTIVE', UTC_TIMESTAMP(3));

-- 关系词与 3 词关系缓冲。
CREATE TABLE word_relation_group (
    id CHAR(36) PRIMARY KEY,
    relation_type VARCHAR(30) NOT NULL,
    label VARCHAR(100),
    created_at DATETIME(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE word_relation_member (
    id CHAR(36) PRIMARY KEY,
    group_id CHAR(36) NOT NULL,
    word_id CHAR(36) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_relation_member (group_id, word_id),
    INDEX idx_relation_member_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE relation_buffer (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    group_id CHAR(36) NOT NULL,
    word_id CHAR(36) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_relation_buffer (user_id, group_id, word_id),
    INDEX idx_relation_buffer_group (user_id, group_id, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE relation_drop (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    session_id CHAR(36) NOT NULL,
    group_id CHAR(36) NOT NULL,
    target_word_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    INDEX idx_relation_drop_group (user_id, group_id),
    INDEX idx_relation_drop_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO word_relation_group (id, relation_type, label, created_at) VALUES
('00000000-0000-4000-8000-00000000A001', 'SIMILAR', '时间相似词', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000A002', 'ROOT', 'teach 词根', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000A003', 'SYNONYM', '说/讲', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000A004', 'RELATED', '学习相关', UTC_TIMESTAMP(3));

INSERT INTO word_relation_member (id, group_id, word_id, created_at) VALUES
('00000000-0000-4000-8000-00000000B001', '00000000-0000-4000-8000-00000000A001', '00000000-0000-4000-8000-000000000009', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B002', '00000000-0000-4000-8000-00000000A001', '00000000-0000-4000-8000-000000000010', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B003', '00000000-0000-4000-8000-00000000A001', '00000000-0000-4000-8000-000000000021', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B004', '00000000-0000-4000-8000-00000000A002', '00000000-0000-4000-8000-000000000007', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B005', '00000000-0000-4000-8000-00000000A002', '00000000-0000-4000-8000-000000000022', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B006', '00000000-0000-4000-8000-00000000A002', '00000000-0000-4000-8000-000000000023', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B007', '00000000-0000-4000-8000-00000000A003', '00000000-0000-4000-8000-000000000019', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B008', '00000000-0000-4000-8000-00000000A003', '00000000-0000-4000-8000-000000000024', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B009', '00000000-0000-4000-8000-00000000A003', '00000000-0000-4000-8000-000000000025', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B010', '00000000-0000-4000-8000-00000000A004', '00000000-0000-4000-8000-000000000016', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B011', '00000000-0000-4000-8000-00000000A004', '00000000-0000-4000-8000-000000000017', UTC_TIMESTAMP(3)),
('00000000-0000-4000-8000-00000000B012', '00000000-0000-4000-8000-00000000A004', '00000000-0000-4000-8000-000000000014', UTC_TIMESTAMP(3));

-- 后续错题回炉阶段使用。
ALTER TABLE learning_session ADD COLUMN phase VARCHAR(30) NOT NULL DEFAULT 'BASE' AFTER status;
