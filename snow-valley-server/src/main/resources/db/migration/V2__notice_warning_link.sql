-- ============================================================
-- 雪谷智游 数据库迁移 V2：公告与预警关联
-- 适用：MySQL 8.4 LTS，已执行 V1
-- 说明：预警处理时发布的自动引导公告需要关联预警，
--       预警恢复/关闭后据此停止向游客展示，不新增业务表。
-- ============================================================

SET NAMES utf8mb4;

ALTER TABLE system_notice
    ADD COLUMN warning_id BIGINT NULL COMMENT '关联预警，自动引导公告' AFTER created_by,
    ADD KEY idx_notice_warning (warning_id),
    ADD CONSTRAINT fk_notice_warning FOREIGN KEY (warning_id)
        REFERENCES warning_record (id) ON DELETE SET NULL ON UPDATE RESTRICT;
