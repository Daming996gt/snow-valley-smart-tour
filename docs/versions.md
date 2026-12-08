# 版本基线与契约校验（步骤 02）

- 日期：2026-12-07
- 适用范围：Spring Boot 后端、Vue 3 管理端、微信原生小程序
- 结论性质：版本为“经官方资料核对后的锁定建议”；标 `待验证` 的项未从官方页面取得精确补丁号，不写成已确认

---

## 1. 核验方法

1. 只采用官方站点、官方文档或 npm 官方 registry 的公开数据，逐项记录链接与核验日期。
2. 设计书 1.7 的 JDK 17 / Spring Boot 3.2.x / MySQL 8.0.x 仅作为兼容性起点。
3. 若官方资料显示基线版本已停止支持，记录偏离原因、影响和回退方案。
4. 无法访问或数据异常时标记 `待验证`，不推测支持状态。

---

## 2. 版本锁定

| 组件 | 设计书基线 | 官方核验结论 | 锁定版本 | 依据 | 状态 |
| --- | --- | --- | --- | --- | --- |
| JDK | 17 | Spring Boot 4.2.0 要求 Java 17 及以上（兼容到 Java 27） | Temurin **17.0.21.1**（LTS，本机实测） | [Spring Boot System Requirements](https://docs.spring.io/spring-boot/system-requirements.html) | ✅ 已实测 |
| Spring Boot | 3.2.x | 3.2.x 已不在官方支持表内；4.2.x OSS 支持至 2027-12；4.1.x 至 2027-07 | **4.2.0** | [Spring Boot Support](https://spring.io/projects/spring-boot#support) | ⚠️ 偏离基线 |
| MyBatis-Plus | 未指定 | 3.5.18 同时提供 Boot 3 与 Boot 4 starter；Boot 4 支持自 3.5.13 起 | **3.5.18**，使用 `mybatis-plus-spring-boot4-starter` | [MyBatis-Plus 安装文档](https://baomidou.com/en/getting-started/install/) | ✅ 可锁定 |
| springdoc-openapi | 未指定 | 3.x 系列支持 Spring Boot 4，锁定 3.2.1 | **3.2.1**，使用 `springdoc-openapi-starter-webmvc-ui` | [springdoc.org](https://springdoc.org/) | ✅ 已编译启动，dev 下 `/v3/api-docs` 与 Swagger UI 均 200 |
| MySQL | 8.0.x | 8.0.46 于 2026-04 结束生命周期；8.4 为 LTS，Premier 支持至 2029-04 | **8.4.13 LTS** | [MySQL EOL 公告](https://www.mysql.com/support/eol-notice.html)、[endoflife.date/mysql](https://endoflife.date/mysql)、[8.0 Release Notes](https://dev.mysql.com/doc/relnotes/mysql/8.0/en/) | ⚠️ 偏离基线 |
| Maven | 未指定 | Spring Boot 4.2.0 要求 Maven 3.6.3 及以上 | **3.9.9**（本机实测） | 同上 System Requirements | ✅ 已实测 |
| Node.js | 未指定 | Node 26 于 2026-05 发布，2026-10 进入 LTS，EOL 2029-04 | **26.13.1**（本机实测） | [Node.js Releases](https://nodejs.org/zh-cn/about/previous-releases)、[Release Schedule](https://nodejs.org/zh-cn/blog/announcements/evolving-the-nodejs-release-schedule) | ✅ 本机已满足 |
| Vite | 未指定 | 8.4.1，engines `^20.19.0 \|\| >=22.12.0` | **8.4.1** | [npm: vite](https://registry.npmjs.org/vite/latest) | ✅ |
| @vitejs/plugin-vue | 未指定 | 6.1.1，peer 支持 Vite 5—8 | **6.1.1** | [npm: @vitejs/plugin-vue](https://registry.npmjs.org/@vitejs/plugin-vue/latest) | ✅ |
| Vue | Vue 3 | 实际解析为 3.5.47，满足 vue-router 5.6.1 的 `^3.5.34` 要求 | **3.5.47** | [npm: vue-router](https://registry.npmjs.org/vue-router/latest)、`package-lock.json` | ✅ |
| vue-router | 未指定 | 5.6.1 | **5.6.1** | 同上 | ✅ |
| Pinia | 未指定 | 4.1.0，peer `vue ^3.5.11` | **4.1.0** | [npm: pinia](https://registry.npmjs.org/pinia/latest) | ✅ |
| Element Plus | 未指定 | 2.14.9 | **2.14.9** | [npm: element-plus](https://registry.npmjs.org/element-plus/latest) | ✅ |
| ECharts | 未指定 | 6.1.0 | **6.1.0** | [npm: echarts](https://registry.npmjs.org/echarts/latest) | ✅ |
| Axios | 未指定 | 实际解析为 1.22.0 | **1.22.0** | `package-lock.json` | ✅ |
| 微信开发者工具 / 基础库 | 未指定 | 未从官方页面取得精确版本 | `待验证` | — | ⚠️ 待验证 |

### 兼容性说明

- Spring Boot 4.2.0 要求 Spring Framework 7.1+，使用 Jakarta EE 命名空间；项目代码从零开始，无迁移包袱。
- MyBatis-Plus 必须使用 `mybatis-plus-spring-boot4-starter`，不能使用 Boot 3 的 starter。
- MyBatis-Plus 3.5.9 起分页插件 `PaginationInnerInterceptor` 拆到 `mybatis-plus-jsqlparser`；本项目已显式引入同版本 3.5.18，否则编译报“找不到符号”。
- Spring Boot 4 使用 Jackson 3，`WRITE_DATES_AS_TIMESTAMPS` 不再是 `SerializationFeature`；日期格式配置改为 `spring.jackson.datatype.datetime.write-dates-as-timestamps: false`（实测启动通过）。
- MySQL 8.4 与 8.0 的差异主要集中在对已废弃语法与默认认证插件；本项目 DDL 使用 `utf8mb4` + InnoDB，未使用 8.0 独有特性，迁移风险低。
- Node 26.13.1 满足 Vite 8.4.1 与 plugin-vue 6.1.0 的 engines 要求。
- springdoc 仅在 dev/demo 环境启用；prod 关闭 `api-docs` 与 `swagger-ui`，避免暴露调试入口。
- vue-router 5.6.1 要求 Vue `3.5.34` 以上，因此 Vue 不能锁在 3.4.x；脚手架安装后以 `package-lock.json` 实际解析结果为准。

---

## 3. 偏离设计书的项与影响

| 项 | 设计书 | 实际锁定 | 原因 | 影响 | 回退方案 |
| --- | --- | --- | --- | --- | --- |
| Spring Boot | 3.2.x | 4.2.0 | 3.2.x 已停止 OSS 支持，存在未修复安全问题 | Security 配置、springdoc 版本需按 Boot 4 选型 | 若第三方库阻塞，可退到 3.5.x，但该分支 OSS 已于 2026-06 结束，不推荐 |
| MySQL | 8.0.x | 8.4.13 LTS | 8.0 于 2026-04 终止生命周期 | 驱动与 DDL 基本兼容 | 若现场环境只有 8.0，可按 8.0.46 运行，但需在验收记录注明非支持版本 |
| MyBatis-Plus 依赖 | 未指定 | Boot 4 starter | 与 Boot 4 匹配 | 包名与 starter 不同 | 无 |

以上两项偏离需在开发日志与答辩材料中明示，不能写成“按原文版本实现”。

---

## 4. 待验证清单

| 编号 | 项 | 影响 | 验证时点 |
| --- | --- | --- | --- |
| V1 | Maven 3.9.x 精确补丁号 | 构建可复现性 | ✅ 实测 3.9.9 |
| V2 | Temurin 17 精确补丁号 | 构建可复现性 | ✅ 实测 17.0.21.1 |
| V3 | Vue 3.5.x 精确补丁号 | 前端可复现性 | ✅ 已由 `package-lock.json` 解析为 3.5.47 |
| V4 | MySQL Connector/J 版本 | 驱动兼容性 | ✅ `dependency:tree` 实测 26.10.0（Spring Boot 4.2.0 管理） |
| V5 | springdoc-openapi 与 Boot 4 的兼容版本 | Swagger 可用性 | ✅ 3.2.1 实测启动成功，Swagger UI 返回 200 |
| V6 | 微信开发者工具与基础库版本 | 小程序预览 | 首次导入项目时验证 |
| V7 | Element Plus 2.14.9 在 Vue 3.5.x 下的构建 | 管理端构建 | ✅ 已验证：`npm run build` 成功 |

---

## 5. 契约校验方法

### 5.1 JSON 语法

```bash
node -e "JSON.parse(require('fs').readFileSync('docs/api-examples.json','utf8'));console.log('json ok')"
```

### 5.2 OpenAPI 规范校验

```bash
npx --yes @redocly/cli@latest lint docs/openapi.yaml
```

### 5.3 契约内部一致性（自定义 Node 脚本，临时脚本不入库）

检查项：

1. OpenAPI 中的“方法 + 路径”集合与 `permission-matrix.csv` 完全一致，无单边缺失、无重复。
2. `api-examples.json` 中每个示例的方法与路径都能在 OpenAPI 中找到对应操作。
3. OpenAPI 内所有 `$ref` 都能解析到已定义组件。
4. CSV 每行 10 列。

### 5.4 后续可执行的校验

- 后端骨架完成后用 springdoc 生成运行时 OpenAPI，与本文件做 diff。
- 用 Postman/Apifox 导入 `docs/openapi.yaml`，按 `docs/api-examples.json` 建立契约测试。
- 前后端联调时对每个响应断言 `code / message / data / timestamp` 四字段。

---

## 6. 校验结果（2026-12-07 实测）

| 检查 | 命令/方式 | 结果 |
| --- | --- | --- |
| JSON 语法 | `JSON.parse` | ✅ 通过，27 个顶层示例组 |
| OpenAPI 规范 | Redocly CLI | ✅ 通过，0 error，31 warning |
| 操作数量 | 自定义脚本 | 63 个操作，49 条路径（步骤 05 新增 `GET /health`） |
| 权限矩阵覆盖 | 自定义脚本 | 63 行 = 63 个操作，双向缺失均为 0，无重复“方法+路径” |
| 示例路径匹配 | 自定义脚本 | 25 组带请求的示例，0 处方法与路径不匹配 |
| `$ref` 完整性 | 自定义脚本 | 0 个悬空引用 |
| CSV 列数 | 自定义脚本 | 0 行异常 |

### Redocly 警告说明（非阻塞）

- `tag-description`：19 个标签未写描述，属文档完善项。
- `operation-4xx-response`：9 个只读 GET 未声明 4XX 响应（`/health` 与 8 个只读接口，实际由全局异常兜底），后续补齐。
- `no-unused-components`：`FieldError` 组件已定义但未在响应中引用，后续在参数错误响应中使用。
- `info-license`、`no-server-example.com`：本地演示地址与许可证声明，按需补充。

---

## 7. 页面 — 接口覆盖结果

### 7.1 小程序游客端

| 页面 | 动作 | 接口 / 本地行为 | 状态 |
| --- | --- | --- | --- |
| P01 首页 | 加载园区、客流、公告、热门 | `GET /home/overview`、`/home/hot-attractions`、`/home/crowd-summary`、`/home/notices` | ✅ |
| P01 首页 | 推荐路线卡片 | `data.recommendedRoute`（overview 内字段，工程补充） | ✅ |
| P01 首页 | 天气占位 | 本地静态占位，无接口 | ✅ 本地行为 |
| P01 首页 | 失败重试、下拉刷新 | `services/request.js` 统一处理 + onShow 轻量刷新 | ✅ 本地行为 |
| P02 地图 | 地图与区域底图 | `GET /park/map`、`/park/info`、`/areas` | ✅ |
| P02 地图 | 热力着色 | `GET /crowd/areas` | ✅ |
| P02 地图 | 点击区域 | `GET /areas/{id}`、`/areas/{id}/attractions` | ✅ |
| P02 地图 | 点击项目标记 | `GET /attractions/{id}`、`/attractions/{id}/wait-time` | ✅ |
| P03 项目列表 | 列表、分类、分页 | `GET /attractions`、`/attractions/categories` | ✅ |
| P04 项目详情 | 详情、状态、等待时间 | `GET /attractions/{id}`、`/{id}/status`、`/{id}/wait-time` | ✅ |
| P04 项目详情 | 收藏 | `POST /favorites`；收藏状态随详情/列表返回 | ✅ |
| P04 项目详情 | 加入游玩计划 | 本地状态管理，无接口（依据 8.4） | ✅ 本地行为 |
| P04 项目详情 | 30 秒轮询等待时间 | 复用 `/{id}/wait-time` | ✅ |
| P05 路线选择 | 项目、偏好、时长、出发区域 | `GET /areas`、`GET /attractions`、`POST /routes/recommend` | ✅ |
| P05 路线选择 | 本地校验与防重复提交 | 本地行为 | ✅ 本地行为 |
| P06 路线结果 | 方案、顺序、等待、步行、原因、评分 | `POST /routes/recommend` 响应 | ✅ |
| P06 路线结果 | 保存路线 | `POST /routes/save` | ✅ |
| P06 路线结果 | 地图示意 | `GET /park/map` + 项目坐标 | ✅ |
| P07 路线详情 | 快照详情 | `GET /routes/{id}` | ✅ |
| P08 热力图 | 全园与区域热力 | `GET /crowd/current`、`/crowd/areas` | ✅ |
| P09 个人中心 | 用户信息与入口 | `GET /users/me`；P1 补全展示 | ✅ 壳页 |
| P10 收藏 | 列表与取消 | `GET /favorites`、`DELETE /favorites/{id}` | ✅ P1 |
| P11 历史路线 | 列表与详情 | `GET /routes/history`、`/routes/{id}` | ✅ P1 |
| P12 意见反馈 | 提交 | `POST /feedback` | ✅ P1 |
| P12 意见反馈 | 使用说明 | 本地静态内容 | ✅ 本地行为 |

### 7.2 管理端

| 页面 | 动作 | 接口 / 本地行为 | 状态 |
| --- | --- | --- | --- |
| A01 登录 | 登录、退出 | `POST /admin/login`；退出为本地清除令牌 | ✅ |
| A02 驾驶舱 | KPI、排行、趋势、预警汇总 | `GET /admin/dashboard` | ✅ |
| A03 区域管理 | 列表、新增、编辑、删除、坐标 | `GET/POST /admin/areas`、`PUT/DELETE /admin/areas/{id}` | ✅ |
| A04 地图配置 | 读取与保存配置 | `GET/PUT /admin/map-config` | ✅ |
| A04 地图配置 | 底图上传 | 首版仅支持配置 URL；未定义上传接口 | ⚠️ 待确认 |
| A05 项目管理 | 列表、新增、编辑、删除、上下架 | `GET/POST /admin/attractions`、`PUT/DELETE /admin/attractions/{id}` | ✅ |
| A06 客流管理 | 历史查询、录入、场景选择 | `GET/POST /admin/crowd`、`GET/PUT /admin/scenario` | ✅ |
| A07 排队管理 | 历史查询、维护等待时间、开放状态 | `GET/POST /admin/queue`、`PUT /admin/attractions/{id}` | ✅ |
| A08 预警管理 | 列表、处理、关闭、发布引导 | `GET /admin/warnings`、`PUT /admin/warnings/{id}`、`POST /admin/notices` | ✅ |
| A08 预警管理 | 阈值设置 | `GET/PUT /admin/settings/thresholds` | ✅ |
| A09 数据统计 | 历史趋势、区域对比 | `GET /admin/stats/trend`、`/admin/stats/area-comparison` | ✅ |
| A09 数据统计 | 报表导出 | 前端基于已获取数据生成 CSV，无接口 | ✅ 本地行为 |
| A10 管理员管理 | 列表、新增、编辑、删除 | `GET/POST /admin/admins`、`PUT/DELETE /admin/admins/{id}` | ✅ |
| A11 操作日志 | 按管理员、时间、类型检索 | `GET /admin/operation-logs` | ✅ |

### 7.3 覆盖结论

- 原文 4.5 的 40 个接口全部保留原名与原方法。
- 补齐 22 个缺口接口（匿名会话、管理列表、场景、阈值、公告、地图配置、管理员、日志、统计），均标记为 `[工程补充]`。
- 每个页面动作均有明确接口或明确的本地行为；唯一未闭合项是 A04 底图上传（待确认是否新增文件上传接口）。

---

## 8. 本步未执行

- 未编写任何后端、管理端、小程序业务代码。
- 未生成运行时 OpenAPI，未做接口联调。
- 未安装 JDK、Maven、MySQL；版本锁定表中相关项未在本机验证。
- 未做性能测试，任何性能目标均未写成“已达标”。
