-- ============================================================
-- 雪谷智游 演示数据（显式标记 is_demo = 1）
-- 前置：已执行 schema.sql
-- 特性：固定主键 + ON DUPLICATE KEY UPDATE，可重复执行
-- 覆盖：R01—R06、12 个项目、NORMAL / WEEKEND_PEAK / HOLIDAY_JAM
-- 时间：固定为 2026-12-07，便于复现，非真实监测数据
-- ============================================================

SET NAMES utf8mb4;
USE snow_valley;

-- 园区配置
INSERT INTO park_info
(id, park_name, description, cover_url, open_status, current_scenario_id, current_data_source,
 threshold_yellow, threshold_red, scenario_revision, map_config_version, map_config, is_demo)
VALUES
(1, '雪谷智游冰雪主题园区', '原型演示园区，区域划分、容量与坐标均为演示假设。', '/assets/park-cover.png', 1,
 'NORMAL', 'MOCK', 61, 80, 1, 'map-v1',
 JSON_OBJECT(
   'width', 1200,
   'height', 900,
   'backgroundUrl', '/assets/park-map.png',
   'areas', JSON_ARRAY(
     JSON_OBJECT('areaId', 1, 'x', 80, 'y', 700, 'width', 180, 'height', 140),
     JSON_OBJECT('areaId', 2, 'x', 300, 'y', 420, 'width', 220, 'height', 180),
     JSON_OBJECT('areaId', 3, 'x', 650, 'y', 210, 'width', 220, 'height', 180),
     JSON_OBJECT('areaId', 4, 'x', 240, 'y', 180, 'width', 200, 'height', 160),
     JSON_OBJECT('areaId', 5, 'x', 600, 'y', 560, 'width', 220, 'height', 180),
     JSON_OBJECT('areaId', 6, 'x', 880, 'y', 430, 'width', 200, 'height', 160)
   )
 ), 1)
ON DUPLICATE KEY UPDATE
 park_name = VALUES(park_name), description = VALUES(description), cover_url = VALUES(cover_url),
 open_status = VALUES(open_status), current_scenario_id = VALUES(current_scenario_id),
 current_data_source = VALUES(current_data_source), threshold_yellow = VALUES(threshold_yellow),
 threshold_red = VALUES(threshold_red), scenario_revision = VALUES(scenario_revision),
 map_config_version = VALUES(map_config_version), map_config = VALUES(map_config),
 is_demo = VALUES(is_demo), deleted = 0;

-- 区域 R01—R06
INSERT INTO park_area
(id, area_code, area_name, center_x, center_y, capacity, is_open, description, is_demo)
VALUES
(1, 'R01', '园区入口区', 170.0000, 770.0000, 200, 1, '入口、游客服务与文创点', 1),
(2, 'R02', '冰雪娱乐区', 410.0000, 510.0000, 200, 1, '雪圈、滑梯等娱乐项目', 1),
(3, 'R03', '滑雪体验区', 760.0000, 300.0000, 150, 1, '初级雪道与雪地摩托', 1),
(4, 'R04', '冰雕观赏区', 340.0000, 260.0000, 200, 1, '冰雕长廊与冰灯馆', 1),
(5, 'R05', '亲子互动区', 700.0000, 650.0000, 200, 1, '亲子雪堡与雪地转转', 1),
(6, 'R06', '休息服务区', 980.0000, 520.0000, 100, 1, '餐饮、暖屋与雪具租赁', 1)
ON DUPLICATE KEY UPDATE
 area_code = VALUES(area_code), area_name = VALUES(area_name), center_x = VALUES(center_x),
 center_y = VALUES(center_y), capacity = VALUES(capacity), is_open = VALUES(is_open),
 description = VALUES(description), is_demo = VALUES(is_demo), deleted = 0;

