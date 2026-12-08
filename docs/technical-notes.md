# 雪谷智游技术说明

- 版本：2026-12-08
- 适用：本地/演示交付
- 相关：`docs/openapi.yaml`、`docs/database-dictionary.md`、`docs/route-graph.md`、`docs/auth.md`、`docs/deployment.md`

## 1. 总体架构

```text
微信小程序（游客端）        管理端（Vue 3）          终端/脚本
P01—P12，services/request  A01—A11，utils/request  部署、验证、演练
          \                    /
           \                  /
            HTTP JSON /api/v1
                    |
        Spring Boot 4.2.0 单体后端
        controller → service → mapper
        algorithm（路网/成本/搜索）
                    |
              MySQL 8.4（仅后端）
```

- 游客端与管理员端都不直连数据库；数据库账号只出现在后端环境变量。
- 小程序 `wx.request` 不受浏览器 CORS 限制，但受微信合法请求域名限制；管理端受后端 `CORS_ALLOWED_ORIGINS` 限制。
- 单体部署，无消息队列、无缓存中间件；适合单机演示，不宣称高可用。

## 2. 工程结构

| 目录 | 内容 |
| --- | --- |
| `snow-valley-server` | Spring Boot 后端、算法、单元测试 |
| `snow-valley-admin` | Vue 3 + Element Plus + ECharts 管理端 |
| `snow-valley-miniprogram` | 微信原生小程序 |
| `db` | `schema.sql`、`data.sql`、`reset-demo.sql`、版本化迁移 |
| `scripts` | 环境检查、初始化、迁移、启动、停止、重置、验证、演练 |
| `docs` | 契约、数据字典、部署、测试、演示、交付 |
| `deploy/env` | 环境变量示例（不含真实密码） |

## 3. 数据模型

14 张业务表：

| 分类 | 表 | 说明 |
| --- | --- | --- |
| 园区 | `park_info` | 单行配置：场景、来源、阈值、地图版本、坐标画布 |
| 园区 | `park_area` | 6 个区域，编码 R01—R06，容量与矩形坐标 |
| 园区 | `attraction` | 12 个项目，区域、分类、容量、坐标、开放状态 |
| 客流 | `crowd_data` | 区域客流快照：人数、指数、等级、场景、来源、记录时间 |
| 排队 | `queue_record` | 项目等待快照：等待分钟、场景、来源、记录时间 |
| 预警 | `warning_record` | 区域预警：等级、状态、处理原因、恢复时间 |
| 公告 | `system_notice` | 游客公告：标题、内容、发布/失效时间 |
| 路线 | `route_record` / `route_item` | 保存的路线快照与项目明细 |
| 游客 | `sys_user` | 匿名游客身份 |
| 游客 | `user_favorite` | 收藏，唯一键 + 逻辑删除 |
| 游客 | `feedback` | 意见反馈 |
| 管理 | `sys_admin` | 管理员、角色、BCrypt 哈希、令牌版本 |
| 管理 | `operation_log` | 写操作审计，只读接口 |

关键约束：11 个外键、34 个 CHECK；演示行 `is_demo = 1`；重置只删除演示瞬时行，不删除管理员与日志。

## 4. 客流指数与分级

- 指数：`crowd_index = round(visitor_count / capacity * 100, 2)`。
- 等级指数：`levelIndex = ceil(crowd_index)`，0 保持 0。
- 等级：0—30 `SMOOTH`，31—60 `MODERATE`，61—80 `CROWDED`，81—100 `HIGHLY_CROWDED`。
- 热力颜色固定四档，不随预警阈值变化；未知、过期、关闭、来源不一致进入灰色态。
- 区域人数合计只在“所有覆盖区域同一快照时刻”时返回；否则 `totalVisitors = null`、`totalVisitorsAvailable = false`，不跨时刻相加。
- 首版客流来源仅支持 `MOCK`/`MANUAL`；`DEVICE` 写入被拒绝。

## 5. 预警规则

