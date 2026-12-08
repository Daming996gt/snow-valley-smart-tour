# 开发进度记录

> 规则：每步结束更新本文件；未执行的检查写“未执行”，不得写成“通过”。

## 当前状态

- 阶段：步骤 26（演示脚本与交付验收）
- 状态：步骤 08—25 代码完成；步骤 12 单元测试 5 项与 API 自动化 90 项、步骤 13 框架验证 163+10 项、步骤 14 联调 41 项 + 页面生命周期 11 项、步骤 15 地图/热力 151+38 项、步骤 16 真实接口 46 项 + 页面数据流 85 项、步骤 17 管理端构建与浏览器 9 项、步骤 18 真实接口 31 项与浏览器 9 项、步骤 19 真实接口 41 项与浏览器 17 项检查（1 项来源默认问题修正后复验通过）、步骤 20 真实接口 101 项检查（4 项测试预期偏差，实际指标一致）与浏览器 17 项检查（故障注入降级与控制台告警复验通过）、步骤 21 后端真实接口 34 项与小程序页面数据流 32 项、步骤 22 真实接口与校验 22 项、管理端构建与浏览器 3 组检查完成、步骤 23 真实接口闭环 32/32 + 小程序页面数据流 12/12 与 11/11 + 管理端浏览器 4 项 + 断连 4/4 通过、步骤 24 单元测试 33/33 + 真实接口 35/35 + 性能三接口顺序与 20 并发 p95 达标且错误率 0 通过、步骤 25 部署验证 18/18 通过（空库初始化、迁移、缺失配置、重启保留、演示重置、前端无数据库坐标、管理端断连降级）；步骤 26 演示脚本、验收清单、用户手册、技术说明、已知限制、交付目录完成，同一可重置环境接口级演练三次各 34/34 通过；部署包已构建但未发布外部服务，微信开发者工具与真机未执行
- 日期：2026-12-08
- 项目根目录：`d:\bx`

## 已完成

| 步骤 | 内容 | 产出 | 验证 |
| --- | --- | --- | --- |
| 00 | 通读设计说明书 V1.0 | — | 文本完整提取 |
| 01 | 固化 17 条需求口径 | `docs/decisions.md` | 人工核对章节号 |
| 01 | 环境基线实测 | `docs/decisions.md` D17 | Java/Maven/MySQL 未找到；Node v26.13.1 |
| 02 | OpenAPI、示例、权限矩阵、版本 | `docs/openapi.yaml` 等 | Redocly 0 error；62 操作一致 |
| 03 | 三端工程骨架 | `snow-valley-*` | 管理端构建与启动通过；后端/小程序启动未验证 |
| 04 | 14 张表 DDL 与版本化迁移 | `db/schema.sql`、`db/migration/V1__init_schema.sql` | 14 表名完全匹配；11 个外键；34 个 CHECK |
| 04 | 三场景演示数据 | `db/data.sql` | 6 区域、12 项目、18 客流、36 排队、ID 无重复 |
| 04 | 演示重置 | `db/reset-demo.sql` | 只删除 `is_demo = 1` 的行 |
| 04 | 管理员环境变量初始化 | `config/AdminBootstrapRunner.java`、`pom.xml` | ✅ 启动时自动创建 admin（ADMIN_MANAGE） |
| 04 | 数据字典与样本说明 | `docs/database-dictionary.md`、`docs/demo-data.md` | — |
| 05 | 统一响应、业务码、分页与异常 | `common/Result.java`、`ResultCode.java`、`PageResult.java`、`BusinessException.java`、`GlobalExceptionHandler.java`、`dto/PageQuery.java` | ✅ 静态检查 + 运行验证通过 |
| 05 | 分页插件、逻辑删除、审计时间 | `config/MyBatisPlusConfig.java`、`config/AuditMetaObjectHandler.java` | ✅ 静态检查 + 运行验证通过 |
| 05 | 访问日志、业务码回写、CORS、启动校验 | `config/AccessLogFilter.java`、`config/ResultCodeAdvice.java`、`config/CorsConfig.java`、`config/StartupConfigValidator.java` | ✅ 静态检查 + 运行验证通过 |
| 05 | 最小健康检查与公开视图 | `controller/HealthController.java`、`vo/HealthVO.java` | ✅ 静态检查 + 运行验证通过 |
| 05 | 开发调试入口与契约同步 | `pom.xml`（springdoc 3.2.1）、`docs/openapi.yaml`、`docs/permission-matrix.csv` | Redocly 0 error；63 操作 / 49 路径 |
| 06 | JWT 签发与严格校验 | `security/JwtService.java`、`JwtClaims.java`、`TokenValidationException.java` | ✅ 静态检查 + 运行验证通过 |
| 06 | 身份拦截与角色策略 | `security/JwtAuthInterceptor.java`、`AuthPrincipal.java`、`config/AuthWebConfig.java` | ✅ 静态检查 + 运行验证通过 |
| 06 | 管理员登录与登录审计 | `controller/AdminAuthController.java`、`service/AuthService.java`、`mapper/SysAdminMapper.java`、`mapper/OperationLogMapper.java` | ✅ 静态检查 + 运行验证通过 |
| 06 | 匿名游客会话与 users/me | `controller/GuestAuthController.java`、`mapper/SysUserMapper.java`、`vo/AuthSessionVO.java`、`vo/GuestProfileVO.java` | ✅ 静态检查 + 运行验证通过 |
| 06 | 鉴权说明 | `docs/auth.md` | — |
| 07 | 园区、地图、区域公开查询 | `controller/ParkController.java`、`AreaController.java`、`service/ParkQueryService.java` | ✅ 静态检查 + 运行验证通过 |
| 07 | 项目列表、分类、详情、状态查询 | `controller/AttractionController.java`、`dto/AttractionQuery.java`、`vo/AttractionVO.java` | ✅ 静态检查 + 运行验证通过 |
| 07 | 管理端区域/项目增删改 | `controller/AdminAreaController.java`、`AdminAttractionController.java`、`service/ParkAdminService.java` | ✅ 静态检查 + 运行验证通过 |
| 07 | 坐标、容量、区域约束与逻辑删除 | `dto/AreaUpsertRequest.java`、`AttractionUpsertRequest.java`、`entity/ParkArea.java`、`ParkAttraction.java` | ✅ 静态检查 + 运行验证通过 |
| 07 | 管理写操作审计 | `service/AuditLogService.java`、`mapper/OperationLogMapper.java` | ✅ 静态检查 + 运行验证通过 |
| 07 | 接口样例 | `docs/park-examples.json` | 示例已按契约与演示数据编写 |
| 10 | 首页聚合与驾驶舱 | `controller/HomeController.java`、`AdminDashboardController.java`、`service/HomeService.java`、`DashboardService.java`、`CrowdSnapshotAssembler.java`、`vo/CrowdSummaryVO.java`、`HomeOverviewVO.java`、`DashboardVO.java` | ✅ 114 项实测通过；查询次数固定，无 N+1 |
| 10 | 指标字典 | `docs/metrics-dictionary.md` | 每个指标均有查询/计算规则与缺失口径 |
| 11 | 路网与成本计算 | `resources/config/park-graph-v1.json`、`algorithm/graph/**`、`algorithm/cost/**`、`src/test/java/.../RouteGraphCostTest.java`、`docs/route-graph.md` | ✅ 9 项单元测试通过；R06 连边标注演示假设 |
| 12 | 路线搜索与推荐接口 | `algorithm/route/RouteSearcher.java`、`RouteSearchOutcome.java`、`service/RouteService.java`、`controller/RouteController.java`、`dto/RouteRecommendRequest.java`、`vo/RouteRecommendResultVO.java`、`src/test/java/.../RouteSearcherTest.java` | ✅ 5 项搜索单元测试 + 90 项 API 自动化通过；只读不写历史 |
| 12 | 推荐契约同步 | `docs/openapi.yaml`（RoutePlan 工程补充字段、AlgorithmDebug、示例） | ✅ 与实现字段一致 |
| 13 | 小程序公共框架 | `app.json`、`app.js`、`config/env.js`、`services/*`、`utils/storage.js`、`utils/format.js`、7 个公共组件、P01—P12 页面壳 | ✅ 163 项静态/模拟验证 + 10 项真实接口联调；开发者工具未执行 |
| 14 | 首页、项目列表与详情 | `services/home.js`、`utils/plan.js`、`pages/home/index.*`、`pages/attraction/list.*`、`pages/attraction/detail.*`、`components/attraction-card/*` | ✅ 41 项真实接口 + 11 项页面生命周期验证；关闭项目/计划去重/定时器/乱序保护通过 |
| 17 | 管理端布局与登录 | `router/menu.js`、`layouts/AdminLayout.vue`、`views/LoginView.vue`、`utils/request.js`、`stores/auth.js`、`auth/session.js`、`ForbiddenView.vue`、`PlaceholderView.vue`、`directives/permission.js`、`composables/usePagination.js` | ✅ 构建通过；浏览器 9 项验证通过（未登录直达、错误密码、登录成功、退出、角色菜单、403、过期令牌、401 清理、接口不可达） |
| 18 | 区域、项目与排队管理 | `api/adminArea.js`、`adminAttraction.js`、`adminQueue.js`、`park.js`、`views/areas/*`、`views/attractions/*`、`views/queue/*`、`components/VisitorCheckDialog.vue`、`constants/park.js`、`utils/serverErrors.js` | ✅ 构建通过；31 项真实接口 + 9 项浏览器验证通过 |
| 21 | 推荐凭据与路线保存 | `security/RouteCredentialService.java`、`service/RouteHistoryService.java`、`mapper/RouteRecordMapper.java`、`RouteItemMapper.java`、`dto/RouteSaveRequest.java`、`vo/RouteSaveResultVO.java`、`SavedRouteDetailVO.java`、`RouteHistoryItemVO.java`、`db/migration/V3__route_save_token.sql` | ✅ HMAC+有效期、快照复核、事务落库、用户+凭据幂等、历史旧快照与失效名称保留 |
| 21 | 收藏与反馈接口 | `controller/FavoriteController.java`、`FeedbackController.java`、`service/FavoriteService.java`、`FeedbackService.java`、`mapper/UserFavoriteMapper.java`、`UserFeedbackMapper.java`、`vo/FavoriteItemVO.java`、`FeedbackResultVO.java` | ✅ 收藏幂等与逻辑删除恢复、归属校验、反馈长度与控制字符处理；游客数据隔离 |
| 21 | 小程序个人功能 | `pages/user/index.*`、`pages/favorite/list.*`、`pages/route/history.*`、`pages/route/saved.*`、`pages/feedback/index.*`、`pages/attraction/detail.*`、`pages/route/result.*`、`pages/route/detail.*`、`utils/route-save.js` | ✅ P09—P12、P04 收藏、P06/P07 保存；32 项页面数据流验证通过；开发者工具未执行 |
| 22 | 地图配置接口与页面 | `controller/AdminMapConfigController.java`、`service/AdminMapConfigService.java`、`dto/MapConfigUpdateRequest.java`、`mapper/ParkInfoMapper.java`、`ParkAttractionMapper.java`、`views/mapconfig/MapConfigView.vue`、`api/adminMapConfig.js` | ✅ 受控 `/assets` 底图路径、画布与坐标校验、版本递增、审计；拖动保存并刷新持久化；不改路网分钟边权 |
| 22 | 统计分析接口与页面 | `controller/AdminStatsController.java`、`service/AdminStatsService.java`、`mapper/CrowdDataMapper.java`、`views/stats/StatsView.vue`、`views/stats/chartOptions.js`、`utils/csv.js`、`api/adminStats.js` | ✅ 当前场景/来源口径、时间范围 ≤31 天、无数据不补 0、区域对比仅含有记录区域；CSV 带口径元数据并防公式注入 |
| 22 | 管理员管理接口与页面 | `controller/AdminAccountController.java`、`service/AdminAccountService.java`、`dto/AdminUpsertRequest.java`、`vo/AdminAccountVO.java`、`mapper/SysAdminMapper.java`、`db/migration/V4__admin_token_version.sql`、`views/admins/*`、`api/adminAdmins.js` | ✅ 仅 ADMIN_MANAGE、BCrypt、响应无哈希、最后可用高权限保护、禁止删自己；token_version 使停用/改密/降级后旧令牌 401 |
| 22 | 操作日志接口与页面 | `controller/AdminOperationLogController.java`、`service/OperationLogService.java`、`dto/OperationLogQuery.java`、`vo/OperationLogVO.java`、`mapper/OperationLogMapper.java`、`views/logs/OperationLogView.vue`、`api/adminOperationLog.js` | ✅ 只读分页与四类筛选、时间范围必填、敏感关键词脱敏、无删除入口；真实接口 403/400/401/404 与浏览器验证通过 |
| 23 | 三端数据闭环联调 | `scripts/step23-integration.mjs`、`docs/traceability.csv`、`docs/integration-report-step23.md`、`service/RouteService.java`、`vo/QueueRecordVO.java`、`service/CrowdAdminService.java`、`docs/openapi.yaml` | ✅ 真实接口 32/32；路线快照、红色预警与恢复、场景/来源切换、401/403/404、重复与乱序全部通过；修复必经高拥挤提示与排队 `backfill`；F01—F13 全部通过 |
| 23 | 功能追踪矩阵 | `docs/traceability.csv` | ✅ F01—F13 逐项动作/接口/权限/字段/表/页面结果/证据；按已实现业务重建并声明来源 |
| 23 | 三端数据闭环联调 | `scripts/step23-integration.mjs`、`C:\Users\Daming\snowvalley-tools\step23-pages.js`、`step23-offline.js`、`docs/integration-report-step23.md` | ✅ 真实接口 32/32；小程序页面数据流 12/12 + 11/11；管理端浏览器 4 项；断连 4/4；F01—F13 全部通过 |
| 23 | 闭环修复 | `service/RouteService.java`、`vo/QueueRecordVO.java`、`service/CrowdAdminService.java`、`docs/openapi.yaml` | ✅ 必经高拥挤项目保留并提示；排队补录返回 `backfill`；修复后只回归路线推荐与排队链路 |
| 24 | 算法穷举对照与边界 | `src/test/java/.../RouteAlgorithmVerificationTest.java`、`CrowdIndexCalculatorTest.java`、`RouteServiceValidationTest.java` | ✅ 1—4 项目全排列与 DFS 候选集合一致；重排总等待不变；同区/零等待/必选拥挤/分母为零/小数分级边界；0/9 项目与 maxDuration 10/30/480/481 |
| 24 | 真实接口功能与算法验证 | `scripts/step24-verification.mjs`、`docs/step24-functional-results.json` | ✅ 35/35：0/1/2/8/9 项目、重复/不存在/关闭/同区/零等待、30 分钟不足 1002、8 项目候选上限 5000、方案去重、必选拥挤提示、预警并发去重与升降级/恢复/人工确认、场景切换、游客隔离、JWT、分页与 31 天 |
| 24 | 性能测量 | `scripts/step24-performance.mjs`、`docs/step24-performance.json` | ✅ 首页顺序 p95 14.34ms/并发 47.69ms；路线 13.76/33.52ms；历史 40.64/46.56ms；热身 10、顺序 50、20 并发×3；错误率 0；算法 total p95 10/26ms |
| 24 | 测试报告与口径修正 | `docs/test-report-step24.md`、`docs/decisions.md` 第二十一节 | ✅ 报告已通过/未通过/未执行；修正 maxDuration=10 应为 400、截断搜索非全局最优、三方案成本不跨权重升序、AVOID_CROWD 不改变最短路径等原文冲突 |
| 26 | 演示脚本 | `docs/demo-script.md` | ✅ 5—8 分钟 8 段脚本；每段点击位置、输入值、预期现象、失败恢复；含真实成本分项与静态模型限制说明 |
| 26 | 验收清单 | `docs/acceptance-checklist.md` | ✅ P0/P1 标签准确；F01—F13、P01—P12、A01—A11；未执行项单列；结论为本地/演示可运行 |
| 26 | 用户手册/技术说明/已知限制/交付目录 | `docs/user-manual.md`、`technical-notes.md`、`known-limitations.md`、`delivery-index.md` | ✅ 游客/管理员操作、架构与算法、33 条限制、文件位置与构建方式 |
| 26 | 三次可重置演练 | `scripts/step26-rehearsal.mjs`、`docs/step26-rehearsal.md`、`run1..3.json` | ✅ 同一专用库每轮重建；接口级 34/34 × 3，无阻断；基线 `snow_valley` 未改写；客户端逐次点击未执行 |
| 26 | 交付包文档补全 | `scripts/build-package.ps1` | ✅ 打包加入演示、验收、手册、技术、限制、交付索引、步骤 24/25/26 记录与 `step26-rehearsal.mjs` |

