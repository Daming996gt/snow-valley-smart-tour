# 雪谷智游交付目录与交付说明（步骤 26）

- 交付日期：2026-12-08
- 项目根目录：`d:\bx`
- 部署包目录：`d:\bx\dist\deploy\snow-valley-deploy-<yyyyMMdd-HHmmss>`（每次构建生成；以 `MANIFEST.txt` 的 `Built at` 为准）
- 部署包压缩文件：`d:\bx\dist\snow-valley-deploy-<yyyyMMdd-HHmmss>.zip`
- 交付状态：**本地/演示可运行，未发布到外部服务，未真机验证**

## 0. 首版能力声明

1. 地图和区域为原型示例：1200×900 示意画布与六区矩形不是真实测绘，不支持缩放/平移。
2. 容量、步行时间、权重为演示假设：区域容量、路网边权、成本权重是设计参数，不是实测标定。
3. 客流仅支持 `MOCK`/`MANUAL`；未接入 DEVICE，`DEVICE` 写入被拒绝。
4. 路线预算 `maxDuration` 只累计等待与步行，不包含体验时长与返程时长。
5. 有限候选搜索（5000 候选/60000 节点/500 ms）不保证全局最优，只声明已搜索范围内最优。
6. 静态必选项目模型不保证减少总排队时间；固定项目集合下总等待与顺序无关。

实际完成范围以 `docs/acceptance-checklist.md` 为准：P0 核心演示闭环与 P1 完整版补齐项均已核验；未执行项单列，不写成已通过。

## 1. 交付物总览

| 交付物 | 文件 | 说明 |
| --- | --- | --- |
| 演示脚本 | `docs/demo-script.md` | 5—8 分钟，含点击位置、输入值、预期现象、失败恢复 |
| 验收清单 | `docs/acceptance-checklist.md` | P0/P1、F01—F13、P01—P12、A01—A11、三次演练 |
| 用户手册 | `docs/user-manual.md` | 游客端与管理端操作、常见问题 |
| 技术说明 | `docs/technical-notes.md` | 架构、数据、算法、鉴权、接口、配置、验证 |
| 已知限制 | `docs/known-limitations.md` | 33 条限制 + 残余缺陷 + 演进优先级 |
| 交付目录 | 本文件 | 文件位置、构建方式、完成/未完成项 |
| 演练记录 | `docs/step26-rehearsal.md`、`run1..3.json` | 同一可重置环境三次接口级演练 |
| 测试报告 | `docs/test-report-step24.md`、`step24-*.json` | 算法、接口、性能 |
| 部署手册 | `docs/deployment.md` | 启动、停止、重置、故障定位、未执行项 |
| 故障手册 | `docs/deployment.md` 第 8/11/12 节 | 配置缺失、常见故障、后端不可达降级 |
| 已知问题清单 | `docs/known-limitations.md` 第 7 节 | 残余缺陷与处理 |

## 2. 可运行代码与构建方式

### 2.1 代码目录

| 目录 | 内容 |
| --- | --- |
| `d:\bx\snow-valley-server` | Spring Boot 后端、算法、单元测试 |
| `d:\bx\snow-valley-admin` | Vue 3 + Element Plus + ECharts 管理端 |
| `d:\bx\snow-valley-miniprogram` | 微信原生小程序 P01—P12 |
| `d:\bx\db` | 建表、演示数据、重置 SQL |
| `d:\bx\scripts` | 检查、初始化、迁移、启动、停止、重置、验证、演练 |
| `d:\bx\docs` | 契约、数据、测试、演示、交付文档 |

### 2.2 构建命令

```powershell
# 后端（JDK 17 + Maven 3.9.9）
mvn -f .\snow-valley-server\pom.xml -DskipTests package

# 管理端（Node.js 26.13.1）
npm --prefix .\snow-valley-admin ci
npm --prefix .\snow-valley-admin run build

# 部署包（默认重新构建；-SkipBuild 只用现有产物）
powershell -ExecutionPolicy Bypass -File .\scripts\build-package.ps1
```

锁定版本与偏离说明见 `docs/versions.md`、`docs/deployment.md` 第 2 节。

## 3. 数据库脚本

| 文件 | 用途 |
| --- | --- |
| `snow-valley-server\src\main\resources\db\schema.sql` | 14 张表、11 个外键、34 个 CHECK，含 V2—V4 列 |
| `snow-valley-server\src\main\resources\db\data.sql` | 6 区域、12 项目、18 客流、36 排队、3 公告、1 预警、1 路线、1 收藏、1 反馈 |
| `snow-valley-server\src\main\resources\db\reset-demo.sql` | 只删除 `is_demo = 1` 的瞬时行 |
| `snow-valley-server\src\main\resources\db\migration\V1..V4` | 版本化迁移 |
| `scripts\db-init.ps1` | 建库、应用 schema/data、调用迁移 |
| `scripts\db-migrate.ps1` | 按 `information_schema` 判断 V2—V4，幂等执行 |
| `scripts\reset-demo.ps1` | 限定 demo 环境与 `is_demo = 1` 的重置 |

数据字典：`docs/database-dictionary.md`；演示样本：`docs/demo-data.md`。

## 4. 路网与演示样本

| 文件 | 用途 |
| --- | --- |
| `snow-valley-server\src\main\resources\config\park-graph-v1.json` | 6 区域、8 条无向边（16 有向边） |
| `docs\route-graph.md` | 路网、边权、R06 演示假设、算法口径 |
| `docs\demo-data.md` | 三场景样本、区域容量、项目 ID、固定时间 |
| `docs\metrics-dictionary.md` | 首页与驾驶舱指标口径 |

## 5. OpenAPI 与配置示例

