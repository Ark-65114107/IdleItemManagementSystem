-- =============================================================================
-- 初始化数据 · share_idle_platform
-- 测试账号明文密码均为: 123456 （BCrypt 哈希入库）
-- =============================================================================

SET NAMES utf8mb4;
SET CHARACTER_SET_CLIENT = utf8mb4;
SET CHARACTER_SET_CONNECTION = utf8mb4;
SET CHARACTER_SET_RESULTS = utf8mb4;

USE share_idle_platform;

-- BCrypt hash for "123456"
SET @pwd_hash = '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi';

-- -----------------------------------------------------------------------------
-- 账号
-- -----------------------------------------------------------------------------
INSERT INTO share_account (login_name, password_hash, display_name, phone, email, role_code, account_state, last_login_at)
VALUES
    ('admin', @pwd_hash, '系统管理员', '13800000001', 'admin@campus.edu', 'ADMIN', 'ACTIVE', NOW(3)),
    ('zhangsan', @pwd_hash, '张三', '13800000002', 'zhangsan@campus.edu', 'MEMBER', 'ACTIVE', NOW(3)),
    ('lisi', @pwd_hash, '李四', '13800000003', 'lisi@campus.edu', 'MEMBER', 'ACTIVE', DATE_SUB(NOW(3), INTERVAL 1 DAY));

-- -----------------------------------------------------------------------------
-- 分类
-- -----------------------------------------------------------------------------
INSERT INTO share_taxonomy (parent_id, name, sort_weight, is_enabled)
VALUES
    (NULL, '图书教材', 10, 1),
    (NULL, '电子产品', 20, 1),
    (NULL, '生活用品', 30, 1),
    (NULL, '运动器材', 40, 1),
    (NULL, '其他', 99, 1);

SET @tax_book = (SELECT id FROM share_taxonomy WHERE parent_id IS NULL AND name = '图书教材' LIMIT 1);
SET @tax_digital = (SELECT id FROM share_taxonomy WHERE parent_id IS NULL AND name = '电子产品' LIMIT 1);
SET @tax_life = (SELECT id FROM share_taxonomy WHERE parent_id IS NULL AND name = '生活用品' LIMIT 1);

INSERT INTO share_taxonomy (parent_id, name, sort_weight, is_enabled) VALUES
    (@tax_book, '专业课教材', 10, 1),
    (@tax_book, '考研资料', 20, 1),
    (@tax_digital, '电脑整机', 10, 1),
    (@tax_digital, '数码配件', 20, 1),
    (@tax_life, '宿舍用品', 10, 1);

SET @tax_book_major = (SELECT id FROM share_taxonomy WHERE parent_id = @tax_book AND name = '专业课教材' LIMIT 1);
SET @tax_digital_acc = (SELECT id FROM share_taxonomy WHERE parent_id = @tax_digital AND name = '数码配件' LIMIT 1);

INSERT INTO share_taxonomy (parent_id, name, sort_weight, is_enabled) VALUES
    (@tax_book_major, '计算机类', 10, 1),
    (@tax_book_major, '经管类', 20, 1),
    (@tax_digital_acc, '键盘鼠标', 10, 1),
    (@tax_digital_acc, '耳机音响', 20, 1);

-- -----------------------------------------------------------------------------
-- 发布示例 1：待审核（不应出现在公开列表）
-- -----------------------------------------------------------------------------
INSERT INTO share_listing (
    owner_account_id, taxonomy_id, title, description, contact_snapshot,
    trade_status, moderation_status, created_at
) VALUES (
    2, 1, '高等数学同济第七版', '九成新，无笔记，下学期不用了。', '13800000002',
    'OPEN', 'PENDING', DATE_SUB(NOW(3), INTERVAL 2 HOUR)
);

SET @listing_pending_id = LAST_INSERT_ID();

INSERT INTO share_review_case (
    listing_id, case_seq, case_type, title_snapshot, description_snapshot,
    case_status, submitted_at
) VALUES (
    @listing_pending_id, 1, 'INITIAL_PUBLISH', '高等数学同济第七版', '九成新，无笔记，下学期不用了。',
    'PENDING', DATE_SUB(NOW(3), INTERVAL 2 HOUR)
);

