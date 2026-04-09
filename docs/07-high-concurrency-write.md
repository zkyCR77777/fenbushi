# 作业：高并发写（秒杀 + Kafka + Snowflake）

## 能力概览

| 要求 | 实现 |
|------|------|
| Redis 缓存库存 + Kafka 异步建单 | Lua 原子扣减 + 主题 `seckill-orders` 消费者落库 |
| Snowflake 订单号 | `SnowflakeIdGenerator`（单机 workerId 可配） |
| 按用户 / 订单查询 | `GET /api/v1/orders`、`GET /api/v1/orders/{orderId}` |
| 幂等（同一用户同一商品秒杀一次） | Redis `seckill:idem:{userId}:{productId}` + DB `request_id` 唯一 |
| 数据一致 | Redis 预扣 + 消费者乐观锁扣 DB；失败时回补 Redis |

## 接口

- `POST /api/v1/orders/seckill` — 请求体 `{ "productId": 1, "quantity": 1 }`，需登录；成功返回 `202` + `requestId`。
- `GET /api/v1/orders/result/{requestId}` — 轮询异步结果（Redis），就绪后 `data.raw` 含 `orderId`。
- `GET /api/v1/orders/{orderId}` — Snowflake 数字 ID，仅本人可查。
- `POST /api/v1/orders` — 普通下单（同步 Snowflake 写库 + 扣库存），与秒杀链路独立。

## 本地运行

1. 启动 **Redis**、**Kafka**（`localhost:9092`）。
2. `mvn spring-boot:run`
3. 登录后调用 `POST /seckill`，再轮询 `GET /result/{requestId}`。

Docker：`docker compose up -d --build`（已包含 ZooKeeper + Kafka）。

## 选做：分库分表（ShardingSphere-JDBC）

在 `pom.xml` 中自行加入 `shardingsphere-jdbc-core-spring-boot-starter`，并参考官方文档配置：

- **分库键**：`user_id`
- **分表键**：订单主键 `id`（Snowflake）

示例逻辑表 `orders` 对应 `ds${user_id % 2}.orders_${id % 2}`；需为广播表或单节点配置 `users`/`products`/`inventory`。启用分片后应关闭本项目的自定义读写分离 `DataSource` 配置，避免双数据源冲突。

可将示例规则保存为 `application-sharding.yml` 并激活 `spring.profiles.active=sharding,docker` 自行联调。
