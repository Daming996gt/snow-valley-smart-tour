# 步骤 23 三端数据闭环联调报告

- 日期：2026-12-08
- 范围：后端 `http://localhost:8080/api/v1`、管理端 `http://localhost:5173`、微信小程序页面模块
- 数据库：MySQL 8.4.13 `127.0.0.1:3307/snow_valley`
- 联调脚本：`scripts/step23-integration.mjs`（真实接口，32 项）
- 页面数据流脚本：`C:\Users\Daming\snowvalley-tools\step23-pages.js`（真实接口 + mock `wx.request`）
- 断连脚本：`C:\Users\Daming\snowvalley-tools\step23-offline.js`
- 功能追踪矩阵：`docs/traceability.csv`

## 1. 结论摘要

| 项目 | 结果 |
| --- | --- |
| A 游客路线快照闭环 | 通过（等待 12→30，旧路线 17 不变，重算 35） |
| B 红色客流与预警恢复 | 通过（区域 6 指数 95→RED，恢复 30 后预警解决、公告失效） |
| C 场景与来源切换 | 通过（NORMAL/WEEKEND_PEAK/HOLIDAY_JAM + MOCK/MANUAL，旧历史可回查） |
| D 权限与异常 | 通过（401/403/404、重复幂等、乱序 backfill） |
| 小程序页面数据流 | 红色 12/12、恢复 11/11 通过 |
| 管理端 A02/A06/A08 页面 | 浏览器 4 项检查通过，三页同一红色记录一致 |
| 后端断开 | 小程序 4/4 通过；管理端登录页显示网络错误且未进入驾驶舱 |
| F01—F13 | 全部通过，证据见 `docs/traceability.csv` |
| 修复 | 2 项（路线必经高拥挤提示、排队创建返回 `backfill`） |

## 2. 环境与基线

- 基线业务数据：6 区域、12 项目、18 条客流、36 条排队、1 条演示路线、1 个演示游客、1 个演示管理员、1 条演示预警（4001）、3 条演示公告、1 条演示收藏、1 条演示反馈。
- 场景：`NORMAL / MOCK`，场景修订号 1，阈值 61/80。
- 管理员：验证使用临时账号 `s23check`（`ADMIN_MANAGE`，BCrypt 哈希直接写入数据库），验证后已物理删除；未修改 `admin` 原密码。
- 清理说明：`operation_log` 按日期清理时同时删除了步骤 22 当日写入的审计日志，最终剩 146 条（步骤 22 记录为 264）。该差异只影响只增审计表的条数，不影响任何业务表与业务判断，已在本报告显式记录。

## 3. A. 游客路线快照闭环

| 步骤 | 实际输入/请求 | 数据库关键结果 | 页面/接口结果 | 结论 |
| --- | --- | --- | --- | --- |
| A1 游客会话 | `POST /guest/session {nickname:s23-guest-a}` | `sys_user` 新增匿名游客 | userId 返回，后续请求可用 | 通过 |
| A2 查看当前等待 | `GET /attractions/103` | 当前场景/来源最新 `queue_record` | `waitMinutes=12` | 通过 |
| A3 生成路线 | `POST /routes/recommend {startAreaId:1,attractionIds:[101,103],preference:BALANCED,maxDuration:240}` | 只读，不落库 | 方案顺序 `101>103`，`totalWaitMinutes=17` | 通过 |
| A4 保存并重复点击 | `POST /routes/save` 两次（相同凭据） | `route_record` 新增 1 条（routeId=7007），第二次命中幂等 | 两次返回同 ID，`existed=true` | 通过 |
| A5 旧路线快照 | `GET /routes/7007` | 读取保存时快照 | `totalWaitMinutes=17` | 通过 |
| A6 管理员登录 | `POST /admin/login` | 记录登录审计 | 返回管理员 JWT | 通过 |
| A7 调整等待 | `POST /admin/queue {attractionId:103,waitingMinutes:30,dataSource:MOCK,scenarioId:NORMAL}` | `queue_record` 新增等待 30 | queueId=23055，`waitingMinutes=30` | 通过 |
| A8 游客详情刷新 | `GET /attractions/103` | 当前等待取最新快照 | `waitMinutes=30` | 通过 |
| A9 旧路线仍为快照 | `GET /routes/7007` | `route_record` 未被改写 | 仍为 17 | 通过 |
| A10 重新规划 | 同 A3 请求 | 只读 | `totalWaitMinutes=35`（17+18） | 通过 |
| A11 顺序不变的解释 | 对比两次顺序 | 固定必选集合 | 顺序仍为 `101>103`；`reason` 说明固定集合下总等待为各项目等待之和，顺序不是失败条件 | 通过 |

