# 雪谷智游 部署、运行与恢复手册（步骤 25）

> 状态：本文件描述**本地与演示环境**的可重复部署。当前没有发布到任何外部服务，
> 没有配置 HTTPS 证书、正式域名、生产数据库或微信真机，因此不得标记为“已上线”。

## 1. 适用范围与依据

- 设计依据：1.7 环境与版本基线、4.8 配置与环境、4.9 定时任务与数据初始化、9.4 可用性与降级、12.1 部署与运行。
- 适用：Windows 10/11 + Windows PowerShell 5.1；单机 MySQL；本机或局域网演示。
- 不适用：公网发布、容器编排、云数据库、微信正式版审核。这些项目见第 12 节“未执行项”。

## 2. 实际锁定版本

| 组件 | 锁定版本 | 说明 |
| --- | --- | --- |
| JDK | Temurin 17.0.21.1 | 设计书要求 17，已实测 |
| Maven | 3.9.9 | 构建后端 |
| Spring Boot | 4.2.0 | 偏离设计书 3.2.x，原因见 `docs/versions.md` |
| MyBatis-Plus | 3.5.18（Boot 4 starter） | 与 Boot 4 匹配 |
| MySQL | 8.4.13 LTS（服务端与客户端） | 偏离设计书 8.0.x，8.0 已停止生命周期 |
| Node.js | 26.13.1 | 满足 Vite 8.4.1 engines |
| Vite / Vue / Element Plus | 8.4.1 / 3.5.47 / 2.14.9 | 管理端构建 |
| 微信开发者工具 | 未验证 | 未安装，未执行 |

## 3. 部署包

构建命令：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-package.ps1
```

输出：

```
dist\deploy\snow-valley-deploy-<yyyyMMdd-HHmmss>\
├── server\snow-valley-server.jar
├── admin\                          # 管理端静态构建产物
├── miniprogram\                    # 小程序源码（导入微信开发者工具）
├── db\schema.sql
├── db\data.sql
├── db\reset-demo.sql
├── db\migration\V1..V4
├── scripts\                        # 检查、初始化、启动、停止、重置、验证
├── env\demo.env.example
├── env\prod.env.example
├── docs\                           # 部署、版本、数据字典、鉴权
├── README.md
└── MANIFEST.txt                    # 构建时间、版本、文件清单、未部署声明
```

`dist\snow-valley-deploy-<时间戳>.zip` 为同名压缩包。部署包只是本地产物，不包含真实密码。

## 4. 环境变量

复制示例并填写本机值，不要提交真实口令：

```powershell
Copy-Item .\deploy\env\demo.env.example .\deploy\env\demo.env
notepad .\deploy\env\demo.env
```

关键变量：

| 变量 | 用途 | 约束 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` / `demo` / `prod` | 生产必须是 `prod` |
| `DB_URL` | JDBC 地址 | 只给后端；不要写进管理端或小程序 |
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号 | 生产使用最小权限账号；示例不含真实密码 |
| `JWT_SECRET` | 令牌签名 | 至少 32 个字符；泄露后需轮换 |
| `CORS_ALLOWED_ORIGINS` | 管理端来源 | 逗号分隔；禁止 `*`；生产禁止 localhost |
| `ADMIN_INIT_USERNAME` / `ADMIN_INIT_PASSWORD` | 首次启动创建管理员 | 两者同时设置；账号已存在则跳过 |
| `DEMO_SCENARIO` / `DEMO_DATA_SOURCE` | 演示场景覆盖 | 仅演示使用 |
| `JAVA_EXE` / `MVN_CMD` / `MYSQL_CLIENT` | 脚本查找工具 | 工具不在 PATH 时设置 |

`.run/` 保存 PID、日志与启动器临时文件（启动成功或失败后启动器即删除，但仍可能短暂包含环境变量）。
该目录已被 `.gitignore` 忽略，不要提交、打包或共享；生产环境应限制目录权限。

## 5. 从空环境启动（推荐顺序）

以下命令均在仓库根目录 `d:\bx`（或部署包根目录）执行。

