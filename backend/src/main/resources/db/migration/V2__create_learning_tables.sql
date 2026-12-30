-- V2: 学习、事件、题目与系统表。
-- 字段基准：技术实施设计书 5.3.5 - 5.3.11；answer_option、user_setting、idempotency_record 按 5.2 表清单补全。

CREATE TABLE user_word (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    word_id CHAR(36) NOT NULL,
    learning_status VARCHAR(30) NOT NULL,
    first_seen_at DATETIME(3),
    last_seen_at DATETIME(3),
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_user_word (user_id, word_id),
    INDEX idx_user_word_status (user_id, learning_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE learning_session (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    session_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    started_at DATETIME(3),
    ended_at DATETIME(3),
    last_active_at DATETIME(3),
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    INDEX idx_session_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE session_word (
    id CHAR(36) PRIMARY KEY,
    session_id CHAR(36) NOT NULL,
    word_id CHAR(36) NOT NULL,
    sequence_no INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    started_at DATETIME(3),
    completed_at DATETIME(3),
    UNIQUE KEY uk_session_sequence (session_id, sequence_no),
    INDEX idx_session_word (session_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE session_run (
    id CHAR(36) PRIMARY KEY,
    session_id CHAR(36) NOT NULL,
    run_number INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    started_at DATETIME(3) NOT NULL,
    ended_at DATETIME(3),
    restart_reason VARCHAR(100),
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_session_run (session_id, run_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE learning_event (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    session_id CHAR(36),
    session_run_id CHAR(36),
    word_id CHAR(36),
    event_type VARCHAR(50) NOT NULL,
    occurred_at DATETIME(3) NOT NULL,
    event_data JSON,
    validity VARCHAR(30) NOT NULL DEFAULT 'VALID',
    created_at DATETIME(3) NOT NULL,
    INDEX idx_event_user_time (user_id, occurred_at),
    INDEX idx_event_session (session_id),
    INDEX idx_event_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE question (
    id CHAR(36) PRIMARY KEY,
    word_id CHAR(36) NOT NULL,
    sense_id CHAR(36),
    question_type VARCHAR(50) NOT NULL,
    target_ability VARCHAR(50) NOT NULL,
    difficulty_level TINYINT NOT NULL,
    question_content JSON NOT NULL,
    correct_answer JSON NOT NULL,
    content_version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL,
    INDEX idx_question_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE answer_option (
    id CHAR(36) PRIMARY KEY,
    question_id CHAR(36) NOT NULL,
    option_key VARCHAR(50) NOT NULL,
    option_content JSON NOT NULL,
    sort_order INT NOT NULL DEFAULT 1,
    is_correct BOOLEAN,
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_answer_option_question FOREIGN KEY (question_id) REFERENCES question (id),
    UNIQUE KEY uk_answer_option (question_id, option_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE question_attempt (
    id CHAR(36) PRIMARY KEY,
    session_id CHAR(36) NOT NULL,
    session_run_id CHAR(36) NOT NULL,
    session_word_id CHAR(36),
    question_id CHAR(36) NOT NULL,
    word_id CHAR(36) NOT NULL,
    sense_id CHAR(36),
    question_type VARCHAR(50) NOT NULL,
    target_ability VARCHAR(50) NOT NULL,
    difficulty_level TINYINT NOT NULL,
    answer_content JSON,
    correct_answer JSON,
    is_correct BOOLEAN,
    error_type VARCHAR(50),
    completion_rate DECIMAL(5,4),
    active_duration_ms BIGINT,
    status VARCHAR(30) NOT NULL,
    evidence_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    started_at DATETIME(3),
    submitted_at DATETIME(3),
    created_at DATETIME(3) NOT NULL,
    INDEX idx_attempt_word (word_id),
    INDEX idx_attempt_session (session_id),
    INDEX idx_attempt_ability (word_id, target_ability)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE user_setting (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    setting_key VARCHAR(100) NOT NULL,
    setting_value JSON,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_user_setting (user_id, setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE idempotency_record (
    id CHAR(36) PRIMARY KEY,
    idempotency_key VARCHAR(128) NOT NULL,
    request_type VARCHAR(50) NOT NULL,
    request_hash VARCHAR(64),
    status VARCHAR(30) NOT NULL DEFAULT 'PROCESSING',
    response_data JSON,
    created_at DATETIME(3) NOT NULL,
    completed_at DATETIME(3),
    expires_at DATETIME(3),
    UNIQUE KEY uk_idempotency (request_type, idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