- 默认阈值：黄色 `61`（含）、红色 `80`（不含）；管理端只接受整数且黄 < 红。
- 判定使用 `levelIndex = ceil(crowd_index)`，避免小数落空。
- 同一区域、同一等级、未处理（`status = 0`）的预警去重，并发写入只保留一条。
- 等级上升时升级已有预警；等级下降后重新判断；低于黄色阈值且原来存在未处理预警时，自动恢复并记录恢复时间。
- 人工处置：`HANDLE` 标记已确认但不伪造恢复；`CLOSE` 关闭。可同时发布游客引导公告。
- 预警与公告是两个对象；公告下架或失效后游客端不再展示。

## 6. 路网与路线算法

### 6.1 路网

- 版本 `park-graph-v1`：6 个区域、8 条无向边（16 条有向边）。
- 边权为演示步行分钟，不是实测距离；`R06` 连边在 `docs/route-graph.md` 中标注为演示假设。
- 同区移动 0 分钟；不可达返回 `reachable = false`，不生成方案。

### 6.2 成本

```text
T = 各必选项目等待分钟之和（缺失按 0，并记录 unknownWaitAttractionIds）
D = 实际最短路径步行分钟之和
W = 路线实际经过区域（含中间区域）按步行暴露时间加权的 crowd_index
    零步行时对经过的不同区域等权平均
    高拥挤（>80）每个不同区域 +10，总加成封顶 +20，W 封顶 100

T_norm = T / T_ref（T_ref 为同一候选集可达路线 T 的最大值，0 则记 0）
D_norm = D / D_ref（同上）
W_norm = W / 100
totalCost = α·T_norm + β·D_norm + γ·W_norm，保留两位小数
```

偏好权重：

| 偏好 | α | β | γ |
| --- | --- | --- | --- |
| `BALANCED` 均衡 | 0.4 | 0.3 | 0.3 |
| `LESS_QUEUE` 少排队 | 0.6 | 0.1 | 0.3 |
| `LESS_WALK` 少步行 | 0.2 | 0.6 | 0.2 |
| `AVOID_CROWD` 避开拥挤 | 0.2 | 0.2 | 0.6 |

### 6.3 搜索

- 有界 DFS：项目按数字 ID 升序展开，保证同输入同结果。
- 剪枝：累计 `T + 已走路分钟` 超过 `maxDuration` 即停止该分支。预算只含等待与步行，不含项目体验时长，也不含返回起点的路程。
- 上限：候选 5000、扩展节点 60000、时间安全阀 500 ms。
- 去重：按项目顺序签名去重；最多返回 3 条。
- 截断：搜索受限时只声明“已搜索范围内最优”，不声明全局最优；无可选方案时尝试一次确定性最近邻兜底，兜底也不可达/超预算则不返回。
- 必选项目不因区域拥挤被删除；拥挤时在解释中追加“已保留到访，请预留排队时间”。
- 固定项目集合下 `T` 与顺序无关；算法优化顺序、`D` 与 `W`。

## 7. 鉴权与权限

| 身份 | 令牌 | 角色 | 说明 |
| --- | --- | --- | --- |
| 公开 | 无 | — | 健康检查、园区/地图/项目/客流/路线推荐等只读 |
| 游客 | JWT `typ=GUEST` | `GUEST` | 收藏、历史、反馈；按 `sub` 隔离数据 |
| 管理员 | JWT `typ=ADMIN` | `ADMIN` | 常规管理操作 |
| 管理员管理 | JWT `typ=ADMIN` | `ADMIN_MANAGE` | A10 管理员管理 |

- HS256，`JWT_SECRET` 至少 32 字符；缺失或过短拒绝启动。
- 每次请求回查数据库角色与状态；停用、改密、降级后 `token_version` 递增，旧令牌 401。
- 401 清理登录态；403 保留登录态但拒绝操作。
- 密码 BCrypt；接口不返回哈希；日志不记录口令与完整令牌。

## 8. 接口约定