### 5.1 环境检查

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\check-env.ps1 -Profile demo -EnvFile .\deploy\env\demo.env
```

检查 JDK 17、Maven、Node、npm、MySQL 客户端、MySQL 服务端版本，`DB_URL`、`JWT_SECRET`、CORS、管理员初始化变量，以及 8080/5173 端口占用。缺失项以 `[FAIL]` 输出并返回非零退出码。

工具不在 PATH 时，可在 `demo.env` 中补充：

```
JAVA_EXE=C:\path\to\jdk-17\bin\java.exe
MVN_CMD=C:\path\to\maven\bin\mvn.cmd
MYSQL_CLIENT=C:\path\to\mysql-8.4\bin\mysql.exe
```

### 5.2 初始化数据库与版本化迁移

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1 -EnvFile .\deploy\env\demo.env
```

- 只执行 `CREATE DATABASE IF NOT EXISTS`，不会 DROP 已有库。
- 应用 `schema.sql`（14 张业务表，已包含 V2—V4 列）。
- 调用 `db-migrate.ps1`：按 `information_schema` 判断 V2—V4 是否缺失，缺失才执行，可重复运行。
- 应用 `data.sql`：固定主键 + `ON DUPLICATE KEY UPDATE`，演示行 `is_demo = 1`。

已有库升级：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\db-migrate.ps1 -EnvFile .\deploy\env\demo.env
```

### 5.3 启动后端

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-backend.ps1 -Profile demo -EnvFile .\deploy\env\demo.env
```

行为：

1. 校验 `DB_URL`、`DB_USERNAME`、`JWT_SECRET`、`CORS_ALLOWED_ORIGINS`；缺失时退出码 2，不启动进程。
2. 检查端口 8080 是否被占用；被占用时拒绝启动并打印占用 PID。
3. 用 MySQL 客户端执行 `SELECT 1`；失败时退出码 2。
4. jar 不存在时执行 `mvn -DskipTests package`。
5. 启动 `java -jar`，PID 写入 `.run\backend.json`，日志写入 `.run\logs\backend.*.log`。
6. 轮询 `http://127.0.0.1:8080/api/v1/health`，成功后打印 PID 与健康地址。

### 5.4 启动管理端

开发模式（Vite 代理 `/api` 到 8080）：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode dev
```

静态预览（先构建 `dist/`，仍通过 `/api` 代理访问后端）：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode preview -Build
```

访问 `http://localhost:5173/`（dev）或 `http://localhost:4173/`（preview）。
管理员账号由 `ADMIN_INIT_*` 首次启动创建，或使用已有演示账号；文档不记录口令。

静态托管示例（Nginx，正式环境才需要）：

```nginx
server {
    listen 443 ssl;
    server_name admin.example.com;
    root /srv/snow-valley/admin;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }
    location /api/ {
        proxy_pass http://127.0.0.1:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

### 5.5 小程序导入

1. 微信开发者工具导入 `snow-valley-miniprogram`。
2. 使用测试 AppID；项目未启用云开发。
3. 请求地址集中在 `config/env.js` 的 `ENV_CONFIG`。
4. 开发者工具“详情 → 本地设置 → 不校验合法域名”只用于本地调试；正式版必须在微信公众平台配置合法 HTTPS 请求域名。

### 5.6 启动后验证

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify-deployment.ps1 -Mode all `
  -BaseUrl http://127.0.0.1:8080/api/v1 -BackendPort 8080 -Profile demo `
  -AdminUser <管理员账号> -AdminPassword <管理员口令> -EnvFile .\deploy\env\demo.env `
  -StartBackend -StopBackend
```

- `-StartBackend`：后端未启动时先按脚本启动，便于从空环境一次跑完。
- `-StopBackend`：验证结束后停止本次记录的后端进程。
- `-SkipRestore`：保留重启验证后的场景/阈值/地图变更，默认会执行一次演示重置恢复基线。

结果写入 `docs/step25-results.json`（或 `-ResultFile` 指定路径），包括通过数、失败数、环境、检查证据与未执行项。

## 6. 启动顺序与端口