## 数据库静态检查结果（2026-12-07）

| 检查 | 结果 |
| --- | --- |
| 业务表数量 | ✅ 14，表名与要求完全一致 |
| `schema.sql` | ✅ 含 `CREATE DATABASE IF NOT EXISTS snow_valley`，14 张表 |
| 外键 | 11 个：项目→区域、客流→区域、排队→项目、路线→用户、明细→路线/项目、收藏→用户/项目、预警→区域、反馈→用户、日志→管理员 |
| CHECK 约束 | 34 个 |
| 区域 | 6 条，R01—R06 |
| 项目 | 12 条，每个区域 2 条 |
| 客流 | 18 条，NORMAL / WEEKEND_PEAK / HOLIDAY_JAM 各 6 条 |
| 客流指数 | 18 条全部满足 `round(人数 / 容量 × 100, 2)`，等级与向上取整规则一致 |
| 排队 | 36 条，每场景 12 条，覆盖全部项目，无缺失 |
| 主键重复 | 0 |
| 重置安全 | ✅ 仅 `is_demo = 1`；不删除管理员与操作日志 |
| 收藏样本 | ✅ `(1001, 103)` 固定行存在，支持逻辑删除后恢复 |

## 步骤 05 静态检查结果（2026-12-07）

| 检查 | 命令/方式 | 结果 |
| --- | --- | --- |
| Java 文件结构 | 自写 Node 脚本 | ✅ 28 个文件，包名与目录一致，花括号全部配对 |
| OpenAPI 规范 | `npx --yes @redocly/cli@latest lint docs/openapi.yaml` | ✅ 0 error，31 warning（均为既有文档完善项） |
| 操作与路径 | 自写 Node 脚本 | ✅ 63 个操作，49 条路径 |
| 权限矩阵同步 | 自写 Node 脚本 | ✅ 63 行，10 列，无异常行；API-063 为 `/health` |
| 应用配置语法 | `npx --yes js-yaml <file>` | ✅ `application.yml` 与 dev/demo/prod 三份均可解析 |

## 步骤 05 处理链路验证（2026-12-07 实测）

| 链路 | 实测结果 |
| --- | --- |
| 正常响应 | ✅ `GET /health` → 200，`code=200`，`data.status=UP`，`serverTime` 为业务时间字符串 |
| 非法参数 | ✅ `/attractions?pageSize=101` → 400，`data.fieldErrors[0].field=pageSize` |
| 资源不存在 | ✅ `/areas/999999` → 404，`code=404`，`data=null` |
| 非法路径参数 | ✅ `/areas/abc` → 400 |
| 方法不支持 | ⬜ 405 未单独执行 |
| 业务异常 1001/1002 | ⬜ 依赖路线推荐模块，尚未到实现步骤 |
| 未知异常 500 | ⬜ 未构造触发 |
| 访问日志 | ✅ 输出 `requestId/method/path/query/status/bizCode/cost/ip`；日志中检索不到登录口令、数据库口令或 JWT 密钥 |
| CORS | ✅ `Origin=http://localhost:5173` 预检返回 `Allow-Origin` 与 `Allow-Methods`；其他 Origin → 403 且无 `Allow-Origin` |
| 启动校验 | ✅ `JWT_SECRET=too-short` 启动退出码 1，抛出 `IllegalStateException`（密钥长度不足 32 位） |
| `X-Request-Id` 响应头 | ⬜ 未单独核对 |

## 步骤 06 静态检查结果（2026-12-07）

| 检查 | 命令/方式 | 结果 |
| --- | --- | --- |
| Java 文件结构 | 自写 Node 脚本 | ✅ 49 个文件，包名与目录一致，花括号全部配对 |
| 应用配置语法 | `npx --yes js-yaml <file>` | ✅ `application.yml`、dev、prod 均可解析 |
| Mapper SQL 字段 | 人工比对 `db/schema.sql` | ✅ 字段名与 `sys_user`、`sys_admin`、`operation_log` 一致 |
| 敏感日志 | 检索 `log.*(password|token|secret)` | ✅ 无口令、哈希或完整令牌输出 |
| 凭证硬编码 | 检索源码 | ✅ 无真实数据库密码或 JWT 密钥 |

## 步骤 06 身份链路验证（2026-12-07 实测）

| 场景 | 实测结果 |
| --- | --- |
| 有效游客令牌访问 `/users/me` | ✅ 200，返回 `id/nickname/isAnonymous/createdAt` |
| 不带令牌访问 `/users/me` | ✅ 401 |
| 过期令牌（Node 生成 `exp=now-60`） | ✅ 401「登录已过期，请重新登录」 |
| 篡改签名 | ⬜ 未单独执行 |
| 游客令牌访问 `/admin/areas` | ✅ 403 |
| 管理员令牌访问 `/users/me` | ✅ 403 |
| 错误口令登录 | ✅ 401；失败记录写入 `operation_log`（`LOGIN`/`FAILURE`） |
| 停用管理员登录 | ✅ 401「账号已停用，请联系管理员」；原令牌请求 → 401；恢复启用后同一令牌 200 |
| `ADMIN` 访问 `/admin/admins` | ⬜ 管理员管理接口尚未实现（后续步骤） |
| 管理员角色降级 | ⬜ 未执行 |
| 两个游客的数据隔离 | ✅ 两个会话 `guestId` 不同且各自落库；收藏/路线隔离待对应接口实现后验证 |

可复核命令见 `docs/auth.md` 第 8 节。

## 步骤 07 静态检查结果（2026-12-07）

| 检查 | 命令/方式 | 结果 |
| --- | --- | --- |
| Java 文件结构 | 自写 Node 脚本 | ✅ 79 个文件，包名与目录一致，花括号全部配对，内部 import 0 缺失 |
| 类名唯一性 | 自写 Node 脚本 | ✅ 无重复类名 |
| 示例 JSON | JSON 解析 | ✅ `docs/park-examples.json` 可解析 |
| Mapper 字段 | 人工比对 `db/schema.sql` | ✅ 与 `park_info`、`park_area`、`attraction` 列名一致 |
| 分页与排序 | 代码核对 | ✅ 复用 `PageQuery`，pageSize ≤ 100，排序字段白名单 |
| 契约路径 | 代码核对 | ✅ 公开 8 个操作、管理端 8 个操作均使用 `/api/v1` 路径 |

