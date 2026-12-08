# 身份与鉴权说明（步骤 06）

- 日期：2026-12-07
- 依据：`docs/decisions.md` D18、`docs/openapi.yaml`、`docs/permission-matrix.csv`
- 状态：代码与文档已完成；本机无 JDK/Maven/MySQL，登录与鉴权链路**未实际运行**

---

## 1. 身份类型

| 身份 | 令牌 `typ` | 角色 `role` | 来源 |
| --- | --- | --- | --- |
| 匿名游客 | `GUEST` | `GUEST` | `POST /guest/session` 创建或恢复 |
| 管理员 | `ADMIN` | `ADMIN` 或 `ADMIN_MANAGE` | `POST /admin/login` 登录 |
| 公开访问 | 无 | 无 | 首页、地图、项目、客流、推荐等只读接口 |

- 游客身份只用于演示，`sys_user.is_anonymous = 1`、`openid = NULL`，不代表微信登录。
- 管理员角色以数据库 `sys_admin.role` 为准；令牌内的 `role` 仅作声明，每次请求都回查数据库。
- 管理员 `status = 0` 或 `deleted = 1` 时，即使令牌未过期也拒绝访问。

---

## 2. JWT 约定

### 2.1 算法与结构

- 算法：仅 `HS256`；请求头必须为 `{"alg":"HS256","typ":"JWT"}`。
- 密钥：环境变量 `JWT_SECRET`，长度至少 32 个字符；缺失或过短时应用启动失败。
- 载荷字段：

| 字段 | 含义 |
| --- | --- |
| `typ` | `GUEST` / `ADMIN` |
| `sub` | 身份主键，BIGINT 以字符串写入 |
| `role` | `GUEST` / `ADMIN` / `ADMIN_MANAGE` |
| `iat` | 签发时间，epoch 秒 |
| `exp` | 过期时间，epoch 秒 |

- 默认有效期：管理员 `28800` 秒，游客 `7200` 秒，可通过配置覆盖。
- 校验内容：分段格式、固定请求头、HMAC 签名（常量时间比较）、载荷完整性、类型与角色枚举、`sub` 为正整数、`iat` 不在未来、`exp` 未过期。
- 不支持 `none`、其他算法或外部签发的令牌；不信任载荷中的角色用于授权。

### 2.2 过期处理

- 令牌过期、签名无效、格式错误、类型或角色声明非法：HTTP 401、业务码 `401`。
- 游客可在 `POST /guest/session` 携带仍有效的游客令牌恢复同一身份；令牌失效时创建新游客，不复用他人身份。
- 管理员令牌过期后需重新登录，不提供刷新令牌。

---

## 3. 接口与状态码

| 场景 | HTTP | 业务码 |
| --- | --- | --- |
| 登录成功 / 受保护接口正常 | 200 | 200 |
| 未携带令牌、令牌无效或过期、账号停用 | 401 | 401 |
| 身份类型不匹配（游客令牌访问管理端，或管理员令牌访问游客接口） | 403 | 403 |
| 管理员角色不足（`ADMIN` 访问 `/admin/admins/**`） | 403 | 403 |
| 参数校验失败 | 400 | 400 |
| 资源不存在 | 404 | 404 |
| 服务端异常 | 500 | 500 |

统一响应仍为 `{ code, message, data, timestamp }`，401/403 同样不返回堆栈。

---

## 4. 路径策略

拦截器只作用于 `/api/v1/**`，按以下顺序匹配：

| 类别 | 路径 | 要求 |
| --- | --- | --- |
| 公开 | `/health` | 无令牌 |
| 公开 | `/home/**`、`/park/**`、`/areas/**`、`/attractions/**`、`/crowd/**` | 无令牌 |
| 公开 | `POST /routes/recommend` | 无令牌，只读计算 |
| 公开 | `POST /guest/session`、`POST /admin/login` | 无令牌 |
| 游客 | `/users/me`、`/favorites/**`、`/feedback` | `GUEST` |
| 游客 | `POST /routes/save`、`GET /routes/history`、`GET /routes/{id}` | `GUEST` |
| 管理员 | `/admin/**`（除登录） | `ADMIN` 或 `ADMIN_MANAGE` |
| 管理员管理 | `/admin/admins/**` | 仅 `ADMIN_MANAGE` |
| 默认 | 其他 `/api/v1/**` 路径 | 至少需要 `GUEST`，避免新增接口被意外公开 |

公开接口即使携带无效令牌也不阻断；受保护接口才会解析并校验令牌。

---

## 5. 游客身份规则

