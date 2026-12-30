-- V3: 记忆算法版本、结果与当前状态。
-- 字段基准：技术实施设计书 5.3.12 - 5.3.14。

CREATE TABLE algorithm_version (
    id CHAR(36) PRIMARY KEY,
    algorithm_name VARCHAR(100) NOT NULL,
    version VARCHAR(50) NOT NULL,
    parameters JSON,
    status VARCHAR(30) NOT NULL,
    description TEXT,
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_algorithm_version (algorithm_name, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE algorithm_result (
    id CHAR(36) PRIMARY KEY,
    user_word_id CHAR(36) NOT NULL,
    algorithm_version_id CHAR(36) NOT NULL,
    ability_type VARCHAR(50) NOT NULL,
    predicted_retention DECIMAL(8,6),
    half_life DECIMAL(12,4),
    confidence DECIMAL(8,6),
    calculated_at DATETIME(3) NOT NULL,
    input_event_cursor VARCHAR(100),
    result_data JSON,
    INDEX idx_result_word (user_word_id),
    INDEX idx_result_version (algorithm_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE memory_state (
    id CHAR(36) PRIMARY KEY,
    user_word_id CHAR(36) NOT NULL,
    ability_type VARCHAR(50) NOT NULL,
    algorithm_version_id CHAR(36) NOT NULL,
    current_result_id CHAR(36),
    last_tested_at DATETIME(3),
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_memory_state (user_word_id, ability_type, algorithm_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