## 步骤 07 业务链路验证（2026-12-07 实测）

| 场景 | 实测结果 |
| --- | --- |
| `GET /park/info`、`GET /park/map` | ✅ 200；画布 1200×900、`isAssumption=true`、`version=map-v1`、6 个区域、12 个标记、`markerIcon=default` |
| `GET /areas`、`GET /areas/{id}` | ✅ 6 个区域；区域详情含 2 个项目；`/areas/999999` → 404 |
| `GET /attractions` 分页 | ✅ `total=12`，ID 为字符串；`status=1` 过滤 `total=12`；`sortBy=name&order=asc` → 200 |
| 非法分页与排序 | ✅ `pageSize=101` → 400；`sortBy=update_time` → 400 |
| 项目详情与状态 | ✅ 详情动态字段 `crowdIndex/waitMinutes=null`、`dataQuality=UNKNOWN`、`dataSource=MOCK`；状态接口返回「开放/关闭」 |
| 管理端列表鉴权 | ✅ 管理员令牌 200（区域 `total=6`）；无令牌 401；游客令牌 403 |
| 区域新增与校验 | ✅ 新增 200；重复 `areaCode` → 400；`capacity=0` → 400；坐标 5000 → 400 |
| 项目新增与校验 | ✅ 新增 200；不存在 `areaId` → 400；`sortWeight=1001` → 400 |
| 项目开放状态维护 | ✅ 改为 `status=0` 后 `/attractions/101/status` 返回 0/关闭；恢复后返回 1/开放 |
| 删除约束 | ✅ 区域下有有效项目时删除 → 400；先删项目再删区域 → 200 |
| 管理写操作审计 | ✅ `operation_log` 写入 `CREATE_AREA/UPDATE_ATTRACTION/DELETE_ATTRACTION/DELETE_AREA`，`result=SUCCESS`，含 `admin_id` 与 IP |
| 逻辑删除后的可见数据 | ✅ 活动区域 6、活动项目 12；测试数据逻辑删除后不再出现在列表 |

说明：

- “关闭项目不进入新的路线”依赖尚未实现的路线推荐模块；后续候选项目查询必须限定 `status = 1 AND deleted = 0`。
- 收藏/路线接口尚未实现，对应数据隔离仍待后续验证。

## 步骤 08 客流、排队与场景一致性（2026-12-07 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 客流/排队/预警实体与 Mapper | `entity/CrowdData.java`、`QueueRecord.java`、`WarningRecord.java`、`mapper/CrowdDataMapper.java`、`QueueRecordMapper.java`、`WarningRecordMapper.java` | ✅ 编译、运行通过 |
| 指数与等级唯一口径 | `service/CrowdIndexCalculator.java` | ✅ N/K×100、两位小数、等级指数向上取整 |
| 统一当前数据组件 | `service/CurrentDataService.java` | ✅ 场景 + 来源 + 未删除 + 时间上限 + `record_time DESC,id DESC` |
| 游客客流查询 | `controller/CrowdController.java`、`service/CrowdQueryService.java` | ✅ current / areas / areas/{id} / history / trend |
| 等待时间 | `AttractionController` 新增 `GET /attractions/{id}/wait-time` | ✅ 缺失返回 null / UNKNOWN |
| 管理端录入 | `AdminCrowdController.java`、`AdminQueueController.java`、`service/CrowdAdminService.java` | ✅ 时间、来源、容量与区域校验 |
| 场景服务 | `AdminScenarioController.java`、`service/ScenarioService.java` | ✅ 状态、完备性校验、事务切换与修订号 |
| 预警一致性 | `service/WarningService.java` | ✅ 升级/降级/恢复/同级刷新 |
| 现有查询复用 | `ParkQueryService`、`ParkAdminService`、`ParkAssembler` | ✅ 区域/项目动态字段改为统一当前记录 |

### 步骤 08 实测结果

| 场景 | 实际结果 |
| --- | --- |
| 场景隔离 | NORMAL / WEEKEND_PEAK / HOLIDAY_JAM 当前总人数分别为 400 / 613 / 818，无串数据 |
| 全园快照 | 6 个区域、合计 400，`snapshotTime=2026-12-07 09:00:00`，备注“快照合计，不是累计入园” |
| 历史查询 | 时间范围必填、格式非法、跨度 32 天、start>end、非法场景、pageSize=101 均 400 |
| 趋势查询 | 小时/天分桶成功，`aggregation=AVG`，同时返回平均与最大指数；非法粒度 400 |
| 场景切换 | WEEKEND_PEAK/MOCK 切换成功，修订号 1→2，游客当前值立即变为 613；同场景重复切换 400 |
| 不完备切换 | NORMAL/MANUAL 无样本时 400，列出缺少的 6 个区域与 12 个项目 |
| 录入校验 | 未来时间、31 天前、DEVICE 来源、负数、无效区域、等待 601 分钟均 400 |
| 历史补录 | 08:00 补录成功且 `backfill=true`，区域当前值仍为 09:00 的 100，不触发预警 |
| MANUAL 隔离 | 准备 6 条客流与 12 条排队后切换成功，当前合计 525、来源 MANUAL、等待时间 5 分钟；切回 MOCK 恢复 400 |
| 预警 | MANUAL 区域 1 指数 95 生成 RED 未处理预警；演示原有 4 条预警不受影响 |
| 指数边界 | 容量 200 时 N=61→30.5→31 MODERATE，N=121→60.5→61 CROWDED，N=161→80.5→81 HIGHLY_CROWDED |
| 缺失数据 | 切换为无数据的 DEVICE 来源后：`totalVisitors=null`、`dataAvailable=false`、区域人数为 null、等待时间为 null/UNKNOWN、趋势返回空数组 |
| 并发保护 | 预警判定前对区域行 `SELECT ... FOR UPDATE`，与业务写入同事务 |
| 审计 | 实际写入 `CROWD_CREATE`、`QUEUE_CREATE`、`SCENARIO_SWITCH` |
| 数据恢复 | 验证数据已清理，演示数据恢复为 18 条客流、36 条排队、1 条演示预警、NORMAL/MOCK/rev1（步骤 08 测试残留已清理） |

## 步骤 09 预警状态机与公告（2026-12-07 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 预警状态机 | `service/WarningService.java`、`mapper/WarningRecordMapper.java` | ✅ 同级刷新、升级、降级、恢复、确认后不重建、恢复后再建 |
| 并发防重 | `service/CrowdAdminService.java`、`ParkAreaMapper.lockById`、`selectLatestEpisodeForUpdate` | ✅ 先锁区域再插入；`READ_COMMITTED` + `FOR UPDATE` 当前读 |
| 时间口径 | `CrowdAdminService.resolveRecordTime` | ✅ `record_time` 截断到秒，避免 `DATETIME(0)` 四舍五入到未来 |
| 预警管理接口 | `controller/AdminWarningController.java`、`service/WarningAdminService.java` | ✅ 列表、HANDLE、CLOSE、发布公告、审计 |
| 阈值配置 | `controller/AdminThresholdController.java`、`service/ThresholdService.java` | ✅ 查询、修改、约束校验、阈值变化后重查；颜色分级固定 |
| 公告管理 | `controller/AdminNoticeController.java`、`service/NoticeService.java`、`mapper/SystemNoticeMapper.java` | ✅ 增删改查、发布/草稿、审计 |
| 游客公告 | `controller/HomeController.java`、`GET /home/notices` | ✅ 只读已发布；旧场景与失效自动引导过滤 |
| 公告关联预警 | `db/migration/V2__notice_warning_link.sql`、`system_notice.warning_id` | ✅ 升级重关联、恢复/关闭下架 |
| 管理端账号 | 沿用管理员 JWT | ✅ `/admin/warnings`、`/admin/settings/thresholds`、`/admin/notices` 均需 ADMIN |

### 步骤 09 实测结果

| 场景 | 实际结果 |
| --- | --- |
| 无预警 | NORMAL 当前场景无预警；指数 50 录入不产生预警 |
| 同级持续 | YELLOW 重复上报不新建，记录数与有效预警均保持 1 条 |
| 黄色升红色 | 85 生成 RED，旧 YELLOW `status=1`，有效预警仍 1 条 |
| 红色降黄色 | 65 生成 YELLOW，旧 RED `status=1`，有效预警仍 1 条 |
| 恢复正常 | 指数 50 自动关闭，写 `resolved_time`，有效预警 0 |
| 恢复后再超限 | 新建 YELLOW，有效预警回到 1 条 |
| 人工确认 | HANDLE 后 `status=1`、`handledBy=admin`；再报 75 不重建，记录数不变 |
| 确认后恢复 | 自动写 `resolved_time`；游客首页不再显示关联自动引导 |
| 阈值变化 | 70/90 下 75 触发 YELLOW；升到 80/90 后自动恢复；非法 80/70、0/80、90/90 均 400 |
| 人工关闭 | CLOSE 写 `resolved_time`；之后再次超限可新建 |
| 历史补录 | 10 分钟前的高客流返回 `backfill=true`，不新增预警、不改当前值 |
| 两请求并发 | 两个并发高客流请求均 200；有效预警 1 条、仅新增 1 条预警记录 |
| 场景隔离 | HOLIDAY_JAM 预警不出现在 NORMAL 列表；切回 NORMAL 后旧场景公告不可见 |
| 公告 CRUD | 创建发布、游客可见；改草稿后不可见；删除成功；重复删除 404 |
| 审计 | `WARNING_HANDLE`、`WARNING_CLOSE`、`THRESHOLD_UPDATE`、`NOTICE_CREATE/UPDATE/DELETE/PUBLISH` 均实际写入 |
| 数据恢复 | 18 条客流、36 条排队、1 条演示预警、3 条演示公告、NORMAL/MOCK/61/80/rev1 |

- 自动化脚本：`C:\Users\Daming\snowvalley-tools\verify-step09.ps1`（60 项检查全部 PASS）。
- 后端编译：`BUILD SUCCESS`；重启后 `/health` 200。

## 步骤 10 首页聚合与统计接口（2026-12-07 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 首页概况 | `controller/HomeController.java`、`service/HomeService.java`、`vo/HomeOverviewVO.java` | ✅ 园区、客流、公告、热门项目一次聚合；`recommendedRoute=null`，仅返回引导入口 |
| 热门项目 | `HomeService.hotAttractions` | ✅ 开放项目按 `sort_weight DESC, id ASC`，limit 1—10，默认 5 |
| 客流概况 | `service/CrowdSnapshotAssembler.java`、`vo/CrowdSummaryVO.java` | ✅ 仅开放区域；覆盖完整且快照时间一致才返回区域人数合计，否则 null |
| 驾驶舱 | `controller/AdminDashboardController.java`、`service/DashboardService.java`、`vo/DashboardVO.java` | ✅ KPI、拥挤分布、区域/等待排行、当日趋势、预警汇总与列表 |
| 预警统计 | `mapper/WarningRecordMapper.selectActive`、`countTriggeredBetween` | ✅ 有效预警按 `resolved_time IS NULL`；当日按 Asia/Shanghai 自然日 |
| 无虚假累计入园 | `DashboardService` | ✅ `todayVisitors` 固定 null；不累加快照 |
| 指标字典 | `docs/metrics-dictionary.md` | ✅ 每个指标可追溯到查询/计算规则 |
| 契约同步 | `docs/openapi.yaml` | ✅ CrowdSummary、HomeOverview、Dashboard、DashboardKpi 补充字段并标注 `[工程补充]` |
| N+1 检查 | 调试 SQL 日志 | ✅ `/home/overview` 固定 7 条 SQL；`/admin/dashboard` 固定 8 条业务 SQL + 1 条身份回查，均不随区域/项目数量增长 |

