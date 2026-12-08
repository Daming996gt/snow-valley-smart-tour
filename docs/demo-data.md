# 演示样本说明（步骤 04）

- 数据来源：`MOCK`，全部行 `is_demo = 1`
- 固定时间：`2026-12-07 09:00 / 10:00 / 11:00`，便于复现，不代表真实监测
- 脚本：[data.sql](file:///d:/bx/snow-valley-server/src/main/resources/db/data.sql)、[reset-demo.sql](file:///d:/bx/snow-valley-server/src/main/resources/db/reset-demo.sql)
- 初始化/重置：`scripts/db-init.ps1`、`scripts/db-migrate.ps1`、`scripts/reset-demo.ps1`

## 1. 覆盖概况

| 对象 | 数量 | 说明 |
| --- | --- | --- |
| 区域 | 6 | R01—R06，每个区域 2 个项目 |
| 项目 | 12 | 覆盖观光、娱乐、滑雪、亲子、餐饮、服务 |
| 场景 | 3 | NORMAL、WEEKEND_PEAK、HOLIDAY_JAM |
| 客流记录 | 18 | 每场景 6 条 |
| 排队记录 | 36 | 每场景 12 条，覆盖全部项目 |
| 公告 | 3 | 2 条已发布、1 条草稿 |
| 演示游客 | 1 | `id=1001`，匿名 |
| 历史路线 | 1 | `id=7001`，2 个明细 |
| 收藏 | 1 | 用户 1001 → 项目 103 |
| 预警 | 1 | HOLIDAY_JAM 下 R02 红色预警 |
| 反馈 | 1 | 用户 1001 |

## 2. 区域与项目

| 区域 | 名称 | 容量 | 项目 |
| --- | --- | --- | --- |
| R01 | 园区入口区 | 200 | 雪谷之门（101）、冰雪邮局（102） |
| R02 | 冰雪娱乐区 | 200 | 冰雪滑梯（103）、雪圈滑道（104） |
| R03 | 滑雪体验区 | 150 | 初级滑雪道（105）、雪地摩托（106） |
| R04 | 冰雕观赏区 | 200 | 冰雕长廊（107）、冰灯艺术馆（108） |
| R05 | 亲子互动区 | 200 | 亲子雪堡（109）、雪地转转（110） |
| R06 | 休息服务区 | 100 | 暖屋餐厅（111）、雪具租赁（112） |

容量与坐标为演示假设，不来自真实测绘。

## 3. 客流矩阵（MOCK）

| 区域 | NORMAL 人数 / 指数 / 等级 | WEEKEND_PEAK | HOLIDAY_JAM |
| --- | --- | --- | --- |
| R01 | 70 / 35.00 / MODERATE | 90 / 45.00 / MODERATE | 130 / 65.00 / CROWDED |
| R02 | 100 / 50.00 / MODERATE | 150 / 75.00 / CROWDED | 184 / 92.00 / HIGHLY_CROWDED |
| R03 | 60 / 40.00 / MODERATE | 98 / 65.33 / CROWDED | 128 / 85.33 / HIGHLY_CROWDED |
| R04 | 50 / 25.00 / SMOOTH | 80 / 40.00 / MODERATE | 140 / 70.00 / CROWDED |
| R05 | 90 / 45.00 / MODERATE | 140 / 70.00 / CROWDED | 176 / 88.00 / HIGHLY_CROWDED |
| R06 | 30 / 30.00 / SMOOTH | 55 / 55.00 / MODERATE | 60 / 60.00 / MODERATE |

等级按 D13：`levelIndex = ceil(index)`，0 保持 0。65.33 → 66 属 CROWDED；85.33 → 86 属 HIGHLY_CROWDED。

## 4. 排队矩阵（分钟）

| 项目 | NORMAL | WEEKEND_PEAK | HOLIDAY_JAM |
| --- | --- | --- | --- |
| 101 雪谷之门 | 5 | 12 | 20 |
| 102 冰雪邮局 | 5 | 10 | 18 |
| 103 冰雪滑梯 | 12 | 28 | 45 |
| 104 雪圈滑道 | 10 | 25 | 40 |
| 105 初级滑雪道 | 15 | 30 | 42 |
| 106 雪地摩托 | 12 | 22 | 35 |
| 107 冰雕长廊 | 8 | 18 | 30 |
| 108 冰灯艺术馆 | 6 | 15 | 26 |
| 109 亲子雪堡 | 10 | 24 | 38 |
| 110 雪地转转 | 10 | 20 | 32 |
| 111 暖屋餐厅 | 5 | 10 | 15 |
| 112 雪具租赁 | 5 | 8 | 12 |

## 5. 用于算法验证的样本

- 同一场景下所有项目都有等待时间，可验证“总等待与顺序无关”（D04）。
- WEEKEND_PEAK 下等待最高的三个项目：105（30）、103（28）、104（25）。
- HOLIDAY_JAM 下 R02、R03、R05 为高拥挤区域，可验证“必经拥挤区域保留到访并提示”。
- R01 为默认起点；六个区域两两之间存在演示边权，路网版本 `park-graph-v1`（步骤 11 落地，R06 连边为新增演示假设）。
- 项目 101—112 全部开放，关闭项目的错误分支需通过管理端临时修改 `status` 验证。

## 6. 收藏恢复样本

`user_favorite` 固定行：`id=6001, user_id=1001, attraction_id=103`，`(user_id, attraction_id)` 唯一。

验证步骤：

```sql
UPDATE user_favorite SET deleted = 1 WHERE user_id = 1001 AND attraction_id = 103;

INSERT INTO user_favorite (user_id, attraction_id, is_demo)
VALUES (1001, 103, 1)
ON DUPLICATE KEY UPDATE deleted = 0;

SELECT deleted FROM user_favorite WHERE user_id = 1001 AND attraction_id = 103;
-- 期望 0，且未产生第二行
```

## 7. 初始化与重置

```powershell
$env:DB_USERNAME="snow_valley"
$env:DB_PASSWORD="<本地密码>"
powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1
```

重置：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\reset-demo.ps1 -Environment demo -ConfirmReset -EnvFile .\deploy\env\demo.env
```

安全行为：

- 初始化建表使用 `IF NOT EXISTS`，重复执行不破坏已有结构。
- 演示数据使用固定主键 + `ON DUPLICATE KEY UPDATE`，重复执行不会产生重复行。
- 重置删除 `is_demo = 1` 的瞬时业务行；真实业务数据（`is_demo = 0`）保留。
- 区域、项目、游客种子行不删除，由 `data.sql` 按固定主键恢复，避免真实外键引用导致 `FK RESTRICT`。
- 必须显式传 `-Environment demo -ConfirmReset`；不执行 `DROP DATABASE`。
- 执行前后按表输出 `total / demo / real` 行数，`real` 行数变化即失败。

## 8. 预期校验结果

| 校验 | 期望 |
| --- | --- |
| 业务表数量 | 14 |
| `park_area` 演示行 | 6 |
| `attraction` 每区域行数 | 2 |
| `crowd_data` 每场景行数 | 6 |
| `queue_record` 每场景行数 | 12 |
| 客流人数与指数一致性 | `index = round(visitor / capacity * 100, 2)` |
| 收藏恢复后行数 | 1，`deleted = 0` |
| 演示重置后重复初始化 | 行数不变 |

## 9. 未执行说明

本机未安装 MySQL，所有脚本未实际执行；以上结果为设计预期，不是实测结论。文本级检查结果见 `docs/progress.md`。