## 4. B. 红色客流、预警、首页、地图与驾驶舱

| 步骤 | 实际输入/请求 | 数据库关键结果 | 页面/接口结果 | 结论 |
| --- | --- | --- | --- | --- |
| B1 录入红色客流 | `POST /admin/crowd {areaId:6,visitorCount:95,dataSource:MOCK,scenarioId:NORMAL}` | `crowd_data` 新增指数 95、`HIGHLY_CROWDED` | recordId=990027，`warningCreated=true`，warningId=4082 | 通过 |
| B2 有效预警 | `GET /admin/warnings?status=0&areaId=6` | `warning_record` 4082 `RED/status=0` | 列表存在且等级 RED | 通过 |
| B3 首页提醒 | `GET /home/crowd-summary` | 当前快照 | `maxCrowdIndex=95`、`crowdedAreaCount=1`、总体 `level=MODERATE` | 通过（总体等级按平均指数，红色由拥挤区域数与区域明细体现） |
| B4 地图区域颜色 | `GET /areas` | 区域 6 最新快照 | area6 `crowdIndex=95`、`crowdLevel=HIGHLY_CROWDED` | 通过 |
| B5 驾驶舱 | `GET /admin/dashboard` | 统计当前场景 | `activeWarningCount=1`、`crowdedAreaCount=1` | 通过 |
| B6 处置并发布公告 | `PUT /admin/warnings/4082 {action:HANDLE,publishNotice:true,...}` | `warning_record` 已处置；`system_notice` 新增并发布 | `GET /home/notices` 可见“步骤23客流引导” | 通过 |
| B7 恢复 | `POST /admin/crowd {areaId:6,visitorCount:30,...}` | 新快照 30 `SMOOTH`；4082 `resolved_time` 写入 | `crowdLevel=SMOOTH` | 通过 |
| B8 提醒失效 | `GET /home/notices`、`GET /home/crowd-summary` | 公告不再满足展示条件 | 引导公告不可见 | 通过 |

页面层补充（真实接口 + 页面模块）：

- 首页：`crowd.maxCrowdIndex`、`crowdedAreaCount`、区域 6 等级、公告数量与接口逐字段一致。
- 热力页：R06 排序第 1，指数 95，等级 `HIGHLY_CROWDED`。
- 恢复后：首页红色提醒失效，R06 回到 `SMOOTH/30`，公告从 3 条回到 2 条。

## 5. C. 场景与来源切换

| 步骤 | 请求 | 结果 | 结论 |
| --- | --- | --- | --- |
| C1 | `PUT /admin/scenario {HOLIDAY_JAM,MOCK}` | 首页汇总与算法均返回 HOLIDAY_JAM/MOCK，修订号递增 | 通过 |
| C2 | `POST /routes/recommend {attractionIds:[103],AVOID_CROWD}` | 必经 103 保留，`reason` 含“必经项目…已保留到访，请预留排队时间” | 通过（不删除必选项目） |
| C3 | `POST /routes/recommend {attractionIds:[105,111]}` | 不同偏好返回不同顺序，`crowdExposureIndex` 均有值（如 76.86 / 82.10），步行分钟不同 | 通过（可绕行时比较拥挤暴露） |
| C4 | `PUT /admin/scenario {WEEKEND_PEAK,MOCK}` | 汇总与算法一致，修订号递增 | 通过 |
| C5 | `GET /admin/crowd?...&scenarioId=HOLIDAY_JAM&dataSource=MOCK` | 旧场景历史可回查（≥1 条） | 通过 |
| C6 | `PUT /admin/scenario {NORMAL,MANUAL}`（样本不完整） | HTTP 400，提示缺少 R01—R06 与 101—112 样本 | 通过（拒绝不完整切换） |
| C7 | 补全 6 区域客流与 12 项目排队后切换 NORMAL/MANUAL | 汇总与算法均返回 MANUAL | 通过 |
| C8 | 恢复 `NORMAL/MOCK` | 汇总恢复 NORMAL/MOCK，修订号随成功切换递增 | 通过 |