### 步骤 10 实测结果

| 场景 | 实际结果 |
| --- | --- |
| 首页概况 | NORMAL/MOCK：区域人数合计 400、均值 37.5、最大 50、缺失 0；热门前五 103、105、104、109、101；公告 2 条 |
| 首页推荐入口 | `recommendedRoute=null`、`routeEntry.available=false`，无硬编码算法卡片或示例数值 |
| 分页/条数约束 | 热门 `limit=0/11`、公告 `limit=0/21` 均 400 |
| 驾驶舱鉴权 | 无令牌 401；管理员令牌 200 |
| 驾驶舱 NORMAL | 合计 400、开放项目 12、平均等待 8.58、有效预警 0、当日预警 0、等待排行 10 条、趋势 1 个 09:00 桶 |
| 场景参数隔离 | `scenarioId=HOLIDAY_JAM`：合计 818、均值 76.72、最大 92、拥挤区域 5、有效/当日预警各 1（RED）；NORMAL 响应不泄漏该预警 |
| 场景切换 | 切到 WEEKEND_PEAK：合计 613、均值 58.39、拥挤区域 3、平均等待 18.5、自动生成 3 条 YELLOW；切回 NORMAL 后合计 400、有效预警 0 |
| 部分缺失 | 临时新增开放区域 R99：`missingAreas` 含 R99、合计 null、`totalVisitorsAvailable=false`、`dataAvailable=false`、均值仍 37.5；驾驶舱 UNKNOWN=1 |
| 快照不一致 | 为区域 1 补一条不同时刻记录：合计 null、`snapshotConsistent=false`、均值 37.58；删除后恢复 400 |
| 空来源 | 临时切到无数据的 DEVICE：合计/均值/等级/趋势/排行均为空或 0，缺失 6 个区域，热门项目等待为 null/UNKNOWN |
| 无虚假累计 | 驾驶舱 `todayVisitors` 始终 null；`totalVisitorsLabel` 明确为“当前场景的区域人数合计” |
| 数据恢复 | 区域 6、项目 12、客流 18、排队 36、预警 1、公告 3、NORMAL/MOCK/61/80/rev1 |

- 自动化脚本：`C:\Users\Daming\snowvalley-tools\verify-step10.ps1`（114 项检查全部 PASS）。
- 后端编译：`BUILD SUCCESS`；重启后 `/health` 200；OpenAPI 校验 0 error（31 warning 与既有基线一致）。

## 步骤 11 路网与成本计算（2026-12-07 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 带版本路网配置 | `src/main/resources/config/park-graph-v1.json` | ✅ R01—R06、8 条无向边、全部显式双向；R06 两条连边标记演示假设 |
| 图模型 | `algorithm/graph/ParkGraph.java`、`AreaEdge.java` | ✅ 节点/边校验、重复有向边拒绝、双向展开 |
| 最短路径 | `algorithm/graph/ShortestPathResult.java` | ✅ Dijkstra；保存完整区域序列与逐段边权；同区 0 分钟，不可达 -1 且序列为空 |
| 配置加载 | `algorithm/graph/ParkGraphLoader.java` | ✅ 启动加载并校验 version/unit/节点/边权/bidirectional；启动日志输出 6 区域、16 条有向边 |
| 成本计算器 | `algorithm/cost/RouteCostCalculator.java` | ✅ T/D/W、四组原版权重、T_ref/D_ref 归一化、原始与评分分项分离 |
| 快照边界 | `algorithm/cost/RouteSnapshot.java` | ✅ 场景、来源、项目/排队/客流、路网版本、统计时间一次冻结 |
| 手算样例 | `docs/route-graph.md` | ✅ 固定输入下 A/B 顺序手算 0.73 / 0.81，含中间区域与高拥挤样例 |
| 单元测试 | `src/test/java/com/snowvalley/algorithm/RouteGraphCostTest.java` | ✅ 9 项全部通过 |

### 步骤 11 实测结果

| 用例 | 实际结果 |
| --- | --- |
| JSON 路网 | `park-graph-v1`、6 区域、8 条无向边、16 条有向边、2 条 R06 演示边 |
| 含中间区域最短路径 | R01→R03 = 10 分钟，序列 [R01,R02,R03]；R02→R04 = 7 分钟，序列 [R02,R05,R04] |
| 同区 | R02→R02：reachable=true、0 分钟、[R02] |
| 不可达 | R01→R99：reachable=false、-1 分钟、空序列；成本 walk/W/total 均为 null |
| 零步行 W | 起点 R02、项目 103：T=12、D=0、W=50.00、W_norm=0.50 |
| 全零等待 | T=0、D=0、T_ref=D_ref=0 → T_norm=D_norm=0.00，总分 0.11 |
| 拥挤惩罚 | R01→R02→R03（NORMAL）W=44.25；HOLIDAY 高拥挤加成封顶 W=100.00 |
| 重排 T 不变 | [101,103,107] 与 [107,103,101] 的 T 均为 25 分钟 |
| 归一化 | 同一候选集 T_ref=25、D_ref=15；A：0.73，B：0.81（BALANCED） |
| 四组权重 | 0.4/0.3/0.3、0.6/0.1/0.3、0.2/0.6/0.2、0.2/0.2/0.6 与原文 6.5 一致 |

- 测试命令：`mvn -B -Dtest=RouteGraphCostTest test`；结果 **Tests run: 9, Failures: 0, Errors: 0, Skipped: 0**。
- 范围说明：本步骤不生成候选路线、不排序、不提供推荐接口，也不承诺少排队或全局最优避堵。

## 步骤 12 路线搜索与推荐接口（2026-12-07 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 请求 DTO | `dto/RouteRecommendRequest.java` | ✅ 空项目、非数字 ID、非法偏好、`maxDuration` 30—480 在 Bean Validation 拦截；数组长度不前置限制，交由服务层先去重再判 8 |
| 服务编排 | `service/RouteService.java` | ✅ 去重 → 8 项上限 → 起点/项目/区域/可达性校验 → 单快照 → 搜索 → 三偏好排序去重 → 成本分项与限制说明 |
| 有界搜索 | `algorithm/route/RouteSearcher.java`、`RouteSearchOutcome.java` | ✅ 数字 ID 升序 DFS、累计时长剪枝、候选 5000 / 节点 60000 / 时间阀 500 ms、确定性最近邻兜底 |
| 推荐接口 | `controller/RouteController.java` | ✅ `POST /api/v1/routes/recommend`，公开只读；无可行路线由全局异常处理返回 HTTP 200 + code=1002 |
| 结果结构 | `vo/RouteRecommendResultVO.java` | ✅ 路由、快照/场景/来源/算法与路网版本、候选数、上限/降级标记、重复 ID、去重标记、算法调试摘要 |
| 工程补充字段 | `RoutePlanVO` | ✅ `crowdExposureIndex`、`alpha/beta/gamma`、`tNorm/dNorm/wNorm`、`waitReferenceMinutes/walkReferenceMinutes`、`areaSequence` |
| 批量查询 | `mapper/ParkAttractionMapper.java` | ✅ `selectByIds` 一次查询，避免逐项目 N+1 |
| 单元测试 | `src/test/java/com/snowvalley/algorithm/route/RouteSearcherTest.java` | ✅ 5 项全部通过 |

### 步骤 12 实测结果

| 用例 | 实际结果 |
| --- | --- |
| 1 个项目（101） | HTTP 200；1 条；`candidateCount=1`、`deduplicated=true`；T=5、D=0、W_norm=0.35、totalCost=0.51 |
| 2 个项目（101,102） | HTTP 200；1 条；T=10、D=0、totalCost=0.51；区域序列 `[R01]` |
| 8 个项目（101—108） | HTTP 200；`candidateCount=5000`、`searchLimitReached=true`、`degraded=true`；每条保留全部 8 项；说明含候选上限、不称全局最优 |
| 9 个项目 | HTTP 400 + code=1001 |
| 9 项含重复（108×2） | 先去重为 8 项，HTTP 200；`droppedDuplicateIds=["108"]`；`candidateCount=5000`，重复未绕过上限 |
| 空数组 / 非数字 ID | HTTP 400 |
| 不存在 / 关闭 / 不可达项目 | HTTP 400；`invalidItems.reason` 分别为 NOT_FOUND / CLOSED / UNREACHABLE |
| 无效起点（99）/ 非法偏好 / 29、481 分钟 | HTTP 400；起点 `reason=INVALID_START_AREA`、`areaId=99` |
| 全零等待（101,102 临时改 0） | HTTP 200；T=0、T_norm=0.00、T_ref=0；totalCost=0.11；已恢复 |
| 无可行路线（103+105，30 分钟） | HTTP 200 + code=1002；`routes=[]`、`candidateCount=0`；最小 T+D=37 分钟并写明超预算；未伪造方案 |
| 同快照重复调用 | 两次访问顺序、totalCost、candidateCount 完全一致 |
| 主偏好跟随请求 | `LESS_WALK` 返回 `appliedPreference=LESS_WALK`，权重 0.2/0.6/0.2 |
| 只读 | 调用前后 `route_record` 数量不变；保存未自动触发 |
| 数据恢复 | 区域 6 个、101/102 排队恢复 10 分钟、项目 101 恢复开放 |

- 测试命令：`mvn -B -Dtest=RouteSearcherTest test`；结果 **Tests run: 5, Failures: 0, Errors: 0, Skipped: 0**。
- API 验收脚本：`C:\Users\Daming\snowvalley-tools\verify-step12.ps1`；结果 **PASS=90 FAIL=0**。
- 范围说明：推荐只读，不写历史；`/routes/save`、`/routes/history` 仍为独立未实现接口；候选被截断时明确标注，不称全局最优。

## 步骤 13 小程序公共框架（2026-12-07 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 应用配置 | `app.json`、`project.config.json` | ✅ P01—P12 全部注册；底部四入口为首页、地图、智能路线、我的；request 超时 10000 ms |
| 应用入口 | `app.js` | ✅ 启动时尝试恢复游客身份；身份/场景切换通过 storage 的请求纪元隔离 |
| 环境配置 | `config/env.js` | ✅ DEV / DEMO / PROD 三套地址，按 `develop / trial / release` 解析 |
| 请求层 | `services/request.js` | ✅ 唯一 `wx.request` 出口；区分 NETWORK / TIMEOUT / HTTP / BUSINESS / AUTH；POST 按接口 + 规范化参数 + 纪元合并进行中重复请求 |
| 状态存储 | `utils/storage.js` | ✅ 令牌、游客会话/资料、已选项目、路线草稿、场景与请求纪元统一管理；页面不直接读写存储 |
| 展示工具 | `utils/format.js` | ✅ 空值、分钟、客流指数、成本、数据时间与客流等级统一格式化 |
| 服务封装 | `services/user.js`、`park.js`、`attraction.js`、`crowd.js`、`route.js`、`feedback.js` | ✅ 只做接口封装；推荐算法全部在后端 |
| 公共组件 | `components/loading`、`empty-state`、`error-state`、`crowd-level`、`wait-time`、`attraction-card`、`route-card` | ✅ 仅通过属性与事件工作，不自行发起请求；图片失败占位、空值、数据时间统一展示 |
| 页面壳 | `pages/**` | ✅ P01—P12 四件套；首页与地图提供真实接口自检；我的页提供身份恢复/清除；不预填虚构路线 |

