-- ============================================================
-- 雪谷智游 演示数据重置
-- 仅删除 is_demo = 1 的行；真实业务数据不受影响
-- 执行后需重新运行 data.sql 恢复演示样本
-- 顺序遵循外键依赖，禁止调整
-- ============================================================

SET NAMES utf8mb4;
USE snow_valley;

DELETE FROM route_item
WHERE route_id IN (SELECT id FROM route_record WHERE is_demo = 1);

DELETE FROM user_favorite WHERE is_demo = 1;
DELETE FROM warning_record WHERE is_demo = 1;
DELETE FROM feedback WHERE is_demo = 1;
DELETE FROM queue_record WHERE is_demo = 1;
DELETE FROM crowd_data WHERE is_demo = 1;
DELETE FROM route_record WHERE is_demo = 1;
DELETE FROM system_notice WHERE is_demo = 1;
-- 区域、项目、游客是种子目录：不删除，交给 data.sql 的 ON DUPLICATE KEY UPDATE 恢复。
-- 原因：真实业务行（is_demo = 0）可能通过外键引用这些种子行（如非演示预警引用区域），
-- 删除会触发 FK RESTRICT；保留并按固定主键恢复字段更安全，也符合“重置不触及真实数据”。

UPDATE park_info
SET current_scenario_id = 'NORMAL',
    current_data_source = 'MOCK',
    scenario_revision = scenario_revision + 1,
    update_time = CURRENT_TIMESTAMP
WHERE id = 1;

SELECT 'demo reset done; run data.sql to reseed' AS result;