SET @case_pending_id = LAST_INSERT_ID();

UPDATE share_listing SET current_review_case_id = @case_pending_id WHERE id = @listing_pending_id;

INSERT INTO share_listing_attachment (listing_id, storage_uri, sort_no, is_cover)
VALUES (@listing_pending_id, '/uploads/demo/book_cover.jpg', 0, 1);

-- -----------------------------------------------------------------------------
-- 发布示例 2：已通过、可申请（公开列表可见）
-- -----------------------------------------------------------------------------
INSERT INTO share_listing (
    owner_account_id, taxonomy_id, title, description, contact_snapshot,
    trade_status, moderation_status, first_visible_at, created_at
) VALUES (
    2, 2, '罗技静音鼠标 M220', '使用一学期，功能正常，含电池。', '13800000002',
    'OPEN', 'APPROVED', DATE_SUB(NOW(3), INTERVAL 3 DAY), DATE_SUB(NOW(3), INTERVAL 4 DAY)
);

SET @listing_open_id = LAST_INSERT_ID();

INSERT INTO share_review_case (
    listing_id, case_seq, case_type, title_snapshot, description_snapshot,
    case_status, reviewer_account_id, submitted_at, reviewed_at
) VALUES (
    @listing_open_id, 1, 'INITIAL_PUBLISH', '罗技静音鼠标 M220', '使用一学期，功能正常，含电池。',
    'APPROVED', 1, DATE_SUB(NOW(3), INTERVAL 4 DAY), DATE_SUB(NOW(3), INTERVAL 3 DAY)
);

INSERT INTO share_listing_attachment (listing_id, storage_uri, sort_no, is_cover)
VALUES (@listing_open_id, '/uploads/demo/mouse.jpg', 0, 1);

SET @cover_open_id = LAST_INSERT_ID();
UPDATE share_listing SET cover_attachment_id = @cover_open_id WHERE id = @listing_open_id;

-- 李四对该物品发起待处理申请
INSERT INTO share_participation (listing_id, applicant_account_id, apply_message, participation_status, applied_at)
VALUES (@listing_open_id, 3, '学长你好，我想要这个鼠标，可以面交。', 'PENDING', DATE_SUB(NOW(3), INTERVAL 1 HOUR));

UPDATE share_listing SET trade_status = 'IN_PROGRESS' WHERE id = @listing_open_id;

-- 李四与张三围绕「罗技鼠标」的私信（先聊后申请，类似闲鱼）
INSERT INTO share_conversation (
    listing_id, owner_account_id, peer_account_id, conv_status,
    last_message_preview, last_message_at, owner_unread_count, peer_unread_count, created_at
) VALUES (
    @listing_open_id, 2, 3, 'ACTIVE',
    '好的，周三下午图书馆门口面交可以吗？', DATE_SUB(NOW(3), INTERVAL 30 MINUTE),
    0, 1, DATE_SUB(NOW(3), INTERVAL 2 HOUR)
);

SET @conv_mouse_id = LAST_INSERT_ID();

INSERT INTO share_chat_message (conversation_id, sender_account_id, content_type, content_body, is_read, sent_at)
VALUES
    (@conv_mouse_id, 3, 'TEXT', '你好，鼠标还在吗？电池还有电吗？', 1, DATE_SUB(NOW(3), INTERVAL 2 HOUR)),
    (@conv_mouse_id, 2, 'TEXT', '在的，功能正常，电池也还能用。', 1, DATE_SUB(NOW(3), INTERVAL 90 MINUTE)),
    (@conv_mouse_id, 3, 'TEXT', '好的，周三下午图书馆门口面交可以吗？', 0, DATE_SUB(NOW(3), INTERVAL 30 MINUTE));