### 步骤 13 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 页面与 tab | 12 个页面各 4 个文件齐全；四个 tab 路径与文案固定 |
| 请求唯一出口 | 除 `services/request.js` 外，全项目未发现 `wx.request` |
| 存储隔离 | 页面与组件未直接调用 `wx.getStorageSync/setStorageSync/removeStorageSync` |
| 请求解包 | 成功解包 code=200；HTTP 500、业务 1002、网络失败、超时分别得到不同错误类型 |
| POST 防重复 | 相同接口 + 规范化参数只发 1 次并共享 Promise；参数不同或 GET 不合并；结束后可再次发起 |
| 身份/场景切换 | `setToken`、`clearToken`、`setScenarioId` 递增纪元；相同 POST 在切换后不会复用旧请求 |
| 401 | 清除令牌并返回 AUTH 类型 |
| 会话恢复 | 创建游客、缓存复用、强制校验 `/users/me`、令牌失效后重建游客均通过 |
| 真实接口联调 | `/park/info`、`/areas`、`/guest/session`、`/routes/recommend` 均解包成功；无可行路线得到 code=1002 且无虚构方案；不存在路径得到 HTTP 404 |
| 客户端算法边界 | `services/route.js` 只调用推荐接口，无 Dijkstra、排列或成本计算代码 |

- 验证脚本：`C:\Users\Daming\snowvalley-tools\verify-step13.js`（**PASS=163 FAIL=0**）、`verify-step13-live.js`（**PASS=10 FAIL=0**）。
- 未执行：微信开发者工具/真机导入与交互验证；页面业务联调；`wx.request` 在真机上的实际超时行为。

## 步骤 14 首页、项目列表与详情（2026-12-08 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 首页接口 | `services/home.js` | ✅ 公告、热门项目、客流概况、首页聚合封装 |
| 本地计划 | `utils/plan.js`、`utils/storage.js` | ✅ 本地快照、去重、关闭拦截、移除与清空；身份清除时一并清理 |
| P01 首页 | `pages/home/index.*` | ✅ 园区概况、公告、快捷入口、热门项目、客流概况、六区概览、计划概览、路线入口、天气占位 |
| P03 项目列表 | `pages/attraction/list.*` | ✅ 分类、分页、触底加载、下拉刷新、空态、错误重试、加入计划 |
| P04 项目详情 | `pages/attraction/detail.*` | ✅ 静态详情与 30 秒等待分开加载、定时器生命周期、地图定位说明、加入/移出计划、收藏未开放态 |
| 项目卡片 | `components/attraction-card/*` | ✅ 增加计划动作与已加入状态；关闭项目显示不可加入；图片失败占位 |

### 步骤 14 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 首页静态/动态分离 | `loadStatic` 加载园区与公告；`loadDynamic` 加载客流、热门与六区；首次 onShow 跳过，后续按 60 秒轻量刷新 |
| 首页展示 | 园区概况、公告、快捷入口、热门项目、客流等级/指数/拥挤区域/区域人数说明、六区概览与计划均来自接口；天气仅占位 |
| 项目列表 | 分类、分页（10 条）、触底、下拉刷新、空态与重试可用；请求序号防止旧响应覆盖新分类/新页 |
| 项目详情 | 静态详情与等待时间分开请求；等待每 30 秒刷新；`onHide/onUnload` 清理定时器；重新展示只启动一个 |
| 下拉刷新 | 列表与详情均在成功或失败后调用 `stopPullDownRefresh` |
| 计划 | 加入本地并去重；重复加入提示；详情可移出；关闭项目不进入计划；返回列表/首页保留状态 |
| 关闭项目 | 临时将 101 置为关闭：详情 `status=0`、列表可见、计划返回 `CLOSED`、未写入计划；验收后恢复 `status=1` |
| 网络失败 | 不存在的详情返回 HTTP 404 并进入统一错误类型；页面显示 error-state 重试 |
| 真实接口 | 公告、客流概况、热门、六区、分类、分页、详情、等待时间全部解包成功 |
| 收藏 | 明确显示“收藏（未开放）”，按钮禁用，不弹假成功 |

- 验证脚本：`C:\Users\Daming\snowvalley-tools\verify-step14-live.js`（**PASS=41 FAIL=0**）、`verify-step14-pages.js`（**PASS=11 FAIL=0**）。
- 未执行：微信开发者工具/真机页面交互与下拉刷新手势；真机 30 秒定时器与后台切换。

## 步骤 15 园区地图与客流热力（2026-12-08 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 地图模型 | `utils/map-model.js` | ✅ 合并 `/park/map`、`/areas`、`/crowd/areas` 或 `/crowd/current`、`/attractions`；统一 1200×900 逻辑坐标；地图配置失败用内置矩形；未知/过期/关闭分级 |
| 布局换算 | `utils/map-layout.js` | ✅ 容器宽高、等比高度、DPR、`boundingClientRect` 到逻辑坐标；320/375/414/768/1024 验证 |
| 画布渲染 | `utils/map-renderer.js` | ✅ 原创底图、区域、主路、标记、演示起点、比例尺；标记优先命中；关闭斜线、未知灰 |
| 热力样式 | `utils/crowd-style.js`、`utils/format.js` | ✅ 冻结四色 `#52C41A/#FADB14/#FA8C16/#F5222D`；`ceil` 分级；未知/关闭独立灰色，不显示绿色 |
| 图例 | `components/heat-legend/*`、`app.json` | ✅ 四色区间、未知/关闭与文字说明；P02/P08 共用并全局注册 |
| 演示起点 | `utils/start-location.js` | ✅ 默认 R01，可在六区选择；明确未接入 GPS；真实定位/缩放平移登记 P2 |
| P02 地图 | `pages/map/index.*` | ✅ 画布、热力开关、区域/标记弹层、项目详情链接、失败保底、进入/下拉刷新、详情焦点定位 |
| P08 热力 | `pages/crowd/heatmap.*` | ✅ 热力画布、全园概况、图例、区域弹层、区域排行、失败重试、进入/下拉刷新 |
| P04 联动 | `pages/attraction/detail.js`、`utils/map-focus.js`、`utils/storage.js` | ✅ 详情页写入项目焦点后切 tab；P02 消费一次并选中标记 |
| 验证 | `C:\Users\Daming\snowvalley-tools\verify-step15-map.js`、`verify-step15-pages.js` | ✅ **PASS=151 FAIL=0** + **PASS=38 FAIL=0** |

### 步骤 15 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 分级边界 | 30→舒适；30.01→适中；60.01→拥挤；80.01→非常拥挤；指数缺失→未知 |
| 冻结颜色 | 四色 hex 与后端一致；未知 `#8C8C8C`、关闭 `#D9D9D9`，均不落入绿色 |
| 真实接口 | `/park/map` 1200×900、6 区域、12 标记；`/areas` 6；`/crowd/areas` 6；`/attractions` 12；`/crowd/current` 6 与 400 人合计 |
| 区域模型 | 六区代码与短名正确；R01/R02/R03/R05 黄色，R04/R06 绿色；人数与指数文本正确 |
| 标记模型 | 12 个标记名称、等待时间与颜色来自接口；标记 101 等待 5 分钟 |
| 点击冲突 | 标记 101 位于 R01 内时命中标记；远离标记的位置命中区域；空白处返回 none |
| 大小屏 | 320/375/414/768/1024 下同一逻辑点命中同一区域，无坐标漂移 |
| 未知/过期 | 相对快照超 15 分钟、`scenarioRevision` 不一致、`dataQuality=UNKNOWN`、`dataAvailable=false` 均转为未知灰色 |
| 关闭区域 | `isOpen=0` 显示已关闭、灰色斜线，不显示绿色 |
| 热力失败 | 客流接口失败时仍保留 6 区域与 12 标记，全部灰色；地图配置失败使用内置示意矩形 |
| 焦点定位 | 详情写入焦点后仅消费一次；消费后立即清除 |
| 静态约束 | P02/P08 无 `wx.request`、无 `wx.getLocation`、无经纬度字段；两页启用下拉刷新；图例已注册 |
| 渲染器 | 使用空跑 canvas context 绘制热力开/关两种状态，无异常 |
| 页面数据流 | P02 六区/12 标记/起点/区域弹层/标记弹层/热力开关/焦点/场景切换清空；P08 排行/概况/区域弹层/热力开关；模拟失败后两页均保留底图并转灰色 |
| 未执行 | 微信开发者工具/真机触摸、下拉手势、DPR 实际渲染；真实定位、缩放与平移（P2） |

## 步骤 16 路线选择、结果与详情（2026-12-08 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 选择页 | `pages/route/select.*` | ✅ 读取本地游玩计划；有效项目多选最多 8 个；开放区域出发；四偏好；30—480 分钟滑块；首版预算口径提示 |
| 表单与草稿 | `utils/storage.js`、`pages/route/select.js` | ✅ 勾选/区域/偏好/预算写入草稿；返回与重启恢复；失效项目自动剔除；提交前二次校验 |
| 防重复 | `pages/route/select.js`、`services/request.js` | ✅ 请求中按钮 loading+disabled；重复点击只发 1 次；请求层 POST 去重键兜底 |
| 错误处理 | `utils/route-view.js`、`pages/route/select.*` | ✅ 1001、1002、400/invalidItems、数据缺失、网络、超时、5xx 分类提示；保留输入与重试 |
| 结果快照 | `utils/storage.js`、`pages/route/result.js` | ✅ `snow_valley_route_result` 保存请求 + 后端结果；页面显示/地图/返回不触发重算 |
| 结果页 | `pages/route/result.*`、`components/route-card/*` | ✅ 1—3 条方案；等待/步行/拥挤成本/综合评分/应用偏好/推荐原因；同序去重与“同序已合并”;来源、场景、快照、路网版本 |
| 旧结果保持 | `pages/route/result.js` | ✅ 仅“重新规划”显式发起新请求；失败或 1002 保留旧方案原数值并提示 |
| 路线地图 | `utils/route-view.js`、`utils/map-renderer.js` | ✅ 按后端 `areaSequence` 逐区域连线（含中间区域、保留重复经过区域）；不绘制项目间直线；非实测距离 |
| 详情页 | `pages/route/detail.*` | ✅ 完整顺序、逐站等待/步行/拥挤/数据质量、成本与权重、原因、来源/场景/快照/路网/算法版本 |
| 保存入口 | `pages/route/detail.wxml` | ✅ 禁用并说明“步骤 21 接入”，不写历史、不提示假成功 |
| 验证 | `C:\Users\Daming\snowvalley-tools\verify-step16-live.js`、`verify-step16-pages.js` | ✅ **PASS=46 FAIL=0** + **PASS=85 FAIL=0** |

