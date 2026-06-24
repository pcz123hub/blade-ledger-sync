# 数据同步中台 (springboot_exam)

Spring Boot 2.6.4 + Java 17 数据同步中台，通过 WebClient 远程调用 BladeX 框架的认证与业务 API，实现用户和区划数据的定时同步、本地持久化、Excel 备份，并提供实时查询和报表导出功能。

---

## 技术栈

| 类别 | 技术 | 版本 | 用途 |
|------|------|------|------|
| 语言 | Java | 17 | 开发语言 |
| 框架 | Spring Boot | 2.6.4 | 应用基础框架 |
| 框架 | Spring WebFlux | 5.3.16 | WebClient 异步 HTTP 客户端（远程调用 BladeX） |
| ORM | MyBatis-Plus | 3.5.1 | 数据库操作，Lambda 式查询、自动填充 |
| ORM | MyBatis Spring Boot | 3.0.0 | MyBatis 与 Spring Boot 集成 |
| 连接池 | Druid | 1.2.3 | 数据库连接池 |
| 分页 | PageHelper | 1.4.6 | MyBatis 分页插件 |
| 数据库 | MySQL | 8.0 | 数据存储（驱动 8.0.33） |
| 缓存 | Redis / Spring Data Redis | - | Token 缓存（存取 token + refresh_token） |
| 对象存储 | MinIO | 8.4.0 | Excel 文件持久化存储 |
| Excel | EasyExcel | 3.3.4 | 生成区划/用户台账 Excel 文件 |
| Word | Apache POI (ooxml) | 5.2.6 | 生成台账统计报告 .docx 文件（EasyExcel 传递依赖） |
| JSON | Jackson | 2.13.x | JSON 解析 BladeX 响应（Spring Boot 内置） |
| HTTP | OkHttp | 4.12.0 | MinIO SDK 底层 HTTP 客户端 |
| 工具 | Lombok | 1.18.32 | @Data / @Slf4j / @RequiredArgsConstructor 简化代码 |
| 工具 | Reactor Netty | - | WebClient 底层异步网络库，连接池管理 |
| 构建 | Maven | - | 项目构建和依赖管理 |
| 网络 | Netty | - | Reactor Netty 底层 NIO 框架，支持连接池 + 超时控制 |

**依赖关系说明**：
- EasyExcel 内部依赖 Apache POI，因此 `poi-ooxml` 无需在 pom.xml 中显式声明
- MinIO SDK 需要 OkHttp 4.x，但 Spring Boot BOM 锁定的是 OkHttp 3.x，故 pom.xml 中显式覆盖版本为 `4.12.0`
- WebClient 来自 `spring-boot-starter-webflux`，底层使用 Reactor Netty 事件驱动

---

## 接口执行流程详解

### 1. `GET /login` — 登录并缓存 Token

**用途**：获取 BladeX 平台访问令牌，并将 token 存入 Redis 供后续接口使用。

**完整调用链**：

```
客户端 GET /login
  → AuthController.login()
    → bladeAuthService.getToken("000000", "admin", password)
      → BladeAuthServiceImpl.getToken()
        → bladeAuthWebClient.post()
          → 请求: POST {base-url}/blade-auth/token?grantType=password&tenantId=000000&username=admin&password=...
          → 请求头: Authorization: Basic {Base64(saber:saber_secret)}   ← WebClientConfig 内置
          → 响应体: { "code": 200, "success": true, "data": { "access_token": "...", "refresh_token": "...", "expires_in": 3600, ... }, "msg": "success" }
        ← RAuthInfo 反序列化
        ← 校验 success 字段，失败抛异常
      ← Mono<AuthInfo>
    → tokenCacheService.cacheToken(authInfo)
      → TokenCacheServiceImpl.cacheToken()
        → Redis SET blade:token:access {accessToken} EX 3600
        → Redis SET blade:token:refresh {refreshToken} EX 3600+86400
    ← 返回 AuthInfo JSON 给客户端
```

**关键细节**：
- 管理员的加密密码从 `blade.admin.password` 配置读取（`application.yml`）
- Basic Auth 凭据 `saber:saber_secret` 由 `WebClientConfig.bladeAuthWebClient()` 内置于每个请求头
- access_token 的 TTL 与 `expires_in` 一致（默认 1 小时），refresh_token 多保留 1 天
- BladeX 返回的数据外层有 `RAuthInfo` 包装，代码自动解包取出内层 `data`

---

### 2. `GET /user-info` — 查询当前用户信息

**用途**：查询已登录用户的信息。依赖 Redis 中的有效 token。

**前置条件**：必须先调用 `/login` 完成登录和缓存。

