-- V8: 阶段八算法接口的两个可切换基线实现。
-- 这些实现只用于验证算法接口、版本管理和切换，不是阶段九的正式记忆算法。

INSERT INTO algorithm_version (
    id,
    algorithm_name,
    version,
    parameters,
    status,
    description,
    created_at
) VALUES
(
    '00000000-0000-4000-8000-000000008001',
    'baseline',
    '1.0.0',
    JSON_OBJECT(
        'baseHalfLifeHours', 24,
        'retentionFloor', 0.1,
        'confidenceBase', 0.1,
        'confidencePerAttempt', 0.1
    ),
    'ACTIVE',
    '阶段八接口基线算法：简单正确率与时间衰减，不是最终记忆算法。',
    UTC_TIMESTAMP(3)
),
(
    '00000000-0000-4000-8000-000000008002',
    'conservative',
    '1.0.0',
    JSON_OBJECT(
        'baseHalfLifeHours', 12,
        'retentionFloor', 0.05,
        'confidenceBase', 0.05,
        'confidencePerAttempt', 0.05,
        'maxConfidence', 0.8,
        'recentAttemptWindow', 5
    ),
    'INACTIVE',
    '阶段八接口保守基线算法：只使用最近若干次有效答题，不是最终记忆算法。',
    UTC_TIMESTAMP(3)
);
