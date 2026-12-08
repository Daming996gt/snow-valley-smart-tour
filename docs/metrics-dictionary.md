# 《雪谷智游》首页与驾驶舱指标字典（步骤 10）

- 版本：v1.0
- 日期：2026-12-07
- 对应接口：`GET /home/overview`、`GET /home/hot-attractions`、`GET /home/crowd-summary`、`GET /home/notices`、`GET /admin/dashboard`
- 业务时区：`Asia/Shanghai`
- 数据来源枚举：`MOCK` / `MANUAL`（读取兼容 `DEVICE`）
- 当前数据规则：`deleted=0` + 当前场景 + 当前来源 + `record_time <= 查询时刻`，按 `record_time DESC, id DESC` 取每个区域/项目的最新一条；实现为 `CurrentDataService`，首页、驾驶舱、预警与算法共用，不跨场景、不跨来源补值。
- 缺失规则：缺失值为 `null`，不补 0；全园无记录时不返回虚构人数。人数类指标均为“区域人数快照”，不是累计入园人数。

## 1. 通用统计元信息（所有首页/驾驶舱响应）

| 字段 | 取值规则 | 说明 |
| --- | --- | --- |
| `scenarioId` | 当前生效场景；`/home/overview` 与 `/admin/dashboard` 支持 `scenarioId` 查询参数覆盖 | 非法值返回 400 |
| `dataSource` | `park_info.current_data_source` | 场景与来源必须成对使用 |
| `scenarioRevision` | `park_info.scenario_revision` | 用于识别场景切换后的统计版本 |
| `computedAt` | 服务端查询时刻，按 `Asia/Shanghai` 输出 | 与业务数据快照时间区分 |
| `snapshotTime` | 已覆盖记录中最大的 `record_time` | 无记录时为 `null` |
| `scope` | 首页客流：`OPEN_AREA_SNAPSHOT`；驾驶舱：`CURRENT_SCENARIO_OPEN_AREAS` | 明确统计范围 |
| `missingAreas` | 当前场景/来源下无有效记录的开放区域 `area_code` 列表 | 仅统计 `is_open=1` 的未删除区域 |

## 2. 首页客流概况 `/home/crowd-summary`

统计范围：`park_area.deleted=0 AND is_open=1` 的开放区域。
输入：`CurrentDataService.latestCrowdByArea` 返回的每个区域最新记录。

| 字段 | 定义 | 查询/计算规则 | 缺失处理 |
| --- | --- | --- | --- |
| `snapshotTime` | 快照时刻 | 已覆盖区域 `record_time` 的最大值 | 无记录为 `null` |
| `dataAvailable` | 区域覆盖是否完整 | 开放区域全部存在当前记录时为 `true` | 无开放区域为 `false` |
| `snapshotConsistent` | 快照是否一致 | 已覆盖区域的 `record_time` 去重后恰好 1 个值 | 无记录为 `false` |
| `totalVisitors` | **当前场景的区域人数合计** | `sum(visitor_count)`，仅当 `dataAvailable=true` 且 `snapshotConsistent=true` | 否则为 `null`，不展示合计 |
| `totalVisitorsAvailable` | 合计是否可用 | 同 `totalVisitors` 的展示条件 | `false` |
| `totalVisitorsLabel` | 展示名称 | 固定为“当前场景的区域人数合计” | 前端不得写成“今日入园人数” |
| `avgCrowdIndex` | 平均拥挤指数 | 已覆盖开放区域 `crowd_index` 的算术平均，HALF_UP 保留 2 位小数 | 无覆盖记录为 `null` |
| `maxCrowdIndex` | 最大拥挤指数 | 已覆盖开放区域 `crowd_index` 的最大值，保留 2 位小数 | 无覆盖记录为 `null` |
| `crowdedAreaCount` | 拥挤区域数 | 等级指数 `ceil(crowd_index) >= 61` 的已覆盖开放区域数（CROWDED + HIGHLY_CROWDED） | 无覆盖记录为 `0` |
| `level` | 总体拥挤等级 | 对 `avgCrowdIndex` 按 D13 取等级指数后分级；等级边界 0—30 / 31—60 / 61—80 / 81—100 | 无覆盖记录为 `null` |
| `note` | 口径说明 | 场景、来源、缺失区域、快照一致性、非累计入园说明 | — |

> 关闭区域（`is_open=0`）不进入合计、均值和缺失列表；区域人数合计不累加历史记录。

## 3. 热门项目 `/home/hot-attractions` 与首页 `hotAttractions`

| 指标 | 定义 | 规则 |
| --- | --- | --- |
| 候选集 | 开放项目 | `attraction.deleted=0 AND status=1` |
| 热门排序 | `sort_weight` 降序 | 相同权重按 `id` 升序；不使用截图或写死名单 |
| `limit` | 返回条数 | 默认 5，允许 1—10，超出返回 400 |
| `waitMinutes` | 当前等待时间 | 当前场景/来源最新排队记录；无记录为 `null`，`dataQuality=UNKNOWN` |
| `crowdIndex` / `crowdLevel` | 项目所属区域拥挤度 | 复用该区域当前客流记录；无区域客流时为 `null` |
| 查询次数 | 固定 5 次 | 园区信息、区域、项目、当前客流、当前排队各 1 次批量查询；不逐个项目查库 |

## 4. 首页概况 `/home/overview`

| 字段 | 来源 |
| --- | --- |
| `park` | `ParkInfo`（园区静态配置与当前场景/来源） |
| `crowd` | 同第 2 节，复用同一聚合结果 |
| `notices` | `NoticeService.publishedForHome(3)`；只返回已发布且自动引导未失效的公告 |
| `hotAttractions` | 同第 3 节，默认 5 条，批量装配 |
| `recommendedRoute` | 首版路线算法未接入首页，固定 `null`；不返回示例路线或外部截图数值 |
| `routeEntry.available` | 固定 `false`；仅提供“选择起点和项目”的引导按钮，不展示硬编码算法卡片 |