1. `POST /guest/session` 由后端生成新 `sys_user` 行，`openid` 固定 `NULL`，`is_anonymous = 1`，`is_demo = 1`。
2. 请求体只接受可选 `nickname`（≤ 64 字符）；不读取、不信任 `userId`、`openid`、`role`。
3. 每个浏览器/小程序实例创建独立游客，不使用共享固定账号；不同游客的 `sys_user.id` 不同。
4. 后续收藏、路线、反馈和 `/users/me` 一律从令牌 `sub` 解析当前用户，查询必须带当前用户 ID 条件。
5. 演示游客不会被当作真实微信用户：数据库 `openid` 为空，令牌类型为 `GUEST`，管理端接口直接拒绝。
6. 客户端需持久化游客令牌；再次调用 `/guest/session` 时携带 `Authorization: Bearer <token>` 才会恢复原身份，否则会创建新游客。

---

## 6. 管理员登录与审计

- `POST /admin/login` 使用 `BCryptPasswordEncoder.matches` 校验 `sys_admin.password_hash`。
- 用户名不存在或密码错误统一返回“用户名或密码错误”，不区分具体原因。
- 账号停用返回 401“账号已停用，请联系管理员”。
- 登录成功与已知账号的登录失败写入 `operation_log`：`operation = LOGIN`、`target_type = ADMIN`、`result = SUCCESS/FAILURE`、`ip`。
- 未知用户名的失败不写数据库（`operation_log.admin_id` 为非空外键），仅写应用日志。
- 日志与响应不包含密码、密码哈希或完整 JWT；访问日志只记录路径、状态、耗时与业务码。

---

## 7. 配置项

| 配置 | 环境变量 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `snowvalley.jwt.secret` | `JWT_SECRET` | 无 | 至少 32 字符，缺失则启动失败 |
| `snowvalley.jwt.expiration-seconds` | — | 28800 | 管理员令牌秒数 |
| `snowvalley.jwt.guest-expiration-seconds` | — | 7200 | 游客令牌秒数 |
| `snowvalley.cors.allowed-origins` | `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | 管理端来源，禁止 `*` |

PowerShell 示例：

```powershell
$env:JWT_SECRET = "<至少32字符的本地密钥>"
$env:DB_USERNAME = "snow_valley"
$env:DB_PASSWORD = "<本地数据库密码>"
$env:ADMIN_INIT_USERNAME = "admin"
$env:ADMIN_INIT_PASSWORD = "<本地管理员密码>"
mvn spring-boot:run
```

---

## 8. 验证命令（未执行）

本机 `java`、`mvn`、`mysql` 均未安装，以下命令尚未运行，结果不能写成“通过”。

```powershell
# 1. 游客会话：记录返回的 guestId 与 token
curl.exe -i -X POST http://localhost:8080/api/v1/guest/session `
  -H "Content-Type: application/json" -d "{\"nickname\":\"游客A\"}"

# 2. 当前游客信息：带游客令牌
curl.exe -i http://localhost:8080/api/v1/users/me -H "Authorization: Bearer <guestToken>"

# 3. 未登录访问受保护接口：预期 401
curl.exe -i http://localhost:8080/api/v1/users/me

# 4. 管理员登录：需先由环境变量初始化账号
curl.exe -i -X POST http://localhost:8080/api/v1/admin/login `
  -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"<密码>\"}"

# 5. 游客令牌访问管理端：预期 403
curl.exe -i http://localhost:8080/api/v1/admin/dashboard -H "Authorization: Bearer <guestToken>"

# 6. 管理员令牌访问游客接口：预期 403
curl.exe -i http://localhost:8080/api/v1/users/me -H "Authorization: Bearer <adminToken>"

# 7. 伪造签名 / 修改算法：预期 401
curl.exe -i http://localhost:8080/api/v1/users/me -H "Authorization: Bearer <篡改后的令牌>"

# 8. 数据隔离（步骤 07 收藏/路线接口就绪后）
# 用游客 A、B 各自收藏后，分别查询列表，只应看到自己的记录；B 读取 A 的收藏/路线应返回 403 或 404。
```

停用账号与角色变化验证：

1. 将 `sys_admin.status` 改为 `0`，用原令牌访问 `/admin/dashboard`，应返回 401。
2. 将 `sys_admin.role` 从 `ADMIN_MANAGE` 改为 `ADMIN`，用原令牌访问 `/admin/admins`，应返回 403。
3. 将角色改回 `ADMIN_MANAGE`，原令牌应立即恢复访问。

---

## 9. 本步未执行

- 后端编译、启动、管理员登录、游客会话与 `/users/me` 实际请求。
- 401/403、过期令牌、篡改签名、停用账号、角色变化、两个游客数据隔离的实测。
- `operation_log` 实际写入与 `X-Request-Id` 关联日志的检查。
- MySQL 表结构与 Mapper SQL 的运行时校验。