-- -----------------------------------------------------------------------------
-- 发布示例 3：已完成分享
-- -----------------------------------------------------------------------------
INSERT INTO share_listing (
    owner_account_id, taxonomy_id, title, description, contact_snapshot,
    trade_status, moderation_status, first_visible_at, completed_at, created_at
) VALUES (
    2, 3, '台灯护眼LED', '毕业清仓，亮度可调。', '13800000002',
    'COMPLETED', 'APPROVED', DATE_SUB(NOW(3), INTERVAL 10 DAY), DATE_SUB(NOW(3), INTERVAL 2 DAY),
    DATE_SUB(NOW(3), INTERVAL 12 DAY)
);

SET @listing_done_id = LAST_INSERT_ID();

INSERT INTO share_review_case (
    listing_id, case_seq, case_type, title_snapshot, description_snapshot,
    case_status, reviewer_account_id, submitted_at, reviewed_at
) VALUES (
    @listing_done_id, 1, 'INITIAL_PUBLISH', '台灯护眼LED', '毕业清仓，亮度可调。',
    'APPROVED', 1, DATE_SUB(NOW(3), INTERVAL 12 DAY), DATE_SUB(NOW(3), INTERVAL 11 DAY)
);

INSERT INTO share_participation (
    listing_id, applicant_account_id, apply_message, participation_status,
    applied_at, decided_at
) VALUES (
    @listing_done_id, 3, '宿舍急需台灯', 'ACCEPTED',
    DATE_SUB(NOW(3), INTERVAL 5 DAY), DATE_SUB(NOW(3), INTERVAL 2 DAY)
);

-- -----------------------------------------------------------------------------
-- 发布示例 4：驳回后待修改（有驳回原因，第二轮待提交场景仅保留第一轮驳回记录）
-- -----------------------------------------------------------------------------
INSERT INTO share_listing (
    owner_account_id, taxonomy_id, title, description, contact_snapshot,
    trade_status, moderation_status, created_at
) VALUES (
    3, 5, '二手自行车', '车况良好，详情面谈。', '13800000003',
    'OPEN', 'REJECTED', DATE_SUB(NOW(3), INTERVAL 1 DAY)
);

SET @listing_reject_id = LAST_INSERT_ID();

INSERT INTO share_review_case (
    listing_id, case_seq, case_type, title_snapshot, description_snapshot,
    case_status, reject_reason, reviewer_account_id, submitted_at, reviewed_at
) VALUES (
    @listing_reject_id, 1, 'INITIAL_PUBLISH', '二手自行车', '车况良好，详情面谈。',
    'REJECTED', '图片不清晰，请补充车辆全貌照片后重新提交。', 1,
    DATE_SUB(NOW(3), INTERVAL 1 DAY), DATE_SUB(NOW(3), INTERVAL 20 HOUR)
);

-- -----------------------------------------------------------------------------
-- 管理操作日志样例
-- -----------------------------------------------------------------------------
INSERT INTO share_operate_log (operator_account_id, target_type, target_id, action_code, action_remark, created_at)
VALUES (1, 'LISTING', @listing_reject_id, 'REVIEW_REJECT', '图片不清晰，请补充车辆全貌照片后重新提交。', DATE_SUB(NOW(3), INTERVAL 20 HOUR));

-- -----------------------------------------------------------------------------
-- 行为埋点（支撑近7日活跃统计）
-- -----------------------------------------------------------------------------
INSERT INTO share_event_track (account_id, event_code, ref_type, ref_id, event_time)
VALUES
    (1, 'LOGIN', NULL, NULL, DATE_SUB(NOW(3), INTERVAL 1 DAY)),
    (2, 'LOGIN', NULL, NULL, DATE_SUB(NOW(3), INTERVAL 2 HOUR)),
    (2, 'VIEW_LISTING', 'LISTING', @listing_open_id, DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
    (3, 'LOGIN', NULL, NULL, DATE_SUB(NOW(3), INTERVAL 3 HOUR)),
    (3, 'SUBMIT_APPLY', 'LISTING', @listing_open_id, DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
    (2, 'PUBLISH_SUBMIT', 'LISTING', @listing_pending_id, DATE_SUB(NOW(3), INTERVAL 2 HOUR));