| 顺序 | 组件 | 端口 | 检查 |
| --- | --- | --- | --- |
| 1 | MySQL | 3306/3307（按本机） | `check-env.ps1` 执行 `SELECT VERSION()` |
| 2 | 后端 | 8080 | `/api/v1/health` 返回 `status=UP` |
| 3 | 管理端 | 5173（dev）/4173（preview） | 页面可打开，`/api` 代理可用 |
| 4 | 小程序 | — | 开发者工具或真机（未执行） |

数据库只允许后端访问：MySQL 绑定 `127.0.0.1` 或内网地址，不向公网开放 3306；管理端与小程序只访问后端 `/api/v1`。

## 7. 停止

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1 -Target all
```

- 只读取 `.run\backend.json`、`.run\admin.json` 记录的 PID。
- 停止前核对命令行：后端必须包含 `java` 与 `snow-valley-server`；管理端必须包含 `snow-valley-admin` 与 `vite`。
- 不按进程名批量结束 Java/Node；命令行不匹配时拒绝停止。
- 停止后删除状态文件，并检查端口释放。

## 8. 配置缺失与启动失败

已验证的保护：

1. `start-backend.ps1` 在启动前校验环境变量，缺失时逐项输出并以退出码 2 结束，不启动进程。
2. 直接运行 jar 且 `DB_URL` 为空时，Hikari 报
   `Failed to determine suitable jdbc url`，应用拒绝启动。
3. 直接运行 jar 且 `JWT_SECRET` 缺失或过短时，`JwtService` 构造失败并抛出
   `JWT_SECRET 未配置或长度不足 32 个字符`，应用拒绝启动。
4. `prod` 配置下 `StartupConfigValidator` 还会在上下文初始化时检查数据库、JWT 与 CORS；
   任一项缺失则拒绝启动并列出缺失项。

常见原因：`DB_URL` 为空、MySQL 未启动、账号密码错误、`JWT_SECRET` 过短、`CORS_ALLOWED_ORIGINS=*`、8080 被占用。日志在 `.run\logs\backend.err.log` 与 `backend.out.log`；PowerShell 5 控制台查看中文日志时如出现乱码，用 UTF-8 方式打开日志文件。

## 9. 重启后的配置保留

场景、阈值、地图配置保存在 MySQL `park_info`，不保存在进程内存，也不依赖前端本地存储。验证方法：

1. 管理端登录后修改场景（如 `WEEKEND_PEAK`）、阈值（如 `62/81`）、地图坐标并保存。
2. `stop.ps1 -Target backend`。
3. `start-backend.ps1` 重新启动。
4. 再次读取 `/admin/scenario`、`/admin/settings/thresholds`、`/admin/map-config`，值与重启前一致；地图版本按保存次数递增。

注意：演示重置会把上述配置恢复为演示基线 `NORMAL / MOCK / 61 / 80 / map-v1`，这是重置的预期行为，不是“配置丢失”。

## 10. 演示重置（限定范围）

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\reset-demo.ps1 -Environment demo -ConfirmReset -EnvFile .\deploy\env\demo.env
```

保护与范围：

- 必须显式传 `-Environment demo` 与 `-ConfirmReset`。
- 默认只允许 `localhost/127.0.0.1`；远程演示库需额外 `-AllowRemoteHost`。
- 要求 `park_info.is_demo = 1`，否则拒绝执行；没有 `is_demo = 1` 数据时拒绝执行。
- 删除 `is_demo = 1` 的瞬时业务行（客流、排队、路线明细、路线、收藏、预警、公告、反馈），然后执行 `data.sql`。
- 区域、项目、游客是种子目录：不删除，由 `data.sql` 按固定主键 `ON DUPLICATE KEY UPDATE` 恢复字段。
  原因是真实业务行（`is_demo = 0`）可能通过外键引用这些种子行，删除会触发 `FK RESTRICT`。
- 不执行 `DROP DATABASE`；不删除 `sys_admin`、`operation_log` 与任何 `is_demo = 0` 的行。
- 执行前后按表输出 `total / demo / real` 行数；若任一表 `real` 行数变化，返回失败并提示恢复。
- 重置后配置为 `NORMAL / MOCK / 61 / 80 / map-v1`。

限制：