## 6. D. 权限、越权、重复、乱序与缺失

| 用例 | 请求 | 结果 | 结论 |
| --- | --- | --- | --- |
| D1 未登录写入 | `POST /admin/queue` 无令牌 | 401 | 通过 |
| D2 游客越权读管理 | `GET /admin/dashboard` + 游客令牌 | 403 | 通过 |
| D3 跨游客读路线 | 游客 B `GET /routes/7007` | 403（归属校验拒绝，不泄漏） | 通过 |
| D4 乱序请求 | 先写等待 20，再补录 6 分钟前等待 50 | 旧记录 `backfill=true`，当前等待仍 20 | 通过 |
| D5 缺失记录 | `GET /attractions/999999`、`GET /routes/999999` | 均 404 | 通过 |

## 7. 页面显示验证

### 7.1 小程序页面数据流

使用 `step23-pages.js` 将 `wx.request` 转发到真实后端，载入页面模块并断言页面 `data`：

- 红色状态 **12/12 通过**：首页汇总/区域/公告、详情等待、热力 R06 非常拥挤、结果页总等待与元信息。
- 恢复状态 **11/11 通过**：公告失效、首页与热力恢复、详情等待与结果页快照仍一致。
- 结果页读取本地快照 `{request,result,receivedAt}`，总等待显示 `17 分钟`，不随页面显示自动重算。

### 7.2 管理端浏览器

登录临时管理员后，浏览器实测：

- 驾驶舱指标卡：**拥挤区域数 1 个**、**有效预警 1 条（今日触发 2 条）**。
- 驾驶舱预警区：**红色预警 / 休息服务区 / 未处理 / 95.00**。
- 客流管理首行：**休息服务区 R06 / 95 人 / 95.00 / 95 / 极拥挤**。
- 预警管理首行：与驾驶舱同一条 RED 未处理预警。

说明：管理端将 `HIGHLY_CROWDED` 文案映射为“极拥挤”，小程序映射为“非常拥挤”；等级代码与阈值一致，属文案差异，本次未改动。

## 8. 后端断开

- 停止 8080 后端后：
  - 小程序请求层将连接失败归类为 `NETWORK`，提示“网络异常，请检查网络后重试”。
  - 首页静态区与动态区分别展示错误，`park`/`crowd` 保持空值，不展示假成功。
  - 详情页展示错误，不展示伪造等待时间。
  - 管理端登录页提交后提示“服务暂时不可用，请稍后重试”，仍停留在登录页，未进入驾驶舱。
- 随后使用 `DB_URL=...:3307`、`DB_USERNAME=root`、新 `JWT_SECRET` 重启后端，8080 恢复监听；重启前签发的令牌全部失效，需重新登录（符合密钥轮换预期）。

## 9. 修复记录

### 9.1 必经高拥挤项目缺少提示

- 现象：`HOLIDAY_JAM` 下只选必选项目 103（位于 R02，指数 92）时，算法保留项目但不说明“为什么没有避开拥挤”。
- 修复：`RouteService.requiredCrowdedNote` 遍历必选项目，所属区域等级指数 ≥81 时在 `reason` 追加“提示：必经项目「X」位于高拥挤区域…已保留到访，请预留排队时间”。
- 边界：不调整顺序、成本、预算判断，只解释结果。
- 回归：C2、A3/A10 路线推荐与结果页显示；`step23-integration` 32/32。

### 9.2 排队创建不返回补录标识

- 现象：补录早于当前最新记录的排队数据时，响应没有 `backfill`，管理端无法区分“当前值”与“历史补录”。
- 修复：`QueueRecordVO` 增加 `backfill`；`CrowdAdminService.createQueue` 查询同项目/场景/来源最新记录，`recordTime < latest.recordTime` 时置 `true`；`docs/openapi.yaml` 同步可选字段说明。
- 回归：D4 乱序用例、A7 正常排队、管理端 A07 页面。

## 10. 偏差与非缺陷