**完整调用链**：

```
客户端 GET /user-info
  → UserController.getUserInfo()
    → tokenCacheService.getAccessToken()
      → Redis GET blade:token:access
    ← 若返回 null → 直接返回 500 "请先调用 /login 获取 token"
    → bladeApiService.getUserInfo(token)
      → BladeApiServiceImpl.getUserInfo(token)
        → get(token, "/blade-user/info")
          → bladeApiWebClient.get()
            → 请求: GET {base-url}/blade-user/info
            → 请求头: blade-auth: bearer {accessToken}
          ← 响应体: String (BladeX 返回的原始 JSON)
```

**关键细节**：
- 不同于认证接口，业务 API 调用没有 Basic Auth，改用 `blade-auth: bearer {token}` 自定义请求头
- `BladeApiServiceImpl` 使用了另一个 `WebClient` Bean（`bladeApiWebClient`），不带 Basic Auth 拦截器

---

### 3. `GET /region/list` — 分页查询区划列表

**用途**：从 BladeX 查询行政区划数据，支持按编号、名称、层级过滤。

**前置条件**：必须先调用 `/login`。

**完整调用链**：

```
客户端 GET /region/list?code=&name=&level=&current=1&size=10
  → RegionController.getRegionList()
    → tokenCacheService.getAccessToken()
      → Redis GET blade:token:access
    ← 若返回 null → 直接返回 500 错误
    → 构建 RegionQueryDTO (code, name, level, current, size)
    → bladeApiService.getRegionList(token, query)
      → BladeApiServiceImpl.getRegionList()
        → bladeApiWebClient.get()
          → 请求: GET {base-url}/blade-system/region/list?code=...&name=...&level=...&current=1&size=10
          → 请求头: blade-auth: bearer {accessToken}
        ← 响应体: String (BladeX 分页 JSON，含 records + total)
```

---

### 4. `GET /region/list-test` — 调试：用自定义 Token 查区划

**用途**：绕过 Redis 缓存，直接使用请求头中的 Authorization 调用区划接口，用于调试。

**完整调用链**：

```
客户端 GET /region/list-test
  请求头: Authorization: Bearer {token}
  查询参数: current=1&size=10
  → RegionController.getRegionListTest()
    → 提取请求头，去掉 "Bearer " 前缀
    → 构建 RegionQueryDTO (仅 current, size)
    → bladeApiService.getRegionList(token, query)
      → 同 /region/list 的 BladeApiServiceImpl.getRegionList 逻辑
```

**与 `/region/list` 的区别**：

| | /region/list | /region/list-test |
|---|---|---|
| Token 来源 | Redis 缓存 | 请求头 Authorization |
| 查询过滤 | 支持 code/name/level | 无过滤 |
| 用途 | 正常业务调用 | 调试/验证 token |

---

### 5. `GET /debug-token` — 调试查看 Token 状态

**用途**：查看 Redis 中缓存的 token 是否存在及其长度/前 50 位，不涉及远程调用。

**完整调用链**：

```
客户端 GET /debug-token
  → AuthController.debugToken()
    → tokenCacheService.getAccessToken()
      → Redis GET blade:token:access
    ← 若不存在 → 返回 "token 不存在"
    ← 若存在 → 返回 "token 存在，长度=xxx，前50位=xxx"
```

---

### 6. `GET /report/export` — 导出台账统计报告

**用途**：生成指定日期的用户台账同步统计 Word 文档（.docx）并下载。

**请求示例**：`GET /report/export?date=2026-06-22`

**完整调用链**：

```
客户端 GET /report/export?date=2026-06-22
  → ReportController.exportReport()
    → reportService.generateUserReport(date)
      → ReportServiceImpl.generateUserReport()
        → syncLogService.getByDateAndType("2026-06-22", "user")
          → SyncLogServiceImpl.getByDateAndType()
            → MyBatis-Plus 查询 sync_log 表:
              SELECT * FROM sync_log
              WHERE sync_date = '2026-06-22' AND data_type = 'user'
              ORDER BY id DESC LIMIT 1
        ← SyncLog 实体或 null
        → Apache POI 生成 Word 文档:
          ├── 标题: "2026年6月22日 台账统计报告"
          ├── 正文: "新增账户：xxx个"
          └── 正文: "已删除账户：xxx个"
      ← byte[]
    → 构建响应头 Content-Disposition: attachment; filename="台账统计报告_20260622.docx"
    ← 返回 byte[] 流下载
```

---

## 定时任务执行流程

两个定时任务都是在启动时（`@PostConstruct`）立即执行一次，然后每天凌晨 03:00（`@Scheduled(cron = "0 0 3 * * ?")`）自动执行。

