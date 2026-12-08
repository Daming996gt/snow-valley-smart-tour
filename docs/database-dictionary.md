# 数据库数据字典（步骤 04）

- 数据库：`snow_valley`
- 版本：MySQL 8.4 LTS，`utf8mb4` / `utf8mb4_general_ci`，InnoDB
- 脚本：
  - 手工初始化：[schema.sql](file:///d:/bx/snow-valley-server/src/main/resources/db/schema.sql)
  - 版本化迁移：[V1__init_schema.sql](file:///d:/bx/snow-valley-server/src/main/resources/db/migration/V1__init_schema.sql)
  - 演示数据：[data.sql](file:///d:/bx/snow-valley-server/src/main/resources/db/data.sql)
  - 演示重置：[reset-demo.sql](file:///d:/bx/snow-valley-server/src/main/resources/db/reset-demo.sql)

> `schema.sql` 由 `V1__init_schema.sql` 加数据库头生成，表结构以 V1 为准。

## 1. 通用约定

| 项 | 约定 |
| --- | --- |
| 主键 | `BIGINT AUTO_INCREMENT`，接口层以字符串输出 |
| 时间 | `DATETIME`，业务时区 Asia/Shanghai |
| 审计 | `create_time`、`update_time` 默认 `CURRENT_TIMESTAMP`，`update_time` 自动更新 |
| 逻辑删除 | `deleted TINYINT DEFAULT 0`，1 为已删除 |
| 演示标记 | `is_demo TINYINT DEFAULT 0`，重置只处理 1 |
| 枚举 | 使用 `VARCHAR` + `CHECK`，避免 MySQL `ENUM` 改值成本 |
| 小数 | 指数 `DECIMAL(5,2)`，成本 `DECIMAL(6,4)`，坐标 `DECIMAL(10,4)` |

## 2. 表清单（14 张）

| # | 表名 | 用途 | 关键约束 |
| --- | --- | --- | --- |
| 1 | `sys_user` | 游客与匿名会话 | `openid` 唯一（可空） |
| 2 | `sys_admin` | 管理员 | `username` 唯一；角色 ADMIN / ADMIN_MANAGE；`token_version` 用于令牌失效 |
| 3 | `park_info` | 园区单行配置 | 阈值 `yellow < red ≤ 100`；场景枚举 |
| 4 | `park_area` | 区域 R01—R06 | `area_code` 唯一；`capacity > 0` |
| 5 | `attraction` | 项目 | `area_id` 外键 RESTRICT；`sort_weight ≥ 0` |
| 6 | `crowd_data` | 区域客流快照 | 人数、指数非负；场景/来源枚举 |
| 7 | `queue_record` | 项目排队快照 | 等待分钟非负；含 `scenario_id` |
| 8 | `route_record` | 路线快照主表 | 预算 30—480；成本 0—1 |
| 9 | `route_item` | 路线明细 | `(route_id, sequence)` 唯一 |
| 10 | `user_favorite` | 收藏 | `(user_id, attraction_id)` 唯一 |
| 11 | `warning_record` | 预警 | 等级/状态枚举；含场景与来源 |
| 12 | `system_notice` | 公告 | 状态 0 草稿 / 1 发布 |
| 13 | `feedback` | 反馈 | `user_id` 可空，用户删除置 NULL |
| 14 | `operation_log` | 管理员操作日志 | `admin_id` 外键；只增不改 |

## 3. 超出原表定义的字段（变更说明）

| 表 | 字段 | 原因 | 影响 |
| --- | --- | --- | --- |
| 全部演示表 | `is_demo` | 将重置严格限定在演示数据 | 重置脚本只删 `is_demo=1` |
| `park_info` | `current_scenario_id`、`current_data_source`、`threshold_yellow`、`threshold_red`、`scenario_revision`、`map_config_version`、`map_config` | 场景、来源、阈值、地图配置需要持久化（D11） | 管理端与算法统一读取，避免散落配置 |
| `queue_record` | `scenario_id` | 排队数据需与客流同场景隔离（D11） | 所有当前查询按场景 + 来源 + 最新时间 |
| `warning_record` | `last_over_time`、`handle_reason`、`notice`、`resolved_time`、`scenario_id`、`data_source` | 支持升级/降级/恢复与来源追溯（D12） | 状态机可完整留痕 |
| `system_notice` | `warning_id` | 关联预警处理时发布的自动引导公告（步骤 09，V2 迁移） | 预警恢复/关闭后下架；旧场景公告不进入当前首页 |
| `route_record` | `preference`、`start_area_id`、`max_duration`、`total_wait_minutes`、`total_walk_minutes`、`crowd_cost`、`total_cost`、`computed_at`、`algorithm_version`、`graph_version`、`scenario_id`、`data_source`、`save_token_hash` | 路线为一次性快照，需保存成本分项与版本（D08、D14）；凭据指纹用于幂等 | 历史路线不随实时数据变化 |
| `route_item` | `walk_minutes_from_previous`、`data_quality` | 展示分段步行与缺失数据标记 | `UNKNOWN` 时不伪造等待时间 |
| `attraction` | `sort_weight` | 热门排序 | 与路线偏好解耦 |
| `sys_user` | `is_anonymous` | 匿名游客会话 | 游客身份隔离 |
| `sys_admin` | `role`、`status` | 管理员分级与停用 | 支持 ADMIN / ADMIN_MANAGE |
| `sys_admin` | `token_version` | 资料、角色、状态或密码变更后递增 | JWT 携带 `tv`，不一致返回 401 |
| `operation_log` | `result`、`ip` | 审计需要 | 记录成功与失败 |

`route_item` 与 `operation_log` 不设 `deleted`：前者随路线物理级联，后者为只增审计表。此为例外，已在验收记录中说明。

## 4. 索引

| 表 | 索引 | 用途 |
| --- | --- | --- |
| `crowd_data` | `idx_crowd_area_scenario_time (area_id, scenario_id, data_source, record_time)` | 区域当前值、历史查询 |
| `crowd_data` | `idx_crowd_scenario_time (scenario_id, record_time)` | 场景级趋势 |
| `queue_record` | `idx_queue_attraction_scenario_time (...)` | 项目当前等待 |
| `queue_record` | `idx_queue_scenario_time (...)` | 场景级刷新 |
| `route_record` | `idx_route_user_create (user_id, create_time)` | 历史路线分页 |
| `route_record` | `idx_route_user_computed (user_id, computed_at)` | 时间范围筛选 |
| `route_record` | `uk_route_user_token (user_id, save_token_hash)` | 同一用户与同一推荐凭据重复保存幂等；NULL 不参与唯一冲突 |
| `warning_record` | `idx_warning_area_status_scenario` | 同区域有效预警 |
| `warning_record` | `idx_warning_status_trigger (status, trigger_time)` | 未处理列表 |
| `system_notice` | `idx_notice_status_publish`、`idx_notice_warning` | 首页已发布公告、关联预警公告 |
| `feedback` | `idx_feedback_user_create`、`idx_feedback_status` | 个人反馈与管理列表 |
| `operation_log` | `idx_log_admin_time`、`idx_log_target` | 日志检索 |
| `user_favorite` | `uk_favorite_user_attraction`、`idx_favorite_attraction` | 幂等收藏、项目维度统计 |
| `attraction` | `idx_attraction_area_status`、`idx_attraction_sort` | 区域项目与热门排序 |

## 5. 删除与关联策略

- 区域下存在项目时，`attraction.area_id` 为 `ON DELETE RESTRICT`，不能直接删除区域。
- 项目被排队记录、路线明细、收藏引用时，均 `RESTRICT`，历史路线不会被级联破坏。
- `route_item.route_id` 为 `ON DELETE CASCADE`：删除路线主记录时明细一起清理。
- 用户删除后，反馈 `user_id` 置 NULL；历史路线为 `RESTRICT`，需先处理。
- 业务层一律优先逻辑删除，物理删除仅用于演示重置。

## 6. 初始化与重置

| 操作 | 命令 | 行为 |
| --- | --- | --- |
| 空库初始化 | `scripts/db-init.ps1` | 建库 → 建表（`IF NOT EXISTS`）→ 写入演示数据（`ON DUPLICATE KEY UPDATE`） |
| 重复初始化 | 再次执行同一命令 | 建表跳过；演示数据按固定主键更新，不产生重复 |
| 演示重置 | `scripts/reset-demo.ps1 -Environment demo -ConfirmReset` | 删除 `is_demo=1` 的瞬时业务行；种子目录按固定主键恢复；不 DROP 数据库 |
| 生产初始化 | 只执行 `schema.sql` | 不写入任何 MOCK 样本 |

管理员密码不写入 SQL。后端启动时读取 `ADMIN_INIT_USERNAME` 与 `ADMIN_INIT_PASSWORD`，仅当账号不存在时写入 BCrypt 哈希；未配置则跳过。

## 7. 可复核检查命令（MySQL 8.4.13 已执行初始化与迁移）

```bash
# 表数量应为 14
mysql -u <user> -p -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='snow_valley' AND table_type='BASE TABLE';"

# 区域、项目、场景覆盖
mysql -u <user> -p snow_valley -e "SELECT COUNT(*) AS areas FROM park_area WHERE is_demo=1;"
mysql -u <user> -p snow_valley -e "SELECT area_id, COUNT(*) FROM attraction WHERE is_demo=1 GROUP BY area_id;"
mysql -u <user> -p snow_valley -e "SELECT scenario_id, COUNT(*) FROM crowd_data WHERE is_demo=1 GROUP BY scenario_id;"
mysql -u <user> -p snow_valley -e "SELECT scenario_id, COUNT(*) FROM queue_record WHERE is_demo=1 GROUP BY scenario_id;"

# 关联完整性
mysql -u <user> -p snow_valley -e "SELECT COUNT(*) AS orphan FROM attraction a LEFT JOIN park_area p ON p.id=a.area_id WHERE p.id IS NULL;"

# 收藏取消后可再次收藏（期望 deleted 最终为 0）
mysql -u <user> -p snow_valley -e "UPDATE user_favorite SET deleted=1 WHERE user_id=1001 AND attraction_id=103; INSERT INTO user_favorite (user_id,attraction_id,is_demo) VALUES (1001,103,1) ON DUPLICATE KEY UPDATE deleted=0; SELECT deleted FROM user_favorite WHERE user_id=1001 AND attraction_id=103;"

# 代表性索引
mysql -u <user> -p snow_valley -e "SHOW INDEX FROM crowd_data; SHOW INDEX FROM queue_record; SHOW INDEX FROM route_record;"
```

## 8. 执行说明

步骤 25 已在 MySQL 8.4.13 上执行 `db-init.ps1`、`db-migrate.ps1` 与一次 `reset-demo.ps1`：
空演示库建成 14 张业务表、6 个区域、12 个项目、18 条客流、36 条排队，迁移 V2—V4 识别为已存在。
本节其余 SQL 为可复核命令，未逐条单独执行；结果见 `docs/step25-results.json` 与 `docs/progress.md`。