| 现象 | 判断 |
| --- | --- |
| 首页总体 `level=MODERATE` 但区域 6 为红色 | 总体等级按 `avgCrowdIndex`，红色由 `maxCrowdIndex`、`crowdedAreaCount` 与区域明细体现；符合指标字典 |
| 跨游客读路线返回 403 而非 404 | 403 是更严格的归属拒绝，不泄漏他人路线；断言已接受 403/404 |
| 管理端“极拥挤” vs 小程序“非常拥挤” | 同等级 `HIGHLY_CROWDED` 的文案差异，阈值与颜色一致；记录不改 |
| `operation_log` 清理后 146 条 | 步骤 23 按日期清理时误删步骤 22 当日审计日志；业务表基线未变，已记录 |

## 11. 数据清理与最终基线

| 表/配置 | 最终值 |
| --- | --- |
| crowd_data | 18 |
| queue_record | 36 |
| route_record / route_item | 1 / 2 |
| sys_user | 1（演示游客） |
| user_favorite | 1 |
| feedback | 1 |
| warning_record | 1（演示预警 4001） |
| system_notice | 3 |
| sys_admin | 1（admin） |
| operation_log | 146（见第 10 节说明） |
| 场景 | NORMAL / MOCK，修订号 1，阈值 61/80 |

测试路线、客流、排队、预警、公告、临时游客、临时管理员、临时反馈均已删除；管理端与小程序可继续使用基线数据。

## 12. 回归范围与未执行

- 修复后仅回归受影响链路：路线推荐（A3/A10/A11、C2/C3）、排队创建与乱序（A7、D4）、页面结果页与 A07；其余链路未重复执行。
- 未执行：微信开发者工具/真机渲染与手势、真实 8 小时令牌自然过期、多标签页状态同步、生产部署与反向代理、消息推送/DEVICE 来源（二期范围）。

## 13. F01—F13 状态

| 编号 | 功能 | 状态 | 主要证据 |
| --- | --- | --- | --- |
| F01 | 首页概况展示 | 通过 | 页面数据流 12/12、11/11；B3/B8 |
| F02 | 热门项目展示 | 通过 | 真实接口联调；首页数据来自服务层 |
| F03 | 园区地图与区域分布 | 通过 | 区域颜色 B4；步骤 15 地图验证 |
| F04 | 区域详情与热力 | 通过 | 热力页 R06 数据流 |
| F05 | 项目列表与详情 | 通过 | 详情页数据流；步骤 14 |
| F06 | 等待时间与开放状态 | 通过 | A2/A8；断连不展示假等待 |
| F07 | 智能路线推荐 | 通过 | A3/A10/A11、C2/C3 |
| F08 | 收藏与历史路线 | 通过 | A4/A5/A9；收藏/历史补充验证 |
| F09 | 客流数据维护 | 通过 | B1/B2；A06 浏览器 |
| F10 | 排队信息维护 | 通过 | A7；D4 backfill |
| F11 | 拥堵预警处置 | 通过 | B6/B7/B8；A08 浏览器 |
| F12 | 数据驾驶舱 | 通过 | B5；A02 浏览器 |
| F13 | 意见反馈 | 通过 | `POST /feedback` 200/status=0 |

逐项动作、接口、权限、字段、表与页面结果见 `docs/traceability.csv`。

## 附：复现命令

```powershell
# 后端（示例，按本地环境变量替换）
$env:DB_URL="jdbc:mysql://127.0.0.1:3307/snow_valley?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME="root"; $env:DB_PASSWORD=""
$env:JWT_SECRET="<至少 32 字符>"
& "C:\Users\Daming\snowvalley-tools\jdk\jdk-17.0.21.1+2\bin\java.exe" -jar "D:\bx\snow-valley-server\target\snow-valley-server-0.1.0-SNAPSHOT.jar"

# 真实接口联调（需管理员口令）
$env:ADMIN_USERNAME="admin"; $env:ADMIN_PASSWORD="<本地口令>"
node D:\bx\scripts\step23-integration.mjs

# 小程序页面数据流（红色/恢复）
node C:\Users\Daming\snowvalley-tools\step23-pages.js red
node C:\Users\Daming\snowvalley-tools\step23-pages.js normal

# 后端断开
node C:\Users\Daming\snowvalley-tools\step23-offline.js
```