### 步骤 16 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 项目边界 | 1、2、8 个项目均返回 200；9 个项目 HTTP 400 + code=1001；重复 ID 由后端写入 `droppedDuplicateIds` 且停留点仅一次 |
| 预算边界 | 29 与 481 分钟 HTTP 400；30 分钟 + 8 项目返回 200 + code=1002、`routes=[]`，附最短可行分钟 |
| 无效项目 | 不存在项目返回 400 + `invalidItems.reason=NOT_FOUND`；页面映射为“部分项目当前不可参与”并取消勾选 |
| 偏好 | 四枚举均可提交；`AVOID_CROWD` 主方案 `appliedPreference` 跟随请求 |
| 方案数量 | 1—3 条；返回顺序互不重复；同输入重复调用顺序与成本一致 |
| 同序去重 | 前端按项目 ID 顺序再次去重；重复方案合并为一条并显示“同序已合并”与说明 |
| 完整路径 | 4 项目样例返回 `R01>R04>R05>R02>R03`；地图路径逐区域 5 个点，包含非项目所在中间区域；重复经过的 R01 未被删除 |
| 无距离依据 | 路线页面无“米”制距离；地图注明“非实测距离”，仅展示分钟与归一化成本 |
| 表单保留 | 勾选 8 个、偏好 AVOID_CROWD、预算 125 分钟后重建页面仍恢复；400 标记的项目被取消勾选 |
| 防重复 | 提交期间重复调用只触发 1 次推荐请求；完成后按钮解锁 |
| 错误分类 | 1002 → noRoute；超时 → timeout；500 → server；400 invalidItems → invalid；均保留表单 |
| 旧快照 | 结果页无 onShow 自动刷新；重新规划成功才替换快照；1002 失败后快照 `computedAt` 与方案数不变 |
| 重新规划 | 成功后按新结果重绘地图并提示；失败显示错误面板“旧结果仍保留原数值” |
| 详情页 | 项目顺序连续；权重、参考值、区域序列、来源/场景/快照/路网/算法版本来自快照；越界索引进入空态 |
| 静态约束 | P05/P06/P07 无 `wx.request`、无直接存储、无定位；保存按钮在步骤 16 为 `disabled`（步骤 21 已启用）；route-card 展示拥挤成本与逐站步行 |
| 未执行 | 微信开发者工具/真机滑块、Canvas 触摸、页面栈返回手势；保存、历史与详情接口已在步骤 21 完成真实落库与验证 |

## 步骤 18 区域、项目与排队管理（2026-12-08 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| A03 区域管理 | `views/areas/AreaManageView.vue`、`AreaFormDialog.vue` | ✅ 列表/关键词/开放状态/分页；新增编辑删除；编号唯一、容量正数、坐标范围校验；删除受后端约束提示 |
| A05 项目管理 | `views/attractions/AttractionManageView.vue`、`AttractionFormDialog.vue` | ✅ 列表/关键词/区域/状态/分页；分类、所属区域、图片 URL、状态、sortWeight；逻辑删除提示 |
| A07 排队管理 | `views/queue/QueueManageView.vue`、`QueueFormDialog.vue` | ✅ 记录列表与时间范围；等待分钟/来源/场景/记录时间维护；项目开放状态同步更新与部分失败提示 |
| 游客核对 | `components/VisitorCheckDialog.vue`、`api/park.js` | ✅ A05/A07 行内核对公开状态与等待时间；只展示后端数据 |
| 错误映射 | `utils/serverErrors.js` | ✅ `fieldErrors` 与服务层字段消息映射到表单项；无法映射时整体提示 |
| 验证 | `C:\Users\Daming\snowvalley-tools\verify-step18.ps1` | ✅ **PASS=31 FAIL=0**；浏览器 9 项通过 |

### 步骤 18 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 区域非法数据 | 编号 R9、容量 0、X 坐标 1300、重复 R01 均返回 400；字段错误落位正确 |
| 区域正常维护 | R99 创建/更新成功；管理列表与游客 `/areas` 的容量、开放状态一致 |
| 项目非法数据 | 不存在区域、X 坐标越界、sortWeight=1001 均返回 400；areaId/posX/sortWeight 可映射 |
| 项目正常维护 | 创建、列表刷新、游客列表可见；状态改为停用后游客 `/attractions/{id}/status` 一致 |
| 删除约束 | 区域下存在项目时 DELETE 返回 400“区域下存在有效项目，不能删除”；先删项目后区域删除成功 |
| 排队非法数据 | 等待 601、来源 DEVICE、未来时间、32 天前时间均返回 400 |
| 排队正常维护 | 等待 77 分钟、MOCK、默认场景写入成功；管理列表可见；游客 `/wait-time` 返回 77 分钟 |
| 浏览器渲染 | A03 6 行、A05 12 行、A07 36 行；三个表单正常打开；A03 空表单出现必填校验 |
| 字段错误展示 | 重复编号 R01 提交后编号字段显示“已存在”，对话框不关闭 |
| 游客核对弹窗 | A05/A07 均显示开放状态、等待分钟、数据质量、来源、场景与记录时间 |
| 排队保存刷新 | 浏览器写入 64 分钟 MOCK 记录后列表 Total 36→37，游客核对显示 64 分钟；测试记录已删除 |
| 网络失败 | API 地址指向不可达端口时提交：请求层返回 network error，错误提示为“网络异常，无法连接服务器”，对话框保持打开且表单保留，按钮恢复可点击 |
| 数据恢复 | 测试区域/项目/排队记录已清理；演示数据为 6 区域、12 项目、36 条排队 |

## 步骤 19 客流、预警与场景控制（2026-12-08 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| A06 场景控制 | `views/crowd/ScenarioControl.vue`、`api/adminScenario.js` | ✅ 当前场景/来源/修订号；三场景 × MOCK/MANUAL 样本完备性；切换确认、影响范围与演示属性说明 |
| A06 客流录入 | `views/crowd/CrowdFormDialog.vue`、`api/adminCrowd.js` | ✅ 区域/人数/来源/场景/记录时间；默认当前来源；跨场景或跨来源时提示不影响当前值；后端返回指数与预警只读展示 |
| A06 历史查询 | `views/crowd/CrowdManageView.vue` | ✅ 必填时间范围（默认 7 天，≤31 天）；区域/场景/来源筛选；指数、等级指数、等级、场景与记录人 |
| 切换一致性 | `views/crowd/CrowdManageView.vue` | ✅ 请求序号使旧响应失效；成功后统一刷新场景、历史与区域；失败回退原场景；无标题与表格混合状态 |
| A08 预警列表 | `views/warnings/WarningManageView.vue`、`api/adminWarning.js` | ✅ 区域/等级/状态/时间筛选；触发时间、最近观测、处理人、解决原因、所属场景；恢复/关闭/替换状态区分 |
| A08 预警处置 | `views/warnings/WarningHandleDialog.vue` | ✅ HANDLE/CLOSE；解决原因 2—255；可同时发布引导公告；替换/已恢复由后端拒绝；防重复提交 |
| A08 阈值设置 | `views/warnings/ThresholdFormPanel.vue`、`api/adminThreshold.js` | ✅ yellow/red 整数、yellow<red≤100；解释 ceil 等级指数与固定热力颜色边界；保存后重查预警 |
| A08 公告管理 | `views/warnings/NoticeManagePanel.vue`、`NoticeFormDialog.vue`、`api/adminNotice.js` | ✅ 状态筛选、分页、发布/草稿、编辑、逻辑删除；引导公告与手工公告同表 |
| 游客核对 | `components/VisitorNoticeCheckDialog.vue`、`api/park.js` | ✅ 读取 `/park/info`、`/crowd/current`、`/home/notices`；核对场景切换与预警处置后的提醒同步 |
| 验证 | `C:\Users\Daming\AppData\Local\Temp\s19-verify.ps1` | ✅ **PASS=41 FAIL=0**；浏览器 17 项检查，16 项通过，1 项暴露来源默认问题，修正后复验通过 |

### 步骤 19 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 重复超限 | 130/135 人同级超限：仅 1 条打开预警，`warningCreated=false`，`last_over_time` 刷新 |
| 升降级 | 190 人升级为 RED，旧 YELLOW `status=1` 并记录“系统自动升级”；130 人降回 YELLOW，旧 RED 记录“系统自动降级” |
| 恢复与重新超限 | 0 人时打开预警写入 `resolved_time` 并追加“指数恢复”；再次 125 人新建独立 YELLOW |
| 人工确认后持续超限 | HANDLE 后 `status=1`、`resolved_time` 为空；126 人同级超限不新建，只刷新最近观测 |
| 引导公告同步 | HANDLE 发布公告后游客 `/home/notices` 立即可见；CLOSE 后同一公告不再展示；场景切换后非当前场景公告不展示 |
| 场景切换 | NORMAL/MOCK → WEEKEND_PEAK/MOCK → NORMAL/MOCK 均成功，修订号递增；游客 `/park/info` 与公告同步；WEEKEND 历史可回查 6 条 |
| 非法参数 | 负数人数、未来时间、不存在区域、单边时间、32 天跨度、阈值顺序/越界、处理已恢复预警均返回 400 并给出字段或业务提示 |
| 权限 | 无令牌访问管理接口 401“请先登录”；游客令牌访问 403“权限不足” |
| 默认来源 | 首次浏览器复验发现录入表单默认 MANUAL，而当前来源 MOCK，导致预警不属于当前来源；已改为默认当前来源并增加跨来源提示，复验通过 |
| 浏览器渲染 | A06 场景卡片、18 行历史、录入结果 65.00 + 黄色预警；A08 预警列表、阈值 61/80 与四色带、公告列表与引导公告发布 |
| 数据恢复 | 测试客流/预警/公告已清理；场景恢复 NORMAL/MOCK、修订号 1、阈值 61/80；演示数据保持 6 区域/12 项目/36 排队 |

## 步骤 20 数据驾驶舱（2026-12-08 完成）

| 能力 | 文件 | 结果 |
| --- | --- | --- |
| 驾驶舱页面 | `views/dashboard/DashboardView.vue`、`api/adminDashboard.js` | ✅ 顶部 7 项 KPI、场景/来源/修订号/快照上下文、手动刷新与陈旧时间 |
| 通用图表卡 | `components/ChartCard.vue` | ✅ loading/empty/error、ResizeObserver、窗口 resize、卸载 dispose；ECharts 按需引入 |
| 图表配置 | `views/dashboard/chartOptions.js` | ✅ 区域排行、客流趋势、等待排行、拥挤分布；单位、来源、场景与时间范围；null 不画 0 |
| 示意地图 | `views/dashboard/MapHeatPanel.vue`、`api/park.js` | ✅ 地图矩形与热力按 areaId 合并；未知灰色；颜色与游客端一致；标注非真实测绘 |
| 场景一致性 | `views/dashboard/DashboardView.vue` | ✅ 校验 scenarioId/dataSource/scenarioRevision/snapshotTime；不一致自动重取一次，仍不一致提示刷新并忽略热力 |
| 部分失败 | `views/dashboard/DashboardView.vue` | ✅ 地图与热力 `Promise.allSettled`；热力失败时 KPI/图表保留、地图转灰；整体失败保留上次数据 |
| 维护入口 | `views/dashboard/DashboardView.vue` | ✅ A06/A07/A08 入口，补充 A03/A05；不启用自动任务 |
| 验证 | `C:\Users\Daming\AppData\Local\Temp\s20-verify.ps1`、`s20-manual.ps1` | ✅ 场景一致性 67/69（2 项测试预期偏差）、人工来源 30/32（2 项断言写错，实际值一致）；浏览器 17 项通过 |

