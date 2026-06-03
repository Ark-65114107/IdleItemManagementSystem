-- 三级分类结构升级（已有库执行）
-- 1. 将全局名称唯一改为「同一父级下名称唯一」
-- 2. 可选：插入示例二、三级分类

USE share_idle_platform;

ALTER TABLE share_taxonomy DROP INDEX uk_taxonomy_name;
ALTER TABLE share_taxonomy ADD UNIQUE KEY uk_taxonomy_parent_name (parent_id, name);