1. 演示种子使用固定主键（区域 1—6、项目 101—112、游客 1001 等）。混合库中不要复用这些主键。
2. 运行时新建的预警/公告如果未带 `is_demo = 1`，会被视为真实数据并保留；这是“保留其他数据”的预期结果。
3. 管理员额外新增的 `is_demo = 1` 目录行不会被强制删除，避免误删被真实数据引用的行。
4. 重置应只在专用演示库执行；生产库不得使用本脚本。

## 11. 故障定位与恢复

| 现象 | 定位 | 恢复 |
| --- | --- | --- |
| `check-env` 报工具缺失 | 未设置 `JAVA_EXE`/`MVN_CMD`/`MYSQL_CLIENT` | 在 env 文件补充绝对路径 |
| 后端启动即退出 | `.run\logs\backend.err.log` 中数据库/ JWT / 端口错误 | 修正 env；`stop.ps1` 清理记录后重试 |
| 端口被占用 | `Get-NetTCPConnection -LocalPort 8080` | 用 `stop.ps1` 停止本项目记录进程，或改端口 |
| 管理端空白/一直加载 | 后端是否可达、Vite 代理目标 | 启动后端；开发模式确认代理到 8080 |
| 登录 401/403 | 账号状态、角色、令牌版本、`JWT_SECRET` 是否变化 | 重新登录；检查 `docs/auth.md` |
| 演示数据被改乱 | 当前场景/阈值/手工录入 | `reset-demo.ps1` 恢复演示基线 |
| 重置被拒绝 | `park_info.is_demo != 1` 或主机非本机 | 确认目标不是真实库；远程演示库显式加 `-AllowRemoteHost` |
| 数据库损坏 | MySQL 日志/备份 | 从 `mysqldump` 备份恢复；重置脚本不是备份工具 |

生产恢复建议：上线前执行 `mysqldump --single-transaction` 备份；恢复前停止后端；恢复后重新执行 `db-migrate.ps1` 并核对 `schema.sql` 版本。

## 12. 后端不可达降级

预期行为（设计 9.4）：

- 管理端不白屏，显示网络异常提示；登录/列表请求失败后可重试。
- 小程序首页、地图等页面显示错误态与重试按钮；地图保留基础布局，热力层失败时隐藏并提示。
- 算法超时返回最近邻兜底方案并标注“简化方案”。

本步骤已在管理端浏览器实际验证：停止后端后登录页显示“服务暂时不可用，请稍后重试”，
账号/密码输入框与登录按钮仍可见，可重试，未白屏。小程序开发者工具与真机未执行，见第 14 节。

## 13. 真机请求地址与 HTTPS

- `localhost` 只指向手机自己：手机无法访问电脑的 `http://localhost:8080`。
- 同一局域网真机调试：把 `config/env.js` 的 DEV `baseUrl` 改为 `http://<电脑局域网 IP>:8080/api/v1`，手机与电脑同一 Wi-Fi，并在 Windows 防火墙放行 8080。
- 正式演示/生产：使用已备案的合法域名与 HTTPS，例如 `https://demo-api.example.com/api/v1`；在微信公众平台配置 request 合法域名。
- 开发者工具关闭域名校验只适用于本地开发调试，不能作为正式环境配置。
- 后端 CORS 只放行管理端来源；小程序 `wx.request` 不依赖浏览器 CORS，但仍受微信域名白名单约束。
- 数据库只开放给后端，不向前端或公网暴露 3306。

## 14. 未执行项（不得标为已上线）

| 项 | 状态 | 原因 |
| --- | --- | --- |
| 外部服务器/云平台部署 | 未执行 | 本步骤仅本地/演示 |
| HTTPS 证书与正式域名 | 未执行 | 无证书与备案域名 |
| 微信开发者工具与真机运行 | 未执行 | 未安装开发者工具 |
| 生产 MySQL 实例与备份策略 | 未执行 | 本机仅有测试实例 |
| 反向代理/负载均衡 | 未执行 | 单机演示 |
| 监控与告警接入 | 未执行 | 未配置 |

以上项目在完成前，项目状态只能描述为“本地/演示可运行”，不能描述为“已部署上线”。
