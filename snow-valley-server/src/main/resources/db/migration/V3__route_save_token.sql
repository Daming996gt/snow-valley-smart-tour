-- ============================================================
-- 雪谷智游 数据库迁移 V3：路线保存推荐凭据指纹
-- 适用：MySQL 8.4 LTS，已执行 V1、V2
-- 说明：推荐接口只读且不落库；保存接口回传后端签名凭据。
--       保存时以凭据 SHA-256 指纹做同一用户幂等键，
--       同一用户与同一凭据重复保存返回同一 route_record。
--       旧演示数据 save_token_hash 为 NULL，不受唯一键影响。
-- ============================================================

SET NAMES utf8mb4;

ALTER TABLE route_record
    ADD COLUMN save_token_hash CHAR(64) NULL
        COMMENT '推荐凭据 SHA-256 指纹，用于重复保存幂等' AFTER data_source,
    ADD UNIQUE KEY uk_route_user_token (user_id, save_token_hash);
