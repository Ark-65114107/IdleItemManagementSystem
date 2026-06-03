-- =============================================================================
-- 私信模块增量脚本（已执行过旧版 schema.sql 且无会话表时使用）
-- 全量建库请直接执行 schema.sql，无需本文件
-- =============================================================================

USE share_idle_platform;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS share_chat_message;
DROP TABLE IF EXISTS share_conversation;

CREATE TABLE share_conversation (
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    listing_id            BIGINT UNSIGNED NOT NULL COMMENT '关联发布ID',
    owner_account_id      BIGINT UNSIGNED NOT NULL COMMENT '发布者账号ID',
    peer_account_id       BIGINT UNSIGNED NOT NULL COMMENT '对方账号ID',
    conv_status           VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE可聊 READ_ONLY只读',
    last_message_preview  VARCHAR(200)    NULL,
    last_message_at       DATETIME(3)     NULL,
    owner_unread_count    INT UNSIGNED    NOT NULL DEFAULT 0,
    peer_unread_count     INT UNSIGNED    NOT NULL DEFAULT 0,
    created_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_conv_listing_peer (listing_id, peer_account_id),
    KEY idx_conv_owner_inbox (owner_account_id, last_message_at DESC),
    KEY idx_conv_peer_inbox (peer_account_id, last_message_at DESC),
    KEY idx_conv_listing (listing_id),
    CONSTRAINT fk_conv_listing FOREIGN KEY (listing_id) REFERENCES share_listing (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_conv_owner FOREIGN KEY (owner_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_conv_peer FOREIGN KEY (peer_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_conv_not_self CHECK (owner_account_id <> peer_account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='私信会话表';

CREATE TABLE share_chat_message (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    conversation_id   BIGINT UNSIGNED NOT NULL,
    sender_account_id   BIGINT UNSIGNED NOT NULL,
    content_type        VARCHAR(16)     NOT NULL DEFAULT 'TEXT',
    content_body        TEXT            NOT NULL,
    is_read             TINYINT(1)      NOT NULL DEFAULT 0,
    sent_at             DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_msg_conversation_time (conversation_id, sent_at),
    KEY idx_msg_sender (sender_account_id, sent_at DESC),
    CONSTRAINT fk_msg_conversation FOREIGN KEY (conversation_id) REFERENCES share_conversation (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_msg_sender FOREIGN KEY (sender_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='聊天消息表';

SET FOREIGN_KEY_CHECKS = 1;
