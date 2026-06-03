-- =============================================================================
-- 校园闲置物品分享平台 · 物理 schema
-- 字符集: utf8mb4 | 引擎: InnoDB
-- 设计推导见 docs/数据库设计说明.md（含私信 §8）
-- =============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP DATABASE IF EXISTS share_idle_platform;
CREATE DATABASE share_idle_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE share_idle_platform;

-- -----------------------------------------------------------------------------
-- 1. share_account 用户账号
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_account;
CREATE TABLE share_account (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    login_name        VARCHAR(64)     NOT NULL COMMENT '登录名',
    password_hash     VARCHAR(72)     NOT NULL COMMENT 'BCrypt 密码哈希，禁止明文',
    display_name      VARCHAR(64)     NOT NULL COMMENT '显示昵称',
    avatar_uri        VARCHAR(512)    NULL     COMMENT '头像相对路径，如 /uploads/avatars/1.jpg',
    phone             VARCHAR(20)     NULL     COMMENT '手机号',
    email             VARCHAR(128)    NULL     COMMENT '邮箱',
    role_code         VARCHAR(16)     NOT NULL DEFAULT 'MEMBER' COMMENT '角色: MEMBER=普通用户 ADMIN=管理员',
    account_state     VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态: ACTIVE FROZEN CLOSED',
    last_login_at     DATETIME(3)     NULL     COMMENT '最近登录时间',
    is_deleted        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是',
    deleted_at        DATETIME(3)     NULL     COMMENT '逻辑删除时间',
    created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_login_name (login_name),
    KEY idx_account_role_state (role_code, account_state, is_deleted) COMMENT '后台用户筛选'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户账号表';

-- -----------------------------------------------------------------------------
-- 2. share_taxonomy 物品分类
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_taxonomy;
CREATE TABLE share_taxonomy (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    parent_id         BIGINT UNSIGNED NULL     COMMENT '父分类，预留树形',
    name              VARCHAR(64)     NOT NULL COMMENT '分类名称',
    sort_weight       INT             NOT NULL DEFAULT 0 COMMENT '排序权重，越小越靠前',
    is_enabled        TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否启用: 0停用 1启用',
    created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_taxonomy_parent_name (parent_id, name) COMMENT '同一父级下名称唯一',
    KEY idx_taxonomy_enabled_sort (is_enabled, sort_weight) COMMENT '前台分类下拉/列表',
    CONSTRAINT fk_taxonomy_parent FOREIGN KEY (parent_id) REFERENCES share_taxonomy (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物品分类表';

-- -----------------------------------------------------------------------------
-- 3. share_listing 闲置发布主表
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_listing;
CREATE TABLE share_listing (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    owner_account_id        BIGINT UNSIGNED NOT NULL COMMENT '发布者账号ID',
    taxonomy_id             BIGINT UNSIGNED NOT NULL COMMENT '分类ID',
    title                   VARCHAR(128)    NOT NULL COMMENT '标题',
    description             TEXT            NOT NULL COMMENT '描述',
    contact_snapshot        VARCHAR(64)     NOT NULL COMMENT '发布时联系方式快照',
    trade_status            VARCHAR(24)     NOT NULL DEFAULT 'OPEN' COMMENT '业务状态: OPEN可申请 IN_PROGRESS处理中 COMPLETED已完成 WITHDRAWN已下架',
    moderation_status       VARCHAR(24)     NOT NULL DEFAULT 'PENDING' COMMENT '审核快照: PENDING待审 APPROVED通过 REJECTED驳回',
    current_review_case_id  BIGINT UNSIGNED NULL     COMMENT '当前待处理审核工单ID',
    cover_attachment_id     BIGINT UNSIGNED NULL     COMMENT '封面附件ID',
    view_count              INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '浏览次数',
    version_no              INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    off_shelf_by            VARCHAR(16)     NULL     COMMENT '下架操作方: OWNER ADMIN',
    off_shelf_reason        VARCHAR(255)    NULL     COMMENT '下架原因',
    off_shelf_at            DATETIME(3)     NULL     COMMENT '下架时间',
    completed_at            DATETIME(3)     NULL     COMMENT '确定分享对象时间',
    first_visible_at        DATETIME(3)     NULL     COMMENT '首次审核通过可展示时间',
    is_deleted              TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    deleted_at              DATETIME(3)     NULL     COMMENT '逻辑删除时间',
    created_at              DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_listing_owner (owner_account_id, is_deleted, created_at DESC) COMMENT '我的发布列表',
    KEY idx_listing_public (moderation_status, trade_status, is_deleted, taxonomy_id, first_visible_at DESC) COMMENT '前台公开列表检索',
    KEY idx_listing_trade (trade_status, is_deleted) COMMENT '成功分享数等统计',
    KEY idx_listing_taxonomy (taxonomy_id, moderation_status, is_deleted) COMMENT '分类热度统计',
    KEY idx_listing_moderation_pending (moderation_status, created_at) COMMENT '按审核态筛选',
    CONSTRAINT fk_listing_owner FOREIGN KEY (owner_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_listing_taxonomy FOREIGN KEY (taxonomy_id) REFERENCES share_taxonomy (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='闲置发布主表';

-- -----------------------------------------------------------------------------
-- 4. share_listing_attachment 发布附件（图片）
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_listing_attachment;
CREATE TABLE share_listing_attachment (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    listing_id        BIGINT UNSIGNED NOT NULL COMMENT '发布ID',
    storage_uri       VARCHAR(512)    NOT NULL COMMENT '存储路径或URL',
    mime_type         VARCHAR(64)     NULL     DEFAULT 'image/jpeg' COMMENT 'MIME类型',
    sort_no           INT             NOT NULL DEFAULT 0 COMMENT '排序',
    is_cover          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否封面',
    created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_attachment_listing (listing_id, sort_no) COMMENT '发布详情多图',
    CONSTRAINT fk_attachment_listing FOREIGN KEY (listing_id) REFERENCES share_listing (id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='发布附件表';

-- 封面外键（避免 listing ↔ attachment 循环建表失败）
ALTER TABLE share_listing
    ADD CONSTRAINT fk_listing_cover_attachment FOREIGN KEY (cover_attachment_id)
        REFERENCES share_listing_attachment (id) ON DELETE SET NULL ON UPDATE RESTRICT;f

-- -----------------------------------------------------------------------------
-- 5. share_review_case 审核工单（每轮提交一条，保留历史）
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_review_case;
CREATE TABLE share_review_case (
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    listing_id            BIGINT UNSIGNED NOT NULL COMMENT '关联发布ID',
    case_seq              INT UNSIGNED    NOT NULL COMMENT '该发布第N轮审核，从1递增',
    case_type             VARCHAR(24)     NOT NULL COMMENT '工单类型: INITIAL_PUBLISH首次发布 CONTENT_REVISION内容修订',
    title_snapshot        VARCHAR(128)    NOT NULL COMMENT '提交审核时标题快照',
    description_snapshot  TEXT            NOT NULL COMMENT '提交审核时描述快照',
    case_status           VARCHAR(24)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待审 APPROVED通过 REJECTED驳回 WITHDRAWN撤回',
    reject_reason         VARCHAR(500)    NULL     COMMENT '驳回原因，驳回时必填',
    reviewer_account_id   BIGINT UNSIGNED NULL     COMMENT '审核人账号ID',
    submitted_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '提交审核时间',
    reviewed_at           DATETIME(3)     NULL     COMMENT '审结时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_listing_case_seq (listing_id, case_seq),
    KEY idx_review_pending (case_status, submitted_at) COMMENT '管理端待审列表',
    KEY idx_review_listing (listing_id, case_status, submitted_at DESC) COMMENT '某发布的审核历史',
    CONSTRAINT fk_review_listing FOREIGN KEY (listing_id) REFERENCES share_listing (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_account_id) REFERENCES share_account (id)
        ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT chk_review_reject_reason CHECK (
        case_status <> 'REJECTED'
        OR (reject_reason IS NOT NULL AND CHAR_LENGTH(TRIM(reject_reason)) > 0)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审核工单表';

ALTER TABLE share_listing
    ADD CONSTRAINT fk_listing_current_review FOREIGN KEY (current_review_case_id)
        REFERENCES share_review_case (id) ON DELETE SET NULL ON UPDATE RESTRICT;

-- -----------------------------------------------------------------------------
-- 6. share_participation 分享申请
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_participation;
CREATE TABLE share_participation (
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    listing_id            BIGINT UNSIGNED NOT NULL COMMENT '发布ID',
    applicant_account_id  BIGINT UNSIGNED NOT NULL COMMENT '申请人账号ID',
    apply_message         VARCHAR(500)    NULL     COMMENT '申请备注',
    participation_status  VARCHAR(24)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待处理 ACCEPTED已接受 REJECTED已拒绝 CANCELLED已取消',
    applied_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '申请时间',
    decided_at            DATETIME(3)     NULL     COMMENT '接受或拒绝时间',
    cancelled_at          DATETIME(3)     NULL     COMMENT '申请者取消时间',
    PRIMARY KEY (id),
    KEY idx_participation_listing (listing_id, applied_at) COMMENT '发布者查看申请列表',
    KEY idx_participation_applicant (applicant_account_id, participation_status, applied_at DESC) COMMENT '我的申请',
    KEY idx_participation_active (listing_id, participation_status, applicant_account_id) COMMENT '防重复申请检查',
    CONSTRAINT fk_participation_listing FOREIGN KEY (listing_id) REFERENCES share_listing (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_participation_applicant FOREIGN KEY (applicant_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分享申请表';

-- -----------------------------------------------------------------------------
-- 7. share_operate_log 管理操作日志
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_operate_log;
CREATE TABLE share_operate_log (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    operator_account_id BIGINT UNSIGNED NOT NULL COMMENT '操作人',
    target_type         VARCHAR(32)     NOT NULL COMMENT '目标类型: LISTING ACCOUNT',
    target_id           BIGINT UNSIGNED NOT NULL COMMENT '目标主键',
    action_code         VARCHAR(32)     NOT NULL COMMENT '动作: FORCE_OFF_SHELF等',
    action_remark       VARCHAR(500)    NULL     COMMENT '备注',
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_operate_target (target_type, target_id, created_at DESC) COMMENT '目标操作追溯',
    KEY idx_operate_operator (operator_account_id, created_at DESC) COMMENT '管理员操作记录',
    CONSTRAINT fk_operate_operator FOREIGN KEY (operator_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理操作日志表';

-- -----------------------------------------------------------------------------
-- 8. share_conversation 私信会话
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_chat_message;
DROP TABLE IF EXISTS share_conversation;
CREATE TABLE share_conversation (
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    listing_id            BIGINT UNSIGNED NOT NULL COMMENT '关联发布ID',
    owner_account_id      BIGINT UNSIGNED NOT NULL COMMENT '发布者账号ID，须与 listing 物主一致',
    peer_account_id       BIGINT UNSIGNED NOT NULL COMMENT '对方账号ID（咨询者/申请者）',
    conv_status           VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE可聊 READ_ONLY只读(成交/下架后)',
    last_message_preview  VARCHAR(200)    NULL     COMMENT '最后一条消息摘要，会话列表展示',
    last_message_at       DATETIME(3)     NULL     COMMENT '最后消息时间，会话列表排序',
    owner_unread_count    INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '发布者未读数',
    peer_unread_count     INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '对方未读数',
    created_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_conv_listing_peer (listing_id, peer_account_id) COMMENT '同一物品下两人仅一会话',
    KEY idx_conv_owner_inbox (owner_account_id, last_message_at DESC) COMMENT '发布者消息列表',
    KEY idx_conv_peer_inbox (peer_account_id, last_message_at DESC) COMMENT '咨询者消息列表',
    KEY idx_conv_listing (listing_id) COMMENT '某物品下的会话',
    CONSTRAINT fk_conv_listing FOREIGN KEY (listing_id) REFERENCES share_listing (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_conv_owner FOREIGN KEY (owner_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_conv_peer FOREIGN KEY (peer_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_conv_not_self CHECK (owner_account_id <> peer_account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='私信会话表';

-- -----------------------------------------------------------------------------
-- 9. share_chat_message 聊天消息
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_chat_message;
CREATE TABLE share_chat_message (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    conversation_id   BIGINT UNSIGNED NOT NULL COMMENT '会话ID',
    sender_account_id   BIGINT UNSIGNED NOT NULL COMMENT '发送人',
    content_type        VARCHAR(16)     NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT文本 IMAGE图片',
    content_body        TEXT            NOT NULL COMMENT '消息正文或图片URL',
    is_read             TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '接收方是否已读',
    sent_at             DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发送时间',
    PRIMARY KEY (id),
    KEY idx_msg_conversation_time (conversation_id, sent_at) COMMENT '聊天窗分页拉取历史',
    KEY idx_msg_sender (sender_account_id, sent_at DESC) COMMENT '按发送人追溯',
    CONSTRAINT fk_msg_conversation FOREIGN KEY (conversation_id) REFERENCES share_conversation (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_msg_sender FOREIGN KEY (sender_account_id) REFERENCES share_account (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='聊天消息表';

-- -----------------------------------------------------------------------------
-- 10. share_event_track 行为埋点（近7日活跃等）
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_event_track;
CREATE TABLE share_event_track (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    account_id      BIGINT UNSIGNED NULL     COMMENT '用户ID，未登录为空',
    event_code      VARCHAR(32)     NOT NULL COMMENT '事件: LOGIN VIEW_LISTING SUBMIT_APPLY等',
    ref_type        VARCHAR(32)     NULL     COMMENT '关联实体类型',
    ref_id          BIGINT UNSIGNED NULL     COMMENT '关联实体ID',
    event_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '事件时间',
    PRIMARY KEY (id),
    KEY idx_event_time_account (event_time, account_id) COMMENT '近7日活跃用户数',
    KEY idx_event_account_time (account_id, event_time DESC) COMMENT '用户行为轨迹',
    CONSTRAINT fk_event_account FOREIGN KEY (account_id) REFERENCES share_account (id)
        ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='行为埋点表';

-- -----------------------------------------------------------------------------
-- 11. share_system_setting 系统配置（默认头像等）
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS share_system_setting;
CREATE TABLE share_system_setting (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    setting_key   VARCHAR(64)     NOT NULL COMMENT '配置键',
    setting_value VARCHAR(512)    NULL     COMMENT '配置值',
    updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_setting_key (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

SET FOREIGN_KEY_CHECKS = 1;