| 文件 | 用途 |
| --- | --- |
| `docs\openapi.yaml` | 63 个操作、49 条路径的接口契约 |
| `deploy\env\demo.env.example` | 演示环境变量示例（不含真实密码） |
| `deploy\env\prod.env.example` | 生产环境变量示例（不含真实密码） |
| `docs\auth.md` | JWT、角色、401/403 与令牌版本 |
| `docs\permission-matrix.csv` | 接口权限矩阵 |

## 6. 测试与验证报告

| 文件 | 内容 |
| --- | --- |
| `docs\test-report-step24.md` | 算法、接口、性能；已通过/未通过/未执行；口径修正 |
| `docs\step24-functional-results.json` | 35/35 功能与算法验证 |
| `docs\step24-performance.json` | 首页/路线/历史顺序与 20 并发测量 |
| `docs\step25-results.json` | 部署验证 18/18 |
| `docs\integration-report-step23.md` | 三端闭环、F01—F13 |
| `docs\traceability.csv` | 功能追踪矩阵 |
| `docs\step26-rehearsal-run1..3.json` | 三次接口级演练各 34/34 |
| `docs\step26-rehearsal.md` | 三次演练范围、环境、基线保护 |

## 7. 用户与管理员说明

- 游客端：`docs/user-manual.md` 第 2 节（首页、地图、项目、路线、收藏、历史、反馈）。
- 管理端：`docs/user-manual.md` 第 3 节（A01—A11）。
- 演示讲解：`docs/demo-script.md`。
- 验收：`docs/acceptance-checklist.md`。

## 8. 故障手册

| 场景 | 位置 |
| --- | --- |
| 配置缺失、端口占用、启动失败 | `docs/deployment.md` 第 8 节 |
| 重启后配置保留 | `docs/deployment.md` 第 9 节 |
| 演示重置范围 | `docs/deployment.md` 第 10 节 |
| 常见故障定位与恢复 | `docs/deployment.md` 第 11 节 |
| 后端不可达降级 | `docs/deployment.md` 第 12 节 |
| 演示现场速查 | `docs/demo-script.md` 第 11 节 |

## 9. 已知问题

见 `docs/known-limitations.md`。最影响重复演示的是：

- `reset-demo.ps1` 不删除管理端写入的 `is_demo = 0` 记录；重复演示需重建专用演示库。
- 单区更新后区域人数合计显示“当前不可用”，属于快照口径。
- 截断搜索只声明已搜索范围内最优。
- 客户端未做三次逐次点击演练。

## 10. 部署包内容

`scripts\build-package.ps1` 生成：

```text
snow-valley-deploy-<timestamp>\
├── server\snow-valley-server.jar
├── admin\                         # 管理端静态构建产物
├── miniprogram\                   # 小程序源码
├── db\schema.sql / data.sql / reset-demo.sql / migration\V1..V4
├── scripts\                       # 检查、初始化、迁移、启动、停止、重置、验证、构建、演练
├── env\demo.env.example / prod.env.example
├── docs\                          # 部署、版本、数据、接口、测试、演示、验收、手册、限制
├── README.md
└── MANIFEST.txt                   # 构建时间、版本、文件清单、未部署声明
```

压缩包位于 `d:\bx\dist\snow-valley-deploy-<timestamp>.zip`。

## 11. 完成项、残余缺陷、未执行验证

### 11.1 完成项

- P0 核心范围与 P1 完整范围代码完成；F01—F13 全部通过。
- 核心演示闭环已覆盖：浏览园区 → 选择项目 → 生成可解释路线 → 管理员修改排队或客流 → 游客刷新看到变化 → 预警处置与恢复 → 重新计算路线（步骤 23/26）。
- 完整版补齐项已核验：游客个人中心、收藏、历史、反馈、路线保存详情；地图配置、统计分析、管理员管理、操作日志（P09—P12、P07、A04、A09、A10、A11）。
- 后端、管理端、小程序三端可运行；路线算法、预警、权限、历史快照有测试记录。
- 部署、启动、停止、重置脚本与手册完成；部署验证 18/18。
- 演示脚本、验收清单、用户手册、技术说明、已知限制、交付目录完成。
- 同一可重置环境接口级演练三次，各 34/34 通过。

### 11.2 残余缺陷

- 见 `docs/known-limitations.md` 第 7 节；当前无未记录的功能性崩溃或数据破坏缺陷。
- 首次演练脚本的响应结构假设错误已修正并重跑。

### 11.3 未执行验证

| 项目 | 状态 |
| --- | --- |
| 微信开发者工具逐次点击 | 未执行 |
| 真机与局域网请求 | 未执行 |
| 外部服务器/云平台部署 | 未执行 |
| HTTPS 证书与正式请求域名 | 未执行 |
| 生产 MySQL、备份、监控 | 未执行 |
| DEVICE 接入、真实微信登录、推送、动态排队预测、地图缩放 | 未接入 |

## 12. 快速验收命令

```powershell
# 1) 环境检查
powershell -ExecutionPolicy Bypass -File .\scripts\check-env.ps1 -Profile demo

# 2) 启动后端与管理端
powershell -ExecutionPolicy Bypass -File .\scripts\start-backend.ps1 -Profile demo
powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode dev

# 3) 部署验证
powershell -ExecutionPolicy Bypass -File .\scripts\verify-deployment.ps1 -Mode all `
  -BaseUrl http://127.0.0.1:8080/api/v1 -BackendPort 8080 -Profile demo

# 4) 演示演练（需先准备可重置演示库，见 docs/step26-rehearsal.md）
node .\scripts\step26-rehearsal.mjs --run 1

# 5) 停止
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1 -Target all
```