- 统一响应：`{ code, message, data, requestId }`；成功 `code = 200`。
- 常用业务码：`400` 参数错误、`401` 未认证、`403` 无权限、`404` 不存在、`1002` 预算内无可行路线、`500` 服务异常。
- 分页：`pageNum` 从 1 开始，`pageSize` 最大 100。
- 统计与历史时间范围最长 31 天；历史默认最近 7 天。
- 契约文件 `docs/openapi.yaml`；开发调试入口 `/swagger-ui.html`（仅本地/开发）。

## 9. 配置

| 变量 | 用途 | 约束 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` / `demo` / `prod` | 生产必须 `prod` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 数据库 | 只给后端 |
| `JWT_SECRET` | 令牌签名 | ≥32 字符 |
| `CORS_ALLOWED_ORIGINS` | 管理端来源 | 逗号分隔，禁止 `*` |
| `ADMIN_INIT_USERNAME` / `ADMIN_INIT_PASSWORD` | 首次创建管理员 | 同时设置；已存在则跳过 |
| `DEMO_SCENARIO` / `DEMO_DATA_SOURCE` | 演示覆盖 | 仅演示 |
| `JAVA_EXE` / `MVN_CMD` / `MYSQL_CLIENT` | 脚本定位工具 | 不在 PATH 时设置 |

示例见 `deploy/env/*.example`，不含真实密码。

## 10. 构建与运行

```powershell
# 后端
mvn -f .\snow-valley-server\pom.xml -DskipTests package
java -jar .\snow-valley-server\target\snow-valley-server-0.1.0-SNAPSHOT.jar

# 管理端
npm --prefix .\snow-valley-admin ci
npm --prefix .\snow-valley-admin run build
npm --prefix .\snow-valley-admin run dev

# 数据库
powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1

# 部署包
powershell -ExecutionPolicy Bypass -File .\scripts\build-package.ps1
```

完整顺序、停止、重置与故障定位见 `docs/deployment.md`。

## 11. 验证记录

| 层面 | 记录 | 结果 |
| --- | --- | --- |
| 单元测试 | 步骤 24 | 33/33 |
| 真实接口功能与算法 | 步骤 24 | 35/35 |
| 性能 | 步骤 24 | 首页、路线、历史均达设计目标；20 并发错误率 0 |
| 部署与重置 | 步骤 25 | 18/18 |
| 演示接口流程 | 步骤 26 | 三次各 34/34 |
| 三端闭环 | 步骤 23 | 接口 32/32；页面数据流 12/12、11/11；F01—F13 |

性能摘要（步骤 24）：首页顺序 p95 14.34 ms / 20 并发 47.69 ms；路线 13.76 / 33.52 ms；历史 40.64 / 46.56 ms；样本为顺序 50、并发 20×3，热身 10，错误率 0。机器为本机单实例，结果不外推到生产。

## 12. 真实性边界

### 12.1 首版能力说明

1. **地图和区域为原型示例**：1200×900 示意画布与六区矩形不是真实测绘，不支持缩放/平移。
2. **容量、步行时间、权重为演示假设**：区域容量、路网边权、成本权重是设计参数，不是实测标定。
3. **客流仅支持 `MOCK`/`MANUAL`**：未接入 DEVICE；`DEVICE` 写入被拒绝。
4. **路线预算未包含体验与返程时长**：`maxDuration` 只累计等待与步行，不含项目体验和返回起点。
5. **有限候选搜索不保证全局最优**：候选 5000、节点 60000、500 ms 截断，只声明已搜索范围内最优。
6. **静态必选项目模型不保证减少总排队时间**：固定项目集合下总等待与顺序无关，算法优化顺序、步行与拥挤暴露。

### 12.2 其他边界

- 当前只有 `MOCK` 演示数据；`DEVICE` 未接入，后端拒绝 `DEVICE` 写入。
- 没有入园事件数据，因此不展示“今日入园人数”“累计入园趋势”。
- 微信登录、消息推送、动态排队预测未接入。
- 未部署外部服务、未配置 HTTPS 与正式域名、未真机验证；不得标记“已上线”。
- 截断搜索只声明已搜索范围内最优；不把接口级演练说成客户端三次点击通过。
