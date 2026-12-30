-- V1: 词库与用户核心表。
-- 字段基准：技术实施设计书 5.3.1 - 5.3.4，并补充 Demo 所需的词形、图片、发音资源表。

CREATE TABLE word (
    id CHAR(36) PRIMARY KEY,
    spelling VARCHAR(100) NOT NULL,
    phonetic_uk VARCHAR(100),
    phonetic_us VARCHAR(100),
    difficulty_level TINYINT DEFAULT 1,
    frequency_level VARCHAR(30),
    content_version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_word_spelling (spelling)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE word_sense (
    id CHAR(36) PRIMARY KEY,
    word_id CHAR(36) NOT NULL,
    meaning_zh VARCHAR(500) NOT NULL,
    part_of_speech VARCHAR(50),
    priority INT NOT NULL DEFAULT 1,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    content_version INT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_sense_word FOREIGN KEY (word_id) REFERENCES word (id),
    INDEX idx_sense_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE word_form (
    id CHAR(36) PRIMARY KEY,
    word_id CHAR(36) NOT NULL,
    form VARCHAR(100) NOT NULL,
    form_type VARCHAR(30),
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_word_form_word FOREIGN KEY (word_id) REFERENCES word (id),
    UNIQUE KEY uk_word_form (word_id, form)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE example_sentence (
    id CHAR(36) PRIMARY KEY,
    word_id CHAR(36) NOT NULL,
    sense_id CHAR(36),
    sentence_en TEXT NOT NULL,
    sentence_zh TEXT,
    difficulty_level TINYINT NOT NULL DEFAULT 1,
    content_version INT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_example_word FOREIGN KEY (word_id) REFERENCES word (id),
    CONSTRAINT fk_example_sense FOREIGN KEY (sense_id) REFERENCES word_sense (id),
    INDEX idx_example_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE word_image (
    id CHAR(36) PRIMARY KEY,
    word_id CHAR(36) NOT NULL,
    image_url VARCHAR(1000) NOT NULL,
    alt_text VARCHAR(255),
    priority INT NOT NULL DEFAULT 1,
    content_version INT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_word_image_word FOREIGN KEY (word_id) REFERENCES word (id),
    INDEX idx_word_image_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE pronunciation (
    id CHAR(36) PRIMARY KEY,
    word_id CHAR(36) NOT NULL,
    accent VARCHAR(10) NOT NULL,
    audio_url VARCHAR(1000) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_pronunciation_word FOREIGN KEY (word_id) REFERENCES word (id),
    UNIQUE KEY uk_pronunciation (word_id, accent)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE app_user (
    id CHAR(36) PRIMARY KEY,
    username VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_app_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