### 用户台账同步 (UserSyncTask)

```
@PostConstruct（启动时）
@Scheduled(cron = "0 0 3 * * ?")（每日 03:00）
  → executeSync()
    ├─ 记录同步前本地用户数 (prevTotal)
    ├─ getOrLoginToken()                           ← 基类方法
    │   ├─ Redis GET blade:token:access
    │   ├─ 无 token → bladeAuthService.getTokenBlock() 登录获取
    │   └─ 获取成功 → 缓存到 Redis
    │
    ├─ syncUsers(token)                            ← 分页拉取
    │   └─ 循环 (每页 500 条)：
    │       ├─ GET {base-url}/blade-user/user-list?current=N&size=500
    │       ├─ JSON 解析 → 转为 UserLedger 实体
    │       ├─ saveOrUpdateByUserId() → 按 user_id 唯一键插入/更新
    │       └─ 已拉取全量 → 退出循环
    │
    ├─ generateExcel()                             ← 从本地 user_ledger 表导出全部数据
    │   └─ EasyExcel 写入 ByteArrayOutputStream → byte[]
    │
    ├─ uploadToMinio(excelBytes, "user_ledger_20260622.xlsx")  ← 基类方法
    │   ├─ 检查 MinIO bucket 是否存在（不存在则创建）
    │   └─ 上传文件
    │
    └─ finally:
        └─ 记录 SyncLog 到 sync_log 表：
            (sync_date, data_type='user', prev_total, new_count, deleted_count,
             after_total, remote_total, duration)
```

### 区划数据同步 (RegionSyncTask)

```
@PostConstruct（启动时）
@Scheduled(cron = "0 0 3 * * ?")（每日 03:00）
  → executeSync()
    ├─ getOrLoginToken()                           ← 基类方法（同用户任务）
    │
    ├─ syncRegions(token)
    │   └─ 循环 (每页 500 条)：
    │       ├─ GET {base-url}/blade-system/region/list?current=N&size=500
    │       ├─ JSON 解析 → 转为 RegionLedger 实体
    │       ├─ saveOrUpdateByCode() → 按 code 主键插入/更新
    │       └─ 已拉取全量 → 退出循环
    │
    ├─ generateExcel()                             ← 从本地 region_ledger 表导出
    │   └─ EasyExcel 写入 → byte[]
    │
    └─ uploadToMinio(excelBytes, "region_ledger_20260622.xlsx")  ← 基类方法
```

**两个任务的差异**：

| | UserSyncTask | RegionSyncTask |
|---|---|---|
| API 路径 | `/blade-user/user-list` | `/blade-system/region/list` |
| 本地表 | `user_ledger`（唯一键 `user_id`） | `region_ledger`（主键 `code`） |
| 同步日志 | 记录到 `sync_log` 表 | 无日志记录 |

---

## 数据流总览

```
┌──────────┐    ┌──────────────┐    ┌──────────────────┐    ┌─────────────┐
│ 客户端    │───▶│ Controller   │───▶│ Service (WebClient) │───▶│ BladeX 服务 │
│ HTTP 请求 │    │              │    │                  │    │ (:9999)     │
└──────────┘    └──────────────┘    └──────────────────┘    └─────────────┘
                      │                      │                      │
                      ▼                      ▼                      │
               ┌──────────────┐    ┌──────────────────┐              │
               │ TokenCache   │    │ Redis             │              │
               │ Service      │───▶│ (token 缓存)      │              │
               └──────────────┘    └──────────────────┘              │
                                                     ┌──────────────┘
                                                     ▼
                                          ┌─────────────────────┐
                                          │ Scheduled Tasks      │
                                          │ (UserSyncTask,       │
                                          │  RegionSyncTask)     │
                                          └─────────────────────┘
                                                   │
                                    ┌──────────────┼──────────────┐
                                    ▼              ▼              ▼
                            ┌────────────┐ ┌────────────┐ ┌────────────┐
                            │ MySQL      │ │ EasyExcel  │ │ MinIO      │
                            │ (ledger表)  │ │ → Excel    │ │ (文件存储)  │
                            └────────────┘ └────────────┘ └────────────┘
```

## 数据库表结构

| 表名 | 主键 | 用途 |
|------|------|------|
| `user_ledger` | `id` (自增)，唯一键 `user_id` | 从 BladeX 同步的用户台账 |
| `region_ledger` | `code` (区划编号) | 从 BladeX 同步的区划数据 |
| `sync_log` | `id` (自增)，索引 `(sync_date, data_type)` | 同步操作日志 |
