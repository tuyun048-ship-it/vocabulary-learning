-- V4: 复习计划与复习任务。
-- 字段基准：技术实施设计书 5.3.15 - 5.3.16。

CREATE TABLE review_plan (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    algorithm_version_id CHAR(36) NOT NULL,
    plan_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    generated_at DATETIME(3) NOT NULL,
    plan_data JSON,
    created_at DATETIME(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE review_task (
    id CHAR(36) PRIMARY KEY,
    plan_id CHAR(36) NOT NULL,
    user_word_id CHAR(36) NOT NULL,
    word_id CHAR(36) NOT NULL,
    ability_type VARCHAR(50) NOT NULL,
    scheduled_at DATETIME(3) NOT NULL,
    priority DECIMAL(10,4) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    INDEX idx_review_plan (plan_id),
    INDEX idx_review_schedule (scheduled_at, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
