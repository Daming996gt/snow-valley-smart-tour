# 步骤 26 演示演练记录（同一可重置环境，三次）

- 日期：2026-12-08 19:50—19:52（Asia/Shanghai）
- 环境：Windows 10/11 + PowerShell 5.1；MySQL 8.4.13（127.0.0.1:3307）；后端 Spring Boot 4.2.0，JDK 17.0.21.1；Node.js 26.13.1
- 演练对象：`scripts/step26-rehearsal.mjs`，按 `docs/demo-script.md` 的 8 个段落实 施
- 结果文件：`docs/step26-rehearsal-run1.json`、`run2.json`、`run3.json`

## 1. 三次结果

| 轮次 | 开始时间（本地） | 耗时 | 检查项 | 通过 | 失败 | 阻断 | 结果文件 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 第 1 次 | 20:17:55 | 1 秒 | 34 | 34 | 0 | 0 | `docs/step26-rehearsal-run1.json` |
| 第 2 次 | 20:18:18 | 1 秒 | 34 | 34 | 0 | 0 | `docs/step26-rehearsal-run2.json` |
| 第 3 次 | 20:18:40 | 2 秒 | 34 | 34 | 0 | 0 | `docs/step26-rehearsal-run3.json` |

> 耗时只统计接口调用，不含人工点击与讲解；不是演示总时长。

### 每次覆盖的相同断言

1. 健康检查 `UP`；`NORMAL / MOCK / map-v1`。
2. 匿名游客会话签发令牌；首页合计 400、平均 37.5、等级 MODERATE、拥挤区域 0、热门项目 5。
3. 地图 1200×900 示意画布；六区完整；R02 热力 50/MODERATE；项目 12 条。
4. 路线输入 `R01 + [101,103,105,107] + BALANCED + 180 分钟`：2 条候选；总等待 40、总步行 19。
5. 成本分项：`α=0.4, β=0.3, γ=0.3, T/T_ref=1, D/D_ref=0.59, W/100=0.4`，复算 `0.697`，显示 `0.70`。
6. 路线保存成功；同一凭据重复保存返回 `existed=true`，不产生重复记录。
7. 管理员 `admin` 登录，角色 `ADMIN_MANAGE`；排队 103 改为 30（MOCK），游客端读到 30。
8. R06 客流 95（MOCK）：指数 95、极拥挤、生成 RED 预警。
9. 游客刷新：拥挤区域 1；平均 48.33；区域人数合计 `null`（不同快照，按设计不可用）；R06 热力 95。
10. 预警列表可查到该 RED；人工确认并发布公告后，游客首页出现公告。
11. R06 改为 30（MOCK）：指数 30、SMOOTH、不生成新预警；该 RED 转为已恢复并写入恢复时间；自动引导公告不再展示。
12. 重新规划：总等待 40→58。
13. 切换 `WEEKEND_PEAK/MOCK`：修订号 1→2；游客首页场景同步；合计 613、拥挤区域 3。
14. 历史列表含本次保存路线；详情仍为保存时 40 分钟、103 为 12 分钟、`NORMAL/MOCK`。
15. `docs/step24-functional-results.json` 为 35/35，`docs/test-report-step24.md` 存在。
16. 错误管理员口令返回 401；原令牌仍可继续操作。

## 2. 可重置环境如何准备

为不触碰基线库 `snow_valley`，演练使用一次性专用库 `snow_valley_step26`。每次演练前停止后端、删除并重建该库，再启动后端；三轮结束后删除专用库。

```powershell
# 1) 停止后端（只停止本项目启动的 java 进程）
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1 -Target backend

# 2) 重建专用演练库（仅限一次性演示库，不要对真实库执行）
& 'C:\path\to\mysql.exe' --host=127.0.0.1 --port=3307 --user=root `
  -e "DROP DATABASE IF EXISTS snow_valley_step26;"
powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1 `
  -DbHost 127.0.0.1 -Port 3307 -Database snow_valley_step26 -User root `
  -MysqlClient 'C:\path\to\mysql.exe'

# 3) 启动后端（示例；口令与 JWT 仅用于本地演练）
$env:SPRING_PROFILES_ACTIVE='demo'
$env:DB_URL='jdbc:mysql://127.0.0.1:3307/snow_valley_step26?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='root'
$env:DB_PASSWORD=''
$env:JWT_SECRET='step26-demo-only-jwt-secret-0123456789abcdef'
$env:CORS_ALLOWED_ORIGINS='http://localhost:5173,http://localhost:4173'
$env:ADMIN_INIT_USERNAME='admin'
$env:ADMIN_INIT_PASSWORD='Admin@2026'
java -jar .\snow-valley-server\target\snow-valley-server-0.1.0-SNAPSHOT.jar

# 4) 执行一轮演练
node .\scripts\step26-rehearsal.mjs --run 1

# 5) 三轮结束后清理专用库
& 'C:\path\to\mysql.exe' --host=127.0.0.1 --port=3307 --user=root `
  -e "DROP DATABASE IF EXISTS snow_valley_step26;"
```

说明：

- 上述 `DROP DATABASE` 只作用于专用演练库；`snow_valley` 基线库未删除、未改写。
- 管理端写入的记录 `is_demo = 0`，`reset-demo.ps1` 按设计会保留；因此重复演练不要依赖 `reset-demo` 回滚管理端写入，而应重建专用演示库。
- 若在共用的 `snow_valley` 上演示，演示结束后需人工清理本轮新增的 `is_demo = 0` 客流/排队/预警/公告/路线记录，或直接重建专用库。

## 3. 演练范围（必须如实说明）

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 后端接口级完整流程 | 已执行 3 次 | 游客端与管理端接口、数据写入、算法与预警链路均真实调用 |
| 管理端浏览器逐次点击 | 未在本次三次中执行 | 复用步骤 17—23、25 的浏览器检查记录；本轮未重复三次点击 |
| 小程序页面渲染逐次点击 | 未在本次三次中执行 | 复用步骤 14—23 的页面数据流记录；本机未安装微信开发者工具 |
| 微信开发者工具/真机 | 未执行 | 无开发者工具、无真机测试环境 |
| 外部部署、HTTPS、正式域名 | 未执行 | 仅本地/演示 |

**结论表述**：同一可重置环境的**接口级**演示流程连续三次无阻断（34/34 × 3）；
客户端逐次点击未执行，因此不能写成“客户端三次全部通过”。

## 4. 基线保护核对

三轮结束后核对基线库 `snow_valley`：

```text
park_info: NORMAL / MOCK / 61 / 80 / map-v1 / is_demo=1
crowd_data: 18
queue_record: 36
warning_record: 1
sys_admin: 1
数据库列表：information_schema, mysql, performance_schema, snow_valley, sys
```

专用库 `snow_valley_step26` 已删除，未残留。

## 5. 已知偏差与处理

- 第 1 次初跑时，脚本对 `/areas`（数组）与 `/crowd/areas`（对象内含 `areas`）的响应结构假设错误，导致 2 项误判；修正脚本后重新从基线执行第 1 次，最终三次结果一致。
- 最终交付核对补充“预警处置与恢复”断言后，从基线重新执行三轮；每轮 34 项全部通过，记录已覆盖恢复状态、恢复时间与公告失效。
- 只更新 R06 后，首页区域人数合计为 `null`。这是设计口径（不同快照不相加），不是失败；脚本把它写成了明确断言，现场需按 `docs/demo-script.md` 第 6 节解释。
- 演练耗时 3 秒是接口时间，不代表 5—8 分钟的人工演示时长。
