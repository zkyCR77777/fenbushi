# 商品库存与秒杀系统 — 课程示例工程

符合作业要求：**Spring Boot + MyBatis + MySQL** 基础环境、**用户注册/登录**、四领域分包（用户 / 商品 / 库存 / 订单），并附带设计文档（架构、API、ER、技术栈）。

> 说明：本工程侧重**结构与设计文档**，秒杀高并发、分布式事务等可按课程扩展，未做生产级实现。

## 文档索引

| 文档 | 路径 |
|------|------|
| 系统架构草图（四微服务） | [docs/01-architecture.md](docs/01-architecture.md) |
| RESTful API 定义 | [docs/02-api.md](docs/02-api.md) |
| 数据库 ER 图 | [docs/03-er-diagram.md](docs/03-er-diagram.md) |
| 技术栈选型 | [docs/04-tech-stack.md](docs/04-tech-stack.md) |
| 作业二：高并发读（Docker / Nginx / Redis） | [docs/05-homework2-high-concurrency-read.md](docs/05-homework2-high-concurrency-read.md) |
| 作业三：缓存 + 读写分离 + ES 搜索 | [docs/06-homework3-distributed-cache-rw-search.md](docs/06-homework3-distributed-cache-rw-search.md) |
| 高并发写：秒杀 / Kafka / Snowflake | [docs/07-high-concurrency-write.md](docs/07-high-concurrency-write.md) |
| 作业五：事务与一致性 | [docs/08-transaction-consistency.md](docs/08-transaction-consistency.md) |

## 作业二：一键容器环境（可选）

```bash
docker compose up -d --build
```

- 首页（静态，Nginx）：<http://localhost/>
- API（经 Nginx 负载到两台后端）：<http://localhost/api/v1/products/1>  
  响应头 **`X-App-Instance`** 可区分实例。

详见 [docs/05-homework2-high-concurrency-read.md](docs/05-homework2-high-concurrency-read.md)。

## 作业三（读写分离 / ES 搜索）

- **读写分离探测**：`GET /api/v1/dev/db-routing/read` 与 `GET /api/v1/dev/db-routing/write`（Docker 主从环境下对比 `host` / `readOnly`）。
- **商品搜索（Elasticsearch）**：`GET /api/v1/products/search?q=关键词`（`docker` 配置下默认启用 ES；本地可关闭 `app.elasticsearch.enabled`）。

详见 [docs/06-homework3-distributed-cache-rw-search.md](docs/06-homework3-distributed-cache-rw-search.md)。

## 高并发写（秒杀 + Kafka）

- **秒杀**：`POST /api/v1/orders/seckill`，轮询 `GET /api/v1/orders/result/{requestId}`。
- 需 **Kafka**（默认 `localhost:9092`，可用环境变量 `KAFKA_BOOTSTRAP_SERVERS`）。`docker compose` 已包含 Kafka + ZooKeeper。

详见 [docs/07-high-concurrency-write.md](docs/07-high-concurrency-write.md)。

## 作业五：事务与一致性（TCC）

- **Redis 预扣减**：`POST /api/v1/orders/seckill`（TCC Try，Lua 原子防超卖）
- **订单支付**：`POST /api/v1/orders/{orderId}/pay`，轮询 `GET /api/v1/orders/result/pay/{payRequestId}`
- 支付回调：`POST /api/v1/orders/{orderId}/pay/callback`（模拟第三方回调触发 TCC Confirm/Cancel）

详见 [docs/08-transaction-consistency.md](docs/08-transaction-consistency.md)。

## 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.x（本地或远程）
- Redis 7+（商品详情缓存与秒杀预扣库存）
- Apache Kafka 3.x（秒杀异步建单；`docker compose` 已包含）

## 数据库准备

1. 创建数据库（字符集建议 `utf8mb4`）：

```sql
CREATE DATABASE flash_sale DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. 修改 `src/main/resources/application.yml` 中的 `spring.datasource.url`、`username`、`password` 与实际环境一致。

3. 首次启动时，Spring 会执行 `schema.sql` 与 `data.sql` 初始化表与示例商品数据（若需重复执行失败，可清空库后重试）。

## 构建与运行

```bash
cd product-inventory-flash-sale
mvn spring-boot:run
```

服务默认端口：**8080**。

> **Redis**：启用商品详情缓存后需能连接 Redis（默认 `localhost:6379`）。若未安装，可先执行：  
> `docker run -d -p 6379:6379 --name fs-redis redis:7-alpine`  
> 或直接使用上方的 `docker compose` 全套环境。

## 接口速览

- `POST /api/v1/auth/register` — 注册  
- `POST /api/v1/auth/login` — 登录，返回 `token`  
- `GET /api/v1/users/me` — 当前用户（需 `Authorization: Bearer <token>`）  
- `GET /api/v1/products` — 商品列表  
- `GET /api/v1/inventory/{productId}` — 库存查询  
- `POST /api/v1/orders` — 创建订单（Snowflake ID，需登录）  
- `POST /api/v1/orders/seckill` — 秒杀（Redis+Kafka，需登录）  
- `GET /api/v1/orders/result/{requestId}` — 秒杀结果轮询（需登录）  
- `GET /api/v1/orders/{orderId}` — 按订单号查询（需登录）  
- `GET /api/v1/orders` — 我的订单（需登录）  

详细定义见 [docs/02-api.md](docs/02-api.md)。

## 版本控制

在项目根目录已可使用 Git 管理（作业要求自行 `git init` 并提交）。

```bash
git init
git add .
git commit -m "Initial commit: flash sale assignment skeleton"
```

## 许可证

仅用于课程作业与学习示例。