## 5. 管理端驾驶舱 `/admin/dashboard`

统计范围：当前场景/来源下的开放区域与开放项目；允许 `scenarioId` 参数切换统计场景，来源仍取当前生效来源。

### 5.1 KPI

| 字段 | 定义 | 规则 | 缺失处理 |
| --- | --- | --- | --- |
| `totalVisitors` | 当前场景的区域人数合计 | 同第 2 节；仅覆盖完整且快照一致时有值 | 否则 `null` |
| `totalVisitorsLabel` | 展示名称 | “当前场景的区域人数合计” | — |
| `avgCrowdIndex` | 开放区域平均拥挤指数 | 同第 2 节 | 无记录 `null` |
| `crowdedAreaCount` | 拥挤开放区域数 | 等级指数 ≥61 | `0` |
| `openAttractionCount` | 开放项目数 | `attraction.deleted=0 AND status=1` 计数 | `0` |
| `avgWaitMinutes` | 平均等待分钟 | 开放项目中有当前排队记录项目的 `waiting_minutes` 算术平均，HALF_UP 保留 2 位 | 无记录 `null` |
| `activeWarningCount` | 有效预警数 | 当前场景/来源、`resolved_time IS NULL` 的预警数（含人工确认后仍超限） | `0` |
| `todayWarningCount` | 当日预警数 | `trigger_time` 落在 `Asia/Shanghai` 当日 `00:00:00` 至查询时刻，包含已恢复/已关闭预警 | `0` |
| `todayVisitors` | 今日入园人数 | 首版无入园事件数据，固定 `null` | 页面显示“暂无数据”，不得用区域快照累加 |

### 5.2 拥挤分布 `crowdDistribution`

| 字段 | 定义 |
| --- | --- |
| `smooth` | 已覆盖开放区域中等级 SMOOTH（0—30）的数量 |
| `moderate` | 等级 MODERATE（31—60）的数量 |
| `crowded` | 等级 CROWDED（61—80）的数量 |
| `highlyCrowded` | 等级 HIGHLY_CROWDED（81—100）的数量 |
| `unknown` | 无当前记录的开放区域数量；与 `missingAreas.length` 一致 |

### 5.3 排行与趋势

| 字段 | 定义 | 排序/聚合 | 缺失处理 |
| --- | --- | --- | --- |
| `areaRanking` | 有当前客流记录的开放区域 | `visitorCount` 降序，其次 `crowdIndex` 降序、`areaId` 升序；不补未知区域 | 无记录的区域不出现在排行，列入 `missingAreas` |
| `waitRanking` | 开放项目中有等待记录的等待排行 | `waitMinutes` 降序、`attractionId` 升序；最多 10 条 | 未知等待不入榜；KPI 仍按所有已知等待求平均 |
| `crowdTrend` | 当日按小时分桶的客流趋势 | 桶键 `yyyy-MM-dd HH:00`；`avgVisitors=AVG(visitor_count)`、`avgCrowdIndex=AVG(crowd_index)`、`maxCrowdIndex=MAX(crowd_index)`；`aggregation=AVG` | 无数据的桶省略，不补 0；不是累计入园人数 |

趋势统计区间：`Asia/Shanghai` 当日 `00:00:00` 至查询时刻；只使用当前场景与当前来源的快照，不跨场景拼接。

### 5.4 预警汇总与列表

| 字段 | 定义 | 规则 |
| --- | --- | --- |
| `warningSummary.unhandled` | 未处理有效预警数 | `resolved_time IS NULL AND status=0` |
| `warningSummary.yellow` | 黄色有效预警数 | `resolved_time IS NULL AND level='YELLOW'` |
| `warningSummary.red` | 红色有效预警数 | `resolved_time IS NULL AND level='RED'` |
| `warnings` | 有效预警列表 | 当前场景/来源、未恢复，按 `trigger_time DESC, id DESC`，最多 10 条；字段同 `Warning` |
| 场景隔离 | 旧场景不泄漏 | 所有预警统计与列表都强制 `scenario_id + data_source` 过滤 |

## 6. 验收检查点

1. **可追溯**：本文件每个指标都能在 `HomeService`、`DashboardService`、`CrowdSnapshotAssembler`、`WarningRecordMapper`、`CrowdDataMapper` 中找到对应查询或计算。
2. **无外部数值**：热门排序、开放项目数、预警数、趋势均来自数据库当前查询，不引用设计截图或示例常量。
3. **无虚假累计入园**：`todayVisitors` 固定 `null`；`totalVisitors` 仅在同场景、同来源、同一快照时刻且覆盖完整时展示，并明确标注为“当前场景的区域人数合计”。
4. **场景一致性**：切换场景后 `scenarioId`、`scenarioRevision`、客流、排队、预警与趋势一起变化；旧场景数据不得出现在当前响应。
5. **缺失一致性**：空库或部分缺失时，人数合计为 `null`，缺失区域进入 `missingAreas`，均值只基于已覆盖区域，不把未知显示为 0。
6. **N+1 约束**：首页与驾驶舱固定使用批量查询（园区 1—2、区域 1、项目 1、当前客流 1、当前排队 1、预警 1—2、趋势 1、公告 1），查询次数不随区域或项目数量增长；实测 `/home/overview` 7 条 SQL、`/admin/dashboard` 8 条业务 SQL（另 1 条为管理员身份回查）。
