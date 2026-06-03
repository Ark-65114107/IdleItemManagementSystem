USE share_idle_platform;

ALTER TABLE share_account
    ADD COLUMN avatar_uri VARCHAR(512) NULL COMMENT '头像相对路径' AFTER display_name;

DROP TABLE IF EXISTS share_system_setting;
CREATE TABLE share_system_setting (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    setting_key  VARCHAR(64)     NOT NULL COMMENT '配置键',
    setting_value VARCHAR(512)   NULL     COMMENT '配置值',
    updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_setting_key (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';
