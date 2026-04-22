-- ---------------------------------------------------------
-- Spring Boot 初始化脚本 (MySQL 版)
-- ---------------------------------------------------------

-- 1. 用户表
CREATE TABLE IF NOT EXISTS users
(
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    email         VARCHAR(191) NOT NULL UNIQUE,
    display_name  VARCHAR(128) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    avatar_path   VARCHAR(512),
    status        VARCHAR(32)  NOT NULL DEFAULT 'active',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 2. 项目表
CREATE TABLE IF NOT EXISTS projects
(
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_code VARCHAR(64)  NOT NULL UNIQUE,
    name         VARCHAR(255) NOT NULL,
    description  TEXT,
    created_by   BIGINT       NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_projects_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    -- 原 idx_projects_created_by
    INDEX idx_projects_created_by (created_by)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 3. 项目成员表
CREATE TABLE IF NOT EXISTS project_members
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT      NOT NULL,
    user_id     BIGINT      NOT NULL,
    member_role VARCHAR(32) NOT NULL DEFAULT 'editor',
    joined_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_project_members_project_user UNIQUE (project_id, user_id),
    CONSTRAINT fk_project_members_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_members_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- 原 idx_project_members_user_id
    INDEX idx_project_members_user_id (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 4. 论文表
CREATE TABLE IF NOT EXISTS papers
(
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id        BIGINT       NOT NULL,
    title             VARCHAR(512) NOT NULL,
    category          VARCHAR(128),
    authors_text      VARCHAR(1024),
    abstract_text     TEXT,
    source_url        VARCHAR(1024),
    doi               VARCHAR(255),
    publication_year  INT,
    original_filename VARCHAR(255),
    storage_path      VARCHAR(512),
    media_type        VARCHAR(128),
    file_size         BIGINT,
    content_text      LONGTEXT,
    uploaded_by       BIGINT       NOT NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_papers_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_papers_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id),
    -- 原 idx_papers_project_id 和 idx_papers_uploaded_by
    INDEX idx_papers_project_id (project_id),
    INDEX idx_papers_uploaded_by (uploaded_by)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 5. 论文评论表
CREATE TABLE IF NOT EXISTS paper_comments
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT    NOT NULL,
    paper_id   BIGINT    NOT NULL,
    user_id    BIGINT    NOT NULL,
    content    TEXT      NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_paper_comments_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_paper_comments_paper FOREIGN KEY (paper_id) REFERENCES papers (id) ON DELETE CASCADE,
    CONSTRAINT fk_paper_comments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- 原 idx_paper_comments_project_id 和 idx_paper_comments_paper_id
    INDEX idx_paper_comments_project_id (project_id),
    INDEX idx_paper_comments_paper_id (paper_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 6. 论文查看事件表
CREATE TABLE IF NOT EXISTS paper_view_events
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT    NOT NULL,
    paper_id   BIGINT    NOT NULL,
    user_id    BIGINT    NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_paper_view_events_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_paper_view_events_paper FOREIGN KEY (paper_id) REFERENCES papers (id) ON DELETE CASCADE,
    CONSTRAINT fk_paper_view_events_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- 原 idx_paper_view_events_project_id 和 idx_paper_view_events_user_id
    INDEX idx_paper_view_events_project_id (project_id),
    INDEX idx_paper_view_events_user_id (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 7. 提问事件表
CREATE TABLE IF NOT EXISTS question_events
(
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id    BIGINT      NOT NULL,
    paper_id      BIGINT,
    user_id       BIGINT      NOT NULL,
    tool_name     VARCHAR(64) NOT NULL,
    question_text TEXT,
    created_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_question_events_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_question_events_paper FOREIGN KEY (paper_id) REFERENCES papers (id) ON DELETE SET NULL,
    CONSTRAINT fk_question_events_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- 原 idx_question_events_project_id 和 idx_question_events_user_id
    INDEX idx_question_events_project_id (project_id),
    INDEX idx_question_events_user_id (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 8. 聊天会话表
CREATE TABLE IF NOT EXISTS chat_sessions
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id      BIGINT,
    user_id         BIGINT       NOT NULL,
    title           VARCHAR(255) NOT NULL,
    model_name      VARCHAR(128),
    session_status  VARCHAR(32)  NOT NULL DEFAULT 'active',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_message_at TIMESTAMP    NULL,
    CONSTRAINT fk_chat_sessions_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE SET NULL,
    CONSTRAINT fk_chat_sessions_user FOREIGN KEY (user_id) REFERENCES users (id),
    -- 原 idx_chat_sessions_user_id
    INDEX idx_chat_sessions_user_id (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- 9. 聊天消息表
CREATE TABLE IF NOT EXISTS chat_messages
(
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id     BIGINT      NOT NULL,
    message_seq    INT         NOT NULL,
    role           VARCHAR(32) NOT NULL,
    content        LONGTEXT    NOT NULL,
    message_status VARCHAR(32) NOT NULL DEFAULT 'completed',
    token_count    INT,
    created_at     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_chat_messages_session_seq UNIQUE (session_id, message_seq),
    CONSTRAINT fk_chat_messages_session FOREIGN KEY (session_id) REFERENCES chat_sessions (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
