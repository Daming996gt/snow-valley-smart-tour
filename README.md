# 雪谷智游

冰雪主题园区智慧导览与客流管理系统。仓库内包含三个独立模块与文档。

> 部署状态：当前为**本地/演示可运行**，未发布到任何外部服务，未配置 HTTPS 证书、
> 正式域名、生产数据库或微信真机。部署步骤见 [docs/deployment.md](docs/deployment.md)，
> 在完成第 14 节“未执行项”前不得标记为已上线。

## 目录

```
.
├── snow-valley-miniprogram/   微信原生小程序（游客端）
├── snow-valley-admin/         Vue 3 + Element Plus + ECharts（管理端，JavaScript）
├── snow-valley-server/        Spring Boot 4.2 + MyBatis-Plus（单体后端，Java 17）
├── docs/                      需求决策、接口契约、版本基线与进度
└── scripts/                   本地环境检查与启动脚本
```

## 环境要求

| 工具 | 实际锁定版本 | 当前状态 |
| --- | --- | --- |
| JDK | Temurin 17.0.21.1 | 已安装并实测 |
| Maven | 3.9.9 | 已安装并实测 |
| MySQL | 8.4.13 LTS（服务端/客户端） | 已安装并实测 |
| Node.js | 26.13.1 | 已安装并实测 |
| Spring Boot | 4.2.0 | 已构建并启动 |
| 微信开发者工具 | 未取得精确版本 | 未安装，未执行 |

版本依据与偏离设计书的原因见 `docs/versions.md`。工具不在 PATH 时，脚本支持
`JAVA_EXE`、`MVN_CMD`、`MYSQL_CLIENT`。

## 快速启动

### 1. 准备环境变量

```powershell
Copy-Item .\deploy\env\demo.env.example .\deploy\env\demo.env
notepad .\deploy\env\demo.env
```

示例文件不含真实密码。工具不在 PATH 时，在文件中设置 `JAVA_EXE`、`MVN_CMD`、`MYSQL_CLIENT`。

### 2. 环境检查

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\check-env.ps1 -Profile demo -EnvFile .\deploy\env\demo.env
```

### 3. 数据库初始化与版本化迁移

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1 -EnvFile .\deploy\env\demo.env
```

- 只建库与建表，不 DROP 已有数据库。
- `db-migrate.ps1` 按缺失列判断 V2—V4，可重复执行。
- `schema.sql`：建库 + 14 张表；`data.sql`：演示数据（`is_demo = 1`）；`reset-demo.sql`：只删除 `is_demo = 1` 的行。

### 4. 启动后端

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-backend.ps1 -Profile demo -EnvFile .\deploy\env\demo.env
```

默认 8080，健康检查 `http://127.0.0.1:8080/api/v1/health`。PID 与日志记录在 `.run/`。

首次启动可用 `ADMIN_INIT_USERNAME` / `ADMIN_INIT_PASSWORD` 创建管理员（仅保存 BCrypt 哈希）。

### 5. 启动管理端

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode dev
# 或构建后静态预览：
powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode preview -Build
```

访问 http://localhost:5173（dev）或 http://localhost:4173（preview）。`/api` 由 Vite 代理到 8080。

### 6. 停止与演示重置

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1 -Target all
powershell -ExecutionPolicy Bypass -File .\scripts\reset-demo.ps1 -Environment demo -ConfirmReset -EnvFile .\deploy\env\demo.env
```

`stop.ps1` 只停止 `.run/` 中记录且命令行匹配的本项目进程。`reset-demo.ps1` 只删除
`is_demo = 1` 的行，输出前后影响摘要，不执行 `DROP DATABASE`。

### 7. 小程序

1. 用微信开发者工具导入 `snow-valley-miniprogram`。
2. AppID 使用测试号，项目未启用云开发。
3. 服务地址集中在 `config/env.js` 的 `ENV_CONFIG`，按 `develop / trial / release` 区分 DEV / DEMO / PROD。
4. 底部四个入口为首页、地图、智能路线、我的；P01—P12 已按冻结路径注册。
5. P01 首页、P02 园区地图、P03 项目列表、P04 项目详情、P05 路线选择、P06 路线结果、P07 路线详情、P08 客流热力、P09 个人中心、P10 收藏、P11 历史路线、P12 意见反馈均已接入真实接口；P02/P08 使用 Canvas 2D 原创示意底图与统一 1200×900 逻辑坐标，热力颜色按后端冻结分级，未知/过期/关闭为灰色，未接入 GPS。
6. 页面只通过 `services/*` 访问后端，唯一 `wx.request` 出口是 `services/request.js`（超时 10000 ms）；令牌、选择状态与本地计划由 `utils/storage.js` 管理。
7. 真机不能访问 `localhost`：同 Wi-Fi 调试改为 `http://<电脑局域网 IP>:8080/api/v1`；正式版必须使用合法 HTTPS 域名。开发者工具关闭域名校验只用于本地调试。
8. 微信开发者工具/真机启动与页面交互仍未执行，不得记为通过。

完整启动顺序、静态托管、故障恢复与未执行项见 [docs/deployment.md](docs/deployment.md)。

### 8. 部署包

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-package.ps1
```

输出 `dist\snow-valley-deploy-<时间戳>\` 与同名 zip；`MANIFEST.txt` 标明“仅本地/演示，未发布”。

## 首版能力边界

1. 地图和区域为原型示例：1200×900 示意画布与六区矩形，不是真实测绘，不支持缩放/平移。
2. 容量、步行时间、权重为演示假设，不是实测标定。
3. 客流仅支持 `MOCK`/`MANUAL`；未接入 DEVICE，`DEVICE` 写入被拒绝。
4. 路线预算只累计等待与步行，不包含体验时长与返程时长。
5. 有限候选搜索（5000 候选/60000 节点/500 ms）不保证全局最优。
6. 静态必选项目模型不保证减少总排队时间；固定集合下总等待与顺序无关。

## 端口

| 模块 | 端口 |
| --- | --- |
| 后端 | 8080 |
| 管理端开发服务器 | 5173 |
| 管理端预览 | 4173 |

## 已执行的检查

| 检查 | 结果 |
| --- | --- |
| `npm install` / `npm run build`（管理端） | 成功；Element Plus 与 ECharts 分块超过 500 kB，有体积警告 |
| JSON / JS 语法检查 | 见 `docs/progress.md` |
| 数据库脚本静态检查 | 14 张表、18 条客流、36 条排队、每区域 2 个项目、无重复主键 |
| MySQL 初始化、迁移与约束 | 已在空演示库执行，见 `docs/progress.md` 步骤 25 |
| 后端 `mvn` 编译与启动 | 已构建并启动，`/api/v1/health` 返回 `UP` |
| 部署脚本检查/启动/停止/重置 | 已执行，结果见 `docs/step25-results.json` |
| 演示交付与三次接口级演练 | 34/34 × 3，见 `docs/step26-rehearsal.md` 与 `run1..3.json` |
| 微信开发者工具/真机逐次点击 | 未执行（未安装微信开发者工具） |
| 外部服务器部署、HTTPS、正式域名 | 未执行，不得标记为已上线 |

## 约定

- 前端不持有数据库凭据；仓库不提交真实密钥与账号口令。
- 管理端统一使用 JavaScript（非 TypeScript）。
- 接口契约以 `docs/openapi.yaml` 为准。
- 演示数据仅 MOCK / MANUAL，地图与容量为演示假设。