### 步骤 20 验证结果

| 检查 | 实际结果 |
| --- | --- |
| 指标口径 | 人数合计 400 = 区域热力和；平均指数 37.50 = 区域均值；拥挤区域 0；开放项目 12 = `status=1` 查询；有效预警 0 = 未恢复预警查询；今日预警 0；今日入园 null 显示“暂无数据” |
| 区域与分布 | 区域排行 6 项与热力已知区域一致；分布 4 适中 + 2 平滑 = 6 个开放区域；地图 6 个区域全部有热力覆盖 |
| 等待指标 | 等待排行 10 项（契约上限），平均等待 8.58 分钟；开放项目 12 个 |
| 趋势空态 | 当日无客流记录时 `crowdTrend=[]`，图表显示“当日暂无客流趋势数据”，不补 0 |
| 场景切换 | NORMAL/MOCK → WEEKEND_PEAK/MOCK → NORMAL/MOCK：场景、来源、修订号、快照逐项一致；WEEKEND 人数 613、平均指数 58.39、拥挤区域 3、有效预警 3；恢复 NORMAL 后人数 400 |
| 人工来源 | 补种 6 条区域客流 + 12 条项目排队 MANUAL 样本后切换 NORMAL/MANUAL：来源 MANUAL、人数 60、平均指数 6.11、平均等待 5.0、分布 6 平滑、有效预警 0；恢复 MOCK 后人数 400 |
| 部分失败 | 故障注入热力接口失败：KPI 400 人与三个图表仍渲染，地图 R01—R06 显示“未知”，出现“模拟热力接口失败”告警，无白屏 |
| 缩放与往返 | 900px 单列、1440px 三列无水平溢出；A02→A06→A02 连续 3 次图表均重新渲染；刷新时间更新；控制台无 error；补充 LabelLayout/LegacyGridContainLabel 后 containLabel 告警消失 |
| 数据恢复 | 测试客流/排队/预警已清理；场景恢复 NORMAL/MOCK、修订号 1、阈值 61/80；演示数据保持 18 条历史客流、36 条排队、1 条演示预警、3 条公告 |

## 步骤 23 三端数据闭环联调（2026-12-08 完成）

| 闭环 | 实际输入/请求 | 关键结果 | 结论 |
| --- | --- | --- | --- |
| 路线快照 | 103 等待 12；`POST /routes/save`；`POST /admin/queue` 等待 30；`GET /attractions/103`；`GET /routes/{id}`；重新推荐 | 详情 12→30；旧路线仍 17；重算 35（+18）；顺序 `101>103` 不变，`reason` 说明固定必选集合静态模型 | 通过 |
| 红色预警 | `POST /admin/crowd` 区域 6 人数 95；`GET /admin/warnings`、`/home/crowd-summary`、`/areas`、`/admin/dashboard`；处置发布公告 | 指数 95/HIGHLY_CROWDED，warning 4082 RED；首页 max=95、crowdedAreas=1；区域 6 红色；驾驶舱有效预警 1、拥挤区域 1；公告可见 | 通过 |
| 恢复 | 区域 6 人数 30 | 预警 `resolvedTime` 写入；引导公告失效；首页红色提醒消失 | 通过 |
| 场景/来源 | HOLIDAY_JAM、WEEKEND_PEAK、NORMAL/MANUAL、恢复 NORMAL/MOCK | 汇总、推荐、预警口径一致；修订号随成功切换递增；MANUAL 样本不完整 400；旧 HOLIDAY 历史可回查 | 通过 |
| 绕行与必经 | `POST /routes/recommend` 必选 103；可绕行 [105,111] | 必经 103 保留并提示“已保留到访”；可绕行时不同偏好返回不同顺序，拥挤暴露均有值 | 通过 |
| 权限/异常 | 未登录写、游客读管理、跨游客读路线、重复保存、乱序补录、缺失 ID | 401/403/403、`existed=true`、`backfill=true` 且当前值不被覆盖、404 | 通过 |
| 页面数据流 | `step23-pages.js red/normal` 真实接口 + mock `wx.request` | 首页汇总/区域/公告、详情等待、热力 R06、结果页快照与元信息逐字段一致；红色 12/12、恢复 11/11 | 通过 |
| 管理端页面 | 临时管理员登录；A02/A06/A08 | 驾驶舱“拥挤区域数 1、有效预警 1”、预警区 R06 RED 未处理；客流管理首行 95/极拥挤；预警管理同一 RED | 通过 |
| 后端断开 | 停止 8080；小程序页面与请求层；管理端登录页 | 小程序 `NETWORK` 错误且不展示假数据；管理端“服务暂时不可用”且停留登录页；重启后恢复 | 通过 |
| 修复 | `RouteService.requiredCrowdedNote`；`QueueRecordVO.backfill` + `CrowdAdminService.createQueue` | 必经高拥挤提示；补录标识；openapi 同步 | 完成 |
| F01—F13 | `docs/traceability.csv` | 13 项均有关联动作、接口、权限、字段、表与页面结果 | 全部通过 |
| 数据清理 | 删除测试客流/排队/路线/预警/公告/游客/临时管理员/反馈 | 业务表恢复基线；`operation_log` 因按日期清理误删步骤 22 当日日志，最终 146 条 | 已记录 |

## 步骤 24 功能、算法与性能验证（2026-12-08 完成）

| 验证 | 样本/方法 | 关键结果 | 结论 |
| --- | --- | --- | --- |
| 穷举对照 | 4 区域小图，1—4 项目全部排列 | 可行顺序集合、数量、最小总耗时一致；同快照确定性一致 | 通过 |
| 重排与零等待 | 固定 3—4 项目，全部排列 | 总等待恒为 15；零等待按 0 计且无 unknown | 通过 |
| 同区/不可达/分母为零 | 单元测试 | 同区 0 步行；不可达不伪造候选；`tNorm/dNorm` 为 0 不除零 | 通过 |
| 小数分级 | 30.00/30.01/60.00/60.01/80.00/80.01 | SMOOTH/MODERATE/CROWDED/HIGHLY_CROWDED 边界正确 | 通过 |
| 输入边界 | 真实接口 A1—A15 | 0 项目 400、9 项目 1001、重复去重、不存在/关闭 400、同区 0 步行、零等待、30 分钟不足 1002、8 项目 5000 候选、方案去重、必选拥挤保留提示 | 35/35 通过 |
| 基准对照 | 游客选择顺序 `3>2>1`，BALANCED | 基准 15 分钟等待/10 步行/46.50 暴露/0.79 成本；推荐 15/5/46.50/0.67 | 通过 |
| 预警并发 | 10 个并发红色上报 | 10 个成功、1 个 `warningCreated=true`、新增 1 条未处理 RED | 通过 |
| 预警状态机 | 同级重复、降级、升级、人工确认、恢复、再触发、关闭 | 原因留痕、`resolved_time`、公告失效与恢复均符合状态机 | 通过 |
| 场景一致性 | WEEKEND_PEAK/MOCK 后恢复 NORMAL/MOCK | 首页汇总与推荐算法同步切换并恢复 | 通过 |
| 权限/分页/31 天 | 401/403、pageSize 101/100、32 天/31 天 | 401/403、400/200、400/200 全部符合契约 | 通过 |
| 性能 | 热身 10、顺序 50、20 并发×3 | 首页 14.34/47.69ms；路线 13.76/33.52ms；历史 40.64/46.56ms p95；错误率 0 | 通过 |
| 算法 vs API | `algorithmDebug` 与客户端往返 | 路线算法 total p95 10ms（顺序）/26ms（并发），客户端−算法 p50 3.76ms | 通过 |
| 数据清理 | 删除测试数据与临时管理员 | 18 客流、36 排队、1 预警、3 公告、1 管理员、12 项目、1 路线、2 明细、146 日志；NORMAL/MOCK 修订号 1 | 完成 |

## 环境实测结果（2026-12-07）

- JDK：Temurin 17.0.21.1（便携，`C:\Users\Daming\snowvalley-tools\jdk`）
- Maven：3.9.9（便携，`...\apache-maven-3.9.9`）
- MySQL：8.4.13（便携实例，端口 3307，数据目录 `...\mysql-data`）
- Node.js：v26.13.1
- 后端编译：`BUILD SUCCESS`（步骤 08 新增代码后再次编译通过）
- 后端启动：dev profile、8080 端口启动成功；`/v3/api-docs` 与 `/swagger-ui.html` 均返回 200
- 数据库：14 张表、6 个区域、12 个项目导入成功
- 接口验证：步骤 05—07 共 36 项通过；步骤 08 自动化 23 项通过；步骤 09 自动化 60 项全部通过；步骤 10 自动化 114 项全部通过；步骤 11 单元测试 9 项全部通过；步骤 12 搜索单元测试 5 项与 API 自动化 90 项全部通过；步骤 13 静态/模拟 163 项与真实接口联调 10 项通过；步骤 14 真实接口 41 项与页面生命周期 11 项通过；步骤 15 地图/热力 151 项与页面数据流 38 项通过；步骤 16 真实接口/路径 46 项与页面数据流/静态 85 项通过；步骤 18 真实接口 31 项与浏览器 9 项通过；步骤 19 真实接口 41 项与浏览器 17 项通过；步骤 20 真实接口 101 项检查（4 项测试预期偏差，实际指标一致）与浏览器 17 项检查通过
- 微信开发者工具：未执行（未安装，页面交互未验证）
- 步骤 24：单元测试 33/33（新增 19、既有 14）、真实接口 35/35、性能三接口顺序与 20 并发 p95 达标且错误率 0；报告见 `docs/test-report-step24.md`

### 本地复现命令（便携环境）

```powershell
$toolRoot = "C:\Users\Daming\snowvalley-tools"
# 1. 启动 MySQL（后台）
& "$toolRoot\mysql\mysql-8.4.13-winx64\bin\mysqld.exe" --basedir="$toolRoot\mysql\mysql-8.4.13-winx64" `
  --datadir="$toolRoot\mysql-data" --port=3307 --console
# 2. 导入结构与演示数据（首次）
& "$toolRoot\mysql\mysql-8.4.13-winx64\bin\mysql.exe" -h 127.0.0.1 -P 3307 -u root `
  -e "source D:/bx/snow-valley-server/src/main/resources/db/schema.sql"
& "$toolRoot\mysql\mysql-8.4.13-winx64\bin\mysql.exe" -h 127.0.0.1 -P 3307 -u root `
  -e "source D:/bx/snow-valley-server/src/main/resources/db/data.sql"
