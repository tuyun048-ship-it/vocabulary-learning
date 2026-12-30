-- V9: 阶段九第一版自适应记忆算法。
-- 保持阶段八的 baseline / conservative 版本和结果不变，将 adaptive 设为当前算法。

UPDATE algorithm_version
SET status = 'INACTIVE'
WHERE status = 'ACTIVE';

INSERT INTO algorithm_version (
    id,
    algorithm_name,
    version,
    parameters,
    status,
    description,
    created_at
) VALUES (
    '00000000-0000-4000-8000-000000009001',
    'adaptive',
    '1.0.0',
    JSON_OBJECT(
        'minInitialHalfLifeHours', 0.75,
        'maxInitialHalfLifeHours', 240,
        'minHalfLifeHours', 0.1667,
        'maxHalfLifeHours', 8760,
        'referenceDurationMs', 8000,
        'adaptivity', 0.8,
        'confidenceScale', 3.0,
        'targetRetention', 0.9,
        'priorityHorizonHours', 24.0
    ),
    'ACTIVE',
    '第一版自适应记忆算法：R=2^(-Δ/H)，结合完成度、响应速度和预测保持率调整半衰期。',
    UTC_TIMESTAMP(3)
);
