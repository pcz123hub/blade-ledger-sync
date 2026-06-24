# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Spring Boot 2.6.4 + Java 17 数据同步中台，通过 WebClient 远程调用 BladeX 框架的认证和业务 API，将用户与区划数据定时同步到本地 MySQL，生成 Excel 并上传至 MinIO，同时提供 Word 报告导出接口。

## Build & Run

```bash
# 编译
mvn clean compile

# 打包（跳过测试）
mvn clean package -DskipTests

# 运行（需本地 MySQL + Redis + MinIO 就绪）
mvn spring-boot:run
```

## Architecture

```
Controller ──→ Service ──→ WebClient ──→ BladeX Auth/API 服务
                    │
                    ├──→ TokenCacheService (Redis)
                    ├──→ UserLedgerService / RegionLedgerService (MySQL)
                    ├──→ SyncLogService (MySQL)
                    └──→ MinIO (Excel 文件上传)

Scheduled Tasks (@Scheduled cron "0 0 3 * * ?" + @PostConstruct 启动时执行)
  ├── UserSyncTask   ── 分页拉取 BladeX 用户 → 增量写入 user_ledger → 生成 Excel → 上传 MinIO
  └── RegionSyncTask ── 分页拉取 BladeX 区划 → 写入 region_ledger → 生成 Excel → 上传 MinIO
```

- Service 层基于接口 + impl 分离，MyBatis-Plus IService 继承
- WebClient 使用 Reactor Netty 连接池（100 连接，5s 超时），`bladeAuthWebClient` 内置 Basic Auth + 错误 filter，`bladeApiWebClient` 无认证
- API 调用统一在 `Authorization` 请求头使用 `blade-auth: bearer {token}`
- 所有 blade 接口用 `Mono<String>` 返回，任务中调用 `.block()` 同步等待

## Project Structure (key packages)

| 包 | 内容 |
|---|------|
| `configuration` | WebClientConfig（双 Bean）、MinioConfig、MyMetaObjectHandler（自动填充 createTime/updateTime）、Druid 数据源、RAuthInfo（认证响应包装）、AuthInfo（token 实体） |
| `service` / `service.impl` | BladeAuthService（登录/刷新）、BladeApiService（用户/区划 CRUD）、TokenCacheService（Redis）、UserLedgerService、RegionLedgerService、SyncLogService、ReportService |
| `task` | UserSyncTask（凌晨3点同步用户台账 + 启动时执行）、RegionSyncTask（同步区划数据） |
| `controller` | AuthController（/login、/user-info、/region/list、/debug-token）、ReportController（/report/export 生成 .docx） |
| `entity` | UserLedger（user_id 唯一键）、RegionLedger（code 主键）、SyncLog |
| `mapper` | 对应的 MyBatis-Plus Mapper 接口 |
| `resources/sql` | 3 张建表 DDL（user_ledger / region_ledger / sync_log），需在 blade-demo 库执行 |

## API Endpoints

| Method | Path | 说明 |
|--------|------|------|
| GET | `/login` | 登录 BladeX 获取 token 并缓存到 Redis |
| GET | `/user-info` | 查询当前用户信息（token 从 Redis 自动读取） |
| GET | `/region/list` | 分页查询区划列表 |
| GET | `/region/list-test` | 调试：用请求头中的 token 查区划 |
| GET | `/debug-token` | 调试：查看 Redis 缓存的 token 前 50 位 |
| GET | `/report/export` | 导出指定日期的台账统计 Word 报告（.docx） |

## Key Dependencies

| 依赖 | 用途 |
|------|------|
| spring-boot-starter-webflux | WebClient 远程调用 |
| spring-boot-starter-data-redis | Token 缓存 |
| mybatis-plus-boot-starter 3.5.1 | ORM |
| druid 1.2.3 | 数据库连接池 |
| pagehelper-spring-boot-starter | 分页 |
| easyexcel 3.3.4 | Excel 生成 |
| minio 8.5.10 | 对象存储 |
| org.apache.poi 5.2.6 | Word 报告生成 |

## Key Config

| 配置项 | 说明 |
|--------|------|
| `server.port: 8080` | HTTP 端口 |
| `spring.redis` | Redis 连接（默认 127.0.0.1:6379） |
| `third.auth.base-url` | BladeX 远程服务地址（默认 http://127.0.0.1:9999） |
| `minio.endpoint/access-key/secret-key` | MinIO 对象存储配置 |
| `spring.datasource` (application-druid.yml) | MySQL 连接（库名 blade-demo） |
