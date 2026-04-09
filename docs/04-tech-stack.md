# 技术栈选型说明（初步）

以下为面向本作业与后续扩展的**初步选型**，实现上以「可运行、结构清晰」为主，不追求生产级完备性。

## 编程语言与运行时

| 选型 | 说明 |
|------|------|
| **Java 17** | LTS 版本，与 Spring Boot 3 官方支持一致。 |

## 应用框架

| 选型 | 说明 |
|------|------|
| **Spring Boot 3.x** | 快速构建 Web、安全、配置与依赖注入；便于后续拆分为多模块/多服务。 |
| **Spring MVC** | 提供 RESTful Controller 层。 |
| **Spring Security** | 认证与授权；本示例配合 **JWT** 做无状态接口访问。 |
| **Bean Validation** | `jakarta.validation` 对请求体做基础校验。 |

## 持久层与数据库

| 选型 | 说明 |
|------|------|
| **MyBatis** | SQL 与 Java 映射清晰，适合作业与秒杀场景下手写 SQL 优化。 |
| **MySQL 8** | 关系型数据存储；事务与行锁等能力便于扩展秒杀扣库存。 |

## 安全与令牌

| 选型 | 说明 |
|------|------|
| **BCrypt** | 密码哈希存储。 |
| **JJWT** | 签发与校验 JWT，便于前后端分离联调。 |

## 可选中间件（架构演进）

| 选型 | 典型用途 |
|------|----------|
| **Redis** | 缓存热点商品/库存、分布式限流、防刷；**作业二**已实现商品详情缓存（穿透/击穿/雪崩对策）。 |
| **Docker / Docker Compose** | **作业二**：MySQL、Redis、多实例后端、Nginx 分容器编排。 |
| **Nginx** | **作业二**：反向代理、负载均衡（可切换算法）、静态与动态分离。 |
| **MySQL 主从 + 路由** | **作业三**：`AbstractRoutingDataSource` + `LazyConnectionDataSourceProxy`，按 `@Transactional(readOnly)` 分流；Docker 使用 Bitnami 主从。 |
| **Elasticsearch 8** | **作业三（可选）**：`elasticsearch-java` 客户端，商品全文搜索与启动全量建索引。 |
| **Apache Kafka** | **高并发写**：秒杀异步建单、削峰；主题 `seckill-orders`。 |
| **Snowflake** | **高并发写**：应用内 64 位订单号生成（单机 workerId 可配）。 |
| **注册与配置（如 Nacos）** | 微服务注册发现与配置管理（真正拆分后）。 |
| **API 网关** | 统一鉴权、路由、限流（真正拆分后）。 |

## 工程与协作

| 选型 | 说明 |
|------|------|
| **Maven** | 依赖与构建管理。 |
| **Git** | 版本控制（作业要求）。 |

以上组合满足课程要求的 **Spring Boot + MyBatis + MySQL**，并预留秒杀场景常见扩展点。