-- 12 个项目，每个区域 2 个
INSERT INTO attraction
(id, area_id, name, category, image_url, description, pos_x, pos_y, status, sort_weight, is_demo)
VALUES
(101, 1, '雪谷之门', '观光', '/assets/attractions/101.png', '园区入口地标，适合合影。', 170.0000, 780.0000, 1, 90, 1),
(102, 1, '冰雪邮局', '文创', '/assets/attractions/102.png', '可寄送冰雪主题明信片。', 220.0000, 800.0000, 1, 70, 1),
(103, 2, '冰雪滑梯', '冰雪娱乐', '/assets/attractions/103.png', '园区热门滑梯项目。', 380.0000, 500.0000, 1, 100, 1),
(104, 2, '雪圈滑道', '冰雪娱乐', '/assets/attractions/104.png', '多人雪圈滑行。', 440.0000, 540.0000, 1, 95, 1),
(105, 3, '初级滑雪道', '滑雪', '/assets/attractions/105.png', '适合初学者的缓坡雪道。', 740.0000, 290.0000, 1, 98, 1),
(106, 3, '雪地摩托', '滑雪', '/assets/attractions/106.png', '短途雪地摩托体验。', 820.0000, 330.0000, 1, 85, 1),
(107, 4, '冰雕长廊', '观光', '/assets/attractions/107.png', '主题冰雕展示长廊。', 320.0000, 250.0000, 1, 88, 1),
(108, 4, '冰灯艺术馆', '观光', '/assets/attractions/108.png', '室内冰灯艺术展。', 390.0000, 300.0000, 1, 80, 1),
(109, 5, '亲子雪堡', '亲子', '/assets/attractions/109.png', '儿童雪堡与戏雪区。', 680.0000, 640.0000, 1, 92, 1),
(110, 5, '雪地转转', '亲子', '/assets/attractions/110.png', '低龄亲子旋转项目。', 740.0000, 700.0000, 1, 75, 1),
(111, 6, '暖屋餐厅', '餐饮', '/assets/attractions/111.png', '提供热饮与简餐。', 960.0000, 510.0000, 1, 60, 1),
(112, 6, '雪具租赁', '服务', '/assets/attractions/112.png', '雪具与保暖装备租赁。', 1010.0000, 560.0000, 1, 50, 1)
ON DUPLICATE KEY UPDATE
 area_id = VALUES(area_id), name = VALUES(name), category = VALUES(category),
 image_url = VALUES(image_url), description = VALUES(description),
 pos_x = VALUES(pos_x), pos_y = VALUES(pos_y), status = VALUES(status),
 sort_weight = VALUES(sort_weight), is_demo = VALUES(is_demo), deleted = 0;

-- 演示游客（收藏、历史路线、反馈的身份载体）
INSERT INTO sys_user
(id, openid, nickname, avatar_url, is_anonymous, is_demo)
VALUES
(1001, 'demo-guest-1001', '演示游客', NULL, 1, 1)
ON DUPLICATE KEY UPDATE
 openid = VALUES(openid), nickname = VALUES(nickname), avatar_url = VALUES(avatar_url),
 is_anonymous = VALUES(is_anonymous), is_demo = VALUES(is_demo), deleted = 0;