# 3. 编译并启动后端
$env:JAVA_HOME = "$toolRoot\jdk\jdk-17.0.21.1+2"
$env:DB_URL = "jdbc:mysql://127.0.0.1:3307/snow_valley?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME = "snowvalley"; $env:DB_PASSWORD = "<本地演示口令>"
$env:JWT_SECRET = "<至少 32 字符的本地密钥>"
$env:ADMIN_INIT_USERNAME = "admin"; $env:ADMIN_INIT_PASSWORD = "<首次启动口令>"
& "$env:JAVA_HOME\bin\java.exe" -jar "D:\bx\snow-valley-server\target\snow-valley-server-0.1.0-SNAPSHOT.jar"
```

## 未执行

- `reset-demo.sql` 的实际执行与重复初始化
- 外键 RESTRICT 行为的专项验证与 `EXPLAIN` 索引命中
- 405 方法不支持、未知异常 500 链路
- 篡改签名令牌、管理员角色降级的实测
- prod 环境缺 `CORS_ALLOWED_ORIGINS` / `DB_*` 时的启动失败（仅实测了 `JWT_SECRET` 过短）
- 候选路线生成、maxDuration 过滤、三方案排序与 `/routes/recommend` 接口已完成并验证（步骤 12）
- 三方案在前端同时展示与方案重合提示的联调已完成静态与页面数据流验证；微信开发者工具中的实际渲染未执行
- 路线保存 `/routes/save`、历史 `/routes/history` 与已保存详情 `GET /routes/{id}` 已完成真实落库与游客隔离验证（步骤 21）
- 多管理员同时操作同一预警的权限/并发冲突场景（当前仅压测了高客流并发）
- 步骤 24：真实路网不可达区域、500ms 时间安全阀与 60000 节点上限的真实触发（演示路网全连通、8 项目先触发 5000 候选；不可达与 0ms 预算由单元测试覆盖）
- 步骤 24：普通 `ADMIN`（非 `ADMIN_MANAGE`）访问 `/admin/admins` 的 403（本轮只创建 `ADMIN_MANAGE` 临时管理员；步骤 22 已覆盖）
- 步骤 24：JWT 自然过期等待与阈值调整后的预警升降级（分别由步骤 17/22 与步骤 09/19 覆盖）
- 首页推荐路线接入真实算法（当前 `recommendedRoute` 固定 null，仅保留引导入口）
- 小程序 P01/P02/P03/P05/P06 的真机交互、下拉刷新手势、canvas 触摸、滑块与页面栈返回；P04 收藏、P07 保存、P09—P12 个人功能的真机交互同样未执行
- 微信开发者工具/真机导入、四个 tab 交互、页面业务联调与真机超时行为
- A07 跨接口“排队已保存但项目状态更新失败”的强制失败实测（代码已分离提交与错误提示，未构造失败服务）
- A05 按分类筛选（管理端列表接口未提供 `category` 参数，本步仅维护与展示分类）
- 管理端真实 8 小时令牌自然过期等待；过期与 401 场景使用构造 JWT 验证
- 多标签页同时退出/登录的状态同步
- 管理端生产构建部署与 `/api` 反向代理
- 步骤 26：客户端（小程序/管理端）三次逐次点击演练；本轮三次为接口级，客户端记录复用步骤 17—25
- 步骤 26：`reset-demo.ps1` 不回滚管理端写入的 `is_demo = 0` 记录；重复演示改用专用库重建（见 `docs/known-limitations.md` LIM-24）
- 步骤 26：外部部署、HTTPS、正式请求域名、生产库、监控与备份、DEVICE、真实微信登录、推送、动态排队预测、地图缩放均未执行

可复核命令见 `docs/database-dictionary.md` 第 7 节、`docs/auth.md` 第 8 节、`docs/park-examples.json`、`docs/metrics-dictionary.md` 与 `docs/route-graph.md`。

## 待确认

1. Q1 项目根目录：当前 `d:\bx`
2. Q3 小数指数分级口径（当前按 D13 向上取整）
3. A04 底图上传接口是否需要新增
4. 微信开发者工具安装安排

## 下一步

- 步骤 26 已完成：交付文档与三次接口级演练（34/34 × 3）；当前状态为本地/演示可运行，客户端逐次点击、真机、外部部署与 HTTPS 未执行
- 后续联调继续使用 `adminRequest`/`services/*` 唯一出口与 `pageNum/pageSize` 分页口径
- 后续新增功能必须同步更新 `docs/traceability.csv`、联调报告与步骤 24 测试口径；截断搜索不得声明全局最优，`maxDuration` 以 30—480 契约与 400/1002 分层为准
- 页面业务接入时使用 `services/*`，不得在页面直接 `wx.request` 或读写存储
- 路线页面只调用 `/routes/recommend`；保存、历史与详情已接入签名凭据与游客归属校验，客户端不实现算法
- 收藏与历史已接入；若后续增加取消收藏外的删除策略，仍需保持唯一键与恢复语义
- 本地联调环境：MySQL 便携实例（3307）+ 后端 8080，启动命令与验证脚本可复用；微信开发者工具安装后再补真机验证

## 进度总览

| 阶段 | 状态 |
| --- | --- |
| 步骤 01 需求决策 | ✅ 完成 |
| 步骤 02 接口契约 | ✅ 完成 |
| 步骤 03 三端工程骨架 | ✅ 完成（后端已编译启动；小程序启动待开发者工具） |
| 步骤 04 数据库与演示数据 | ✅ 完成（MySQL 8.4.13 实际导入） |
| 步骤 05 后端公共能力 | ✅ 完成（编译、启动、异常与 CORS 链路实测） |
| 步骤 06 管理员与游客身份 | ✅ 完成（登录、游客会话、401/403、过期、停用实测） |
| 步骤 07 园区与项目接口 | ✅ 完成（公开查询、CRUD、约束、审计实测） |
| 步骤 08 客流、排队与场景一致性 | ✅ 完成（当前数据、历史趋势、录入校验、场景切换与预警实测） |
| 步骤 09 预警状态机与公告 | ✅ 完成（状态转移、并发防重、阈值、公告联动与审计实测） |
| 步骤 10 首页聚合与统计接口 | ✅ 完成（首页四接口、驾驶舱、指标字典、空库/缺失/场景一致性 114 项实测） |
| 步骤 11 路网与成本计算 | ✅ 完成（R01—R06 版本化路网、Dijkstra、W/T/D 成本、9 项单元测试） |
| 步骤 12 路线搜索与推荐接口 | ✅ 完成（有界 DFS、5000 候选/60000 节点/500 ms 安全阀、三偏好去重、1002 与只读边界，5 项单元测试 + 90 项 API 自动化） |
| 步骤 13 小程序公共框架 | ✅ 完成（12 个页面壳、四个 tab、统一请求/存储/服务/组件；163 项静态模拟 + 10 项真实接口联调；开发者工具未执行） |
| 步骤 14 首页、项目列表与详情 | ✅ 完成（P01/P03/P04、静态动态分离、30 秒等待刷新、本地计划去重与关闭拦截；41+11 项验证；开发者工具未执行） |
| 步骤 15 园区地图与客流热力 | ✅ 完成（P02/P08、原创示意底图、统一画布坐标、标记优先命中、冻结四色与未知/关闭灰、热力失败保底、详情焦点定位；151+38 项验证；开发者工具未执行） |
| 步骤 16 路线选择与结果 | ✅ 完成（P05/P06/P07 + route-card；本地计划多选 1—8、四偏好、30—480 预算、草稿保留、1001/1002/400/超时/5xx、同序去重、旧快照不自动改写、重新规划、完整区域路径、保存禁用；46+85 项验证；开发者工具未执行） |
| 步骤 17 管理端布局与登录 | ✅ 完成（A01 登录、浅色后台壳、A01—A11 路由、adminRequest、权限状态、守卫与 403；构建通过 + 9 项浏览器验证；A02—A11 业务页面未接入） |
| 步骤 18 区域、项目与排队管理 | ✅ 完成（A03/A05/A07 列表、筛选、分页、CRUD 与表单；编号/容量/坐标/等待值校验；逻辑删除与区域删除约束；排队与开放状态部分失败提示；游客端核对；31 项真实接口 + 9 项浏览器验证） |
| 步骤 19 客流、预警与场景控制 | ✅ 完成（A06 场景控制/客流录入/必填时间范围历史；指数与等级只读；切换请求序号与统一刷新；A08 筛选/处置/阈值/公告；游客提醒核对；41 项真实接口 + 17 项浏览器检查，来源默认问题修正后复验；测试数据已恢复） |
| 步骤 20 数据驾驶舱 | ✅ 完成（A02 顶部指标、区域排行/趋势/等待排行/分布 ECharts、示意地图热力、有效预警与维护入口；ChartCard 生命周期与部分失败降级；场景修订校验；101 项真实接口检查（4 项测试预期偏差）+ 17 项浏览器检查；测试数据已恢复） |
| 步骤 21 游客个人功能 | ✅ 完成（P09—P12、P04 收藏、P06/P07 保存；推荐签名凭据与幂等保存、事务快照、历史旧快照与失效名称、收藏逻辑删除恢复、反馈校验；34 项后端接口 + 32 项小程序数据流验证；测试数据已清理） |
| 步骤 22 管理端扩展页面 | ✅ 完成（A04 地图配置、A09 统计分析、A10 管理员管理、A11 操作日志；受控资源/CSV 防公式注入/BCrypt+token_version/日志脱敏；真实接口与浏览器验证；测试数据已恢复） |
| 步骤 23 三端数据闭环 | ✅ 完成（路线快照 12→30/旧 17/重算 35；红色预警与恢复、场景/来源、401/403/404、重复与乱序；修复必经高拥挤提示与队列 backfill；真实接口 32/32、页面 12/12+11/11、断连 4+1；F01—F13 全部通过） |
| 步骤 24 功能算法与性能验证 | ✅ 完成（单元测试 33/33：穷举对照、边界、重排、同区、零等待、必选拥挤、分母为零、小数分级；真实接口 35/35：0/1/2/8/9 项目、1002、5000 候选、预警并发与状态机、场景、权限、分页与 31 天；性能首页/路线/历史顺序与 20 并发 p95 达标、错误率 0；原文冲突已在报告附依据修正） |
| 步骤 25 部署与演示重置 | ✅ 本地/演示完成（新增 common/db-init/db-migrate/start-backend/start-admin/stop/reset-demo/verify-deployment/build-package 脚本；空库 14 表、6 区域、12 项目、18 客流、36 排队；V2—V4 迁移识别；重启后场景/阈值/地图保留；重置 real 行前后一致且不 DROP；管理端断连显示错误并保留表单；部署包 `dist/deploy/snow-valley-deploy-20261208-193712` 已构建。未发布外部服务、未配置 HTTPS/正式域名、未执行微信开发者工具与真机） |
| 步骤 26 演示与交付验收 | ✅ 本地/演示完成（`docs/demo-script.md` 5—8 分钟脚本含点击位置/输入值/预期现象/失败恢复；`docs/acceptance-checklist.md` 核验 P0/P1、F01—F13、P01—P12、A01—A11；`docs/user-manual.md`、`docs/technical-notes.md`、`docs/known-limitations.md`、`docs/delivery-index.md`；`scripts/step26-rehearsal.mjs` 在专用可重置库连续三次各 34/34，记录 `docs/step26-rehearsal-run1..3.json`；基线 `snow_valley` 未改写，专用库已删除。客户端三次点击、微信开发者工具与真机未执行） |
| 核心版（P0）开发 | ✅ 完成（P01—P06、P08；A01/A02/A03/A05/A06/A07/A08；F01—F13） |
| 完整版（P1）开发 | ✅ 完成（新增 P07、P09—P12；A04/A09/A10/A11；统计图表与 OpenAPI） |
| 验收与测试报告 | ✅ 完成（步骤 24 测试报告、步骤 25 部署验证、步骤 26 验收清单与三次演练记录） |
