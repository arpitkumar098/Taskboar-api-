-- =====================================================================
-- V1__init_schema.sql — TaskBoard API initial database schema
-- Creates all 14 tables with indexes, constraints, and enums
-- =====================================================================

-- ==================== USERS ====================
CREATE TABLE IF NOT EXISTS users (
    id              VARCHAR(36) PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    name            VARCHAR(100) NOT NULL,
    avatar          VARCHAR(500),
    token_version   INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email ON users(email);

-- ==================== REFRESH TOKENS ====================
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id          VARCHAR(36) PRIMARY KEY,
    token       VARCHAR(255) NOT NULL UNIQUE,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expires_at  TIMESTAMP NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_token ON refresh_tokens(token);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);

-- ==================== WORKSPACES ====================
CREATE TABLE IF NOT EXISTS workspaces (
    id          VARCHAR(36) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    owner_id    VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_workspaces_owner ON workspaces(owner_id);

-- ==================== WORKSPACE MEMBERS ====================
CREATE TABLE IF NOT EXISTS workspace_members (
    id              VARCHAR(36) PRIMARY KEY,
    workspace_id    VARCHAR(36) NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    user_id         VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role            VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    joined_at       TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_workspace_member UNIQUE (workspace_id, user_id)
);

CREATE INDEX idx_workspace_members_user ON workspace_members(user_id);

-- ==================== BOARDS ====================
CREATE TABLE IF NOT EXISTS boards (
    id              VARCHAR(36) PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    description     VARCHAR(500),
    workspace_id    VARCHAR(36) NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_boards_workspace ON boards(workspace_id);

-- ==================== COLUMNS ====================
CREATE TABLE IF NOT EXISTS board_columns (
    id          VARCHAR(36) PRIMARY KEY,
    name        VARCHAR(50) NOT NULL,
    position    INTEGER NOT NULL DEFAULT 0,
    board_id    VARCHAR(36) NOT NULL REFERENCES boards(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_columns_board ON board_columns(board_id);

-- ==================== CARDS ====================
CREATE TABLE IF NOT EXISTS cards (
    id          VARCHAR(36) PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    position    INTEGER NOT NULL DEFAULT 0,
    priority    VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    due_date    TIMESTAMP,
    column_id   VARCHAR(36) NOT NULL REFERENCES board_columns(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_cards_column ON cards(column_id);

-- ==================== CARD ASSIGNEES ====================
CREATE TABLE IF NOT EXISTS card_assignees (
    id          VARCHAR(36) PRIMARY KEY,
    card_id     VARCHAR(36) NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_card_assignee UNIQUE (card_id, user_id)
);

-- ==================== LABELS ====================
CREATE TABLE IF NOT EXISTS labels (
    id      VARCHAR(36) PRIMARY KEY,
    name    VARCHAR(50) NOT NULL,
    color   VARCHAR(7) NOT NULL DEFAULT '#6366f1'
);

-- ==================== CARD LABELS ====================
CREATE TABLE IF NOT EXISTS card_labels (
    id          VARCHAR(36) PRIMARY KEY,
    card_id     VARCHAR(36) NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
    label_id    VARCHAR(36) NOT NULL REFERENCES labels(id) ON DELETE CASCADE,
    CONSTRAINT uk_card_label UNIQUE (card_id, label_id)
);

-- ==================== CHECKLIST ITEMS ====================
CREATE TABLE IF NOT EXISTS checklist_items (
    id          VARCHAR(36) PRIMARY KEY,
    text        VARCHAR(500) NOT NULL,
    completed   BOOLEAN NOT NULL DEFAULT FALSE,
    position    INTEGER NOT NULL DEFAULT 0,
    card_id     VARCHAR(36) NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_checklist_card ON checklist_items(card_id);

-- ==================== COMMENTS ====================
CREATE TABLE IF NOT EXISTS comments (
    id          VARCHAR(36) PRIMARY KEY,
    content     TEXT NOT NULL,
    card_id     VARCHAR(36) NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_comments_card ON comments(card_id);

-- ==================== ACTIVITY LOG ====================
CREATE TABLE IF NOT EXISTS activities (
    id          VARCHAR(36) PRIMARY KEY,
    action      VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id   VARCHAR(36) NOT NULL,
    metadata    TEXT,
    board_id    VARCHAR(36) NOT NULL REFERENCES boards(id) ON DELETE CASCADE,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activities_board ON activities(board_id);

-- ==================== NOTIFICATIONS ====================
CREATE TABLE IF NOT EXISTS notifications (
    id          VARCHAR(36) PRIMARY KEY,
    type        VARCHAR(50) NOT NULL,
    message     VARCHAR(500) NOT NULL,
    read        BOOLEAN NOT NULL DEFAULT FALSE,
    metadata    TEXT,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user ON notifications(user_id);
CREATE INDEX idx_notifications_unread ON notifications(user_id, read);