-- 客流：NORMAL（09:00）
INSERT INTO crowd_data
(id, area_id, visitor_count, crowd_index, crowd_level, data_source, scenario_id, record_time, created_by, is_demo)
VALUES
(11001, 1, 70, 35.00, 'MODERATE', 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(11002, 2, 100, 50.00, 'MODERATE', 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(11003, 3, 60, 40.00, 'MODERATE', 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(11004, 4, 50, 25.00, 'SMOOTH', 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(11005, 5, 90, 45.00, 'MODERATE', 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(11006, 6, 30, 30.00, 'SMOOTH', 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 area_id = VALUES(area_id), visitor_count = VALUES(visitor_count), crowd_index = VALUES(crowd_index),
 crowd_level = VALUES(crowd_level), data_source = VALUES(data_source), scenario_id = VALUES(scenario_id),
 record_time = VALUES(record_time), created_by = VALUES(created_by), is_demo = VALUES(is_demo), deleted = 0;

-- 客流：WEEKEND_PEAK（10:00）
INSERT INTO crowd_data
(id, area_id, visitor_count, crowd_index, crowd_level, data_source, scenario_id, record_time, created_by, is_demo)
VALUES
(12001, 1, 90, 45.00, 'MODERATE', 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(12002, 2, 150, 75.00, 'CROWDED', 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(12003, 3, 98, 65.33, 'CROWDED', 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(12004, 4, 80, 40.00, 'MODERATE', 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(12005, 5, 140, 70.00, 'CROWDED', 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(12006, 6, 55, 55.00, 'MODERATE', 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 area_id = VALUES(area_id), visitor_count = VALUES(visitor_count), crowd_index = VALUES(crowd_index),
 crowd_level = VALUES(crowd_level), data_source = VALUES(data_source), scenario_id = VALUES(scenario_id),
 record_time = VALUES(record_time), created_by = VALUES(created_by), is_demo = VALUES(is_demo), deleted = 0;

-- 客流：HOLIDAY_JAM（11:00）
INSERT INTO crowd_data
(id, area_id, visitor_count, crowd_index, crowd_level, data_source, scenario_id, record_time, created_by, is_demo)
VALUES
(13001, 1, 130, 65.00, 'CROWDED', 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(13002, 2, 184, 92.00, 'HIGHLY_CROWDED', 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(13003, 3, 128, 85.33, 'HIGHLY_CROWDED', 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(13004, 4, 140, 70.00, 'CROWDED', 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(13005, 5, 176, 88.00, 'HIGHLY_CROWDED', 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(13006, 6, 60, 60.00, 'MODERATE', 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 area_id = VALUES(area_id), visitor_count = VALUES(visitor_count), crowd_index = VALUES(crowd_index),
 crowd_level = VALUES(crowd_level), data_source = VALUES(data_source), scenario_id = VALUES(scenario_id),
 record_time = VALUES(record_time), created_by = VALUES(created_by), is_demo = VALUES(is_demo), deleted = 0;

-- 排队：NORMAL（09:00）
INSERT INTO queue_record
(id, attraction_id, waiting_minutes, data_source, scenario_id, record_time, created_by, is_demo)
VALUES
(21001, 101, 5, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21002, 102, 5, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21003, 103, 12, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21004, 104, 10, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21005, 105, 15, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21006, 106, 12, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21007, 107, 8, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21008, 108, 6, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21009, 109, 10, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21010, 110, 10, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21011, 111, 5, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1),
(21012, 112, 5, 'MOCK', 'NORMAL', '2026-12-07 09:00:00', 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 attraction_id = VALUES(attraction_id), waiting_minutes = VALUES(waiting_minutes),
 data_source = VALUES(data_source), scenario_id = VALUES(scenario_id), record_time = VALUES(record_time),
 created_by = VALUES(created_by), is_demo = VALUES(is_demo), deleted = 0;

-- 排队：WEEKEND_PEAK（10:00）
INSERT INTO queue_record
(id, attraction_id, waiting_minutes, data_source, scenario_id, record_time, created_by, is_demo)
VALUES
(22001, 101, 12, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22002, 102, 10, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22003, 103, 28, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22004, 104, 25, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22005, 105, 30, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22006, 106, 22, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22007, 107, 18, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22008, 108, 15, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22009, 109, 24, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22010, 110, 20, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22011, 111, 10, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1),
(22012, 112, 8, 'MOCK', 'WEEKEND_PEAK', '2026-12-07 10:00:00', 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 attraction_id = VALUES(attraction_id), waiting_minutes = VALUES(waiting_minutes),
 data_source = VALUES(data_source), scenario_id = VALUES(scenario_id), record_time = VALUES(record_time),
 created_by = VALUES(created_by), is_demo = VALUES(is_demo), deleted = 0;

-- 排队：HOLIDAY_JAM（11:00）
INSERT INTO queue_record
(id, attraction_id, waiting_minutes, data_source, scenario_id, record_time, created_by, is_demo)
VALUES
(23001, 101, 20, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23002, 102, 18, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23003, 103, 45, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23004, 104, 40, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23005, 105, 42, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23006, 106, 35, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23007, 107, 30, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23008, 108, 26, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23009, 109, 38, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23010, 110, 32, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23011, 111, 15, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1),
(23012, 112, 12, 'MOCK', 'HOLIDAY_JAM', '2026-12-07 11:00:00', 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 attraction_id = VALUES(attraction_id), waiting_minutes = VALUES(waiting_minutes),
 data_source = VALUES(data_source), scenario_id = VALUES(scenario_id), record_time = VALUES(record_time),
 created_by = VALUES(created_by), is_demo = VALUES(is_demo), deleted = 0;

-- 公告
INSERT INTO system_notice
(id, title, content, status, publish_time, created_by, is_demo)
VALUES
(3001, '周末客流提示', '周末 14:00—16:00 为客流高峰，建议错峰游玩。', 1, '2026-12-05 09:00:00', 'demo-seed', 1),
(3002, '雪天路滑提醒', '园区部分路面结冰，请穿着防滑雪地靴。', 1, '2026-12-06 08:30:00', 'demo-seed', 1),
(3003, '元旦活动预告（草稿）', '元旦期间将开放夜间冰灯专场，具体时间待定。', 0, NULL, 'demo-seed', 1)
ON DUPLICATE KEY UPDATE
 title = VALUES(title), content = VALUES(content), status = VALUES(status),
 publish_time = VALUES(publish_time), created_by = VALUES(created_by),
 is_demo = VALUES(is_demo), deleted = 0;

-- 历史路线快照
INSERT INTO route_record
(id, user_id, route_name, preference, start_area_id, max_duration,
 total_wait_minutes, total_walk_minutes, crowd_cost, total_cost,
 computed_at, algorithm_version, graph_version, scenario_id, data_source, is_demo)
VALUES
(7001, 1001, '演示路线：冰雪娱乐优先', 'LESS_QUEUE', 1, 180,
 46, 12, 0.6000, 0.5000,
 '2026-12-07 10:30:00', 'route-v1', 'park-graph-v1', 'WEEKEND_PEAK', 'MOCK', 1)
ON DUPLICATE KEY UPDATE
 user_id = VALUES(user_id), route_name = VALUES(route_name), preference = VALUES(preference),
 start_area_id = VALUES(start_area_id), max_duration = VALUES(max_duration),
 total_wait_minutes = VALUES(total_wait_minutes), total_walk_minutes = VALUES(total_walk_minutes),
 crowd_cost = VALUES(crowd_cost), total_cost = VALUES(total_cost), computed_at = VALUES(computed_at),
 algorithm_version = VALUES(algorithm_version), graph_version = VALUES(graph_version),
 scenario_id = VALUES(scenario_id), data_source = VALUES(data_source),
 is_demo = VALUES(is_demo), deleted = 0;

INSERT INTO route_item
(id, route_id, attraction_id, `sequence`, wait_minutes, crowd_level, walk_minutes_from_previous, data_quality)
VALUES
(7101, 7001, 103, 1, 28, 'CROWDED', 3, 'KNOWN'),
(7102, 7001, 107, 2, 18, 'SMOOTH', 9, 'KNOWN')
ON DUPLICATE KEY UPDATE
 route_id = VALUES(route_id), attraction_id = VALUES(attraction_id), `sequence` = VALUES(`sequence`),
 wait_minutes = VALUES(wait_minutes), crowd_level = VALUES(crowd_level),
 walk_minutes_from_previous = VALUES(walk_minutes_from_previous), data_quality = VALUES(data_quality);

-- 收藏（逻辑删除后再次收藏应恢复本行）
INSERT INTO user_favorite
(id, user_id, attraction_id, is_demo, deleted)
VALUES
(6001, 1001, 103, 1, 0)
ON DUPLICATE KEY UPDATE
 is_demo = VALUES(is_demo), deleted = 0;

-- 预警（HOLIDAY_JAM 场景下的红色预警）
INSERT INTO warning_record
(id, area_id, level, crowd_index, status, trigger_time, last_over_time,
 handled_by, handled_time, handle_reason, notice, resolved_time,
 scenario_id, data_source, is_demo)
VALUES
(4001, 2, 'RED', 92.00, 0, '2026-12-07 11:00:00', '2026-12-07 11:00:00',
 NULL, NULL, NULL, NULL, NULL, 'HOLIDAY_JAM', 'MOCK', 1)
ON DUPLICATE KEY UPDATE
 area_id = VALUES(area_id), level = VALUES(level), crowd_index = VALUES(crowd_index),
 status = VALUES(status), trigger_time = VALUES(trigger_time), last_over_time = VALUES(last_over_time),
 handled_by = VALUES(handled_by), handled_time = VALUES(handled_time), handle_reason = VALUES(handle_reason),
 notice = VALUES(notice), resolved_time = VALUES(resolved_time), scenario_id = VALUES(scenario_id),
 data_source = VALUES(data_source), is_demo = VALUES(is_demo), deleted = 0;

-- 反馈
INSERT INTO feedback
(id, user_id, content, contact, status, is_demo)
VALUES
(8001, 1001, '演示反馈：希望增加路线分享给同行人的功能。', 'demo@example.com', 0, 1)
ON DUPLICATE KEY UPDATE
 user_id = VALUES(user_id), content = VALUES(content), contact = VALUES(contact),
 status = VALUES(status), is_demo = VALUES(is_demo), deleted = 0;
