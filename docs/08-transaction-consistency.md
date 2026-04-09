# 作业五：事务与一致性

## 能力概览

| 要求 | 实现 |
|------|------|
| 基于 Redis 库存预扣减（防超卖、限购） | Lua 脚本原子扣减 `seckill:stock:` + 幂等键 `seckill:idem:` |
| 基于消息的一致性（TCC）下单 + 库存扣减 | `Outbox` 表 + `TccScheduler` 驱动 Confirm / Cancel |
| 订单支付 + 状态更新一致性 | `OrderPayTccCoordinator`（Try 锁状态 / Confirm 改 PAID / Cancel 恢复 CREATED） |

---

## 1. Redis 库存预扣减

Redis Lua 脚本一次性完成：

```
幂等键存在？ → DUPLICATE（同一用户同一商品限购一次）
库存不足？   → NO_STOCK
通过        → DECRBY stockKey + SET idemKey → OK
```

- `SeckillRedisSupport.tryReserve()` — 原子扣减
- `SeckillRedisSupport.rollbackReserve()` — Cancel 时回补库存

---

## 2. TCC 事务（秒杀下单 + 库存扣减）

### 状态机

```
[用户秒杀] 
  → Try：Redis Lua 扣减 + 写 tcc_outbox (INIT)
  → [TccScheduler 轮询 3s] 
      → Confirm：落库订单 + DB 扣库存（乐观锁），状态→ CONFIRMED
      → 失败重试 > maxRetries → DEAD（Cancel 回补库存，状态→ CANCELLED）
```

### 核心类

| 类 | 职责 |
|---|---|
| `SeckillTccCoordinator` | TCC Try / Confirm / Cancel 逻辑 |
| `TccOutboxMapper` | Outbox 表读写 |
| `OutboxMessage` | 状态机常量 + 实体 |
| `TccScheduler` | 定时扫描 INIT → CONFIRMING → CONFIRMED / DEAD |
| `SeckillOrderConsumer` | Confirm 实际落库（订单 + DB 扣库存） |

---

## 3. TCC 事务（订单支付 + 状态更新）

### 状态机

```
[用户发起支付] 
  → Try：乐观锁更新 orders.status = PENDING_PAYMENT + 写 Outbox
  → [TccScheduler 轮询] 
      → Confirm：orders.status = PAID
      → Cancel（超时）：orders.status = CREATED
```

### 核心类

| 类 | 职责 |
|---|---|
| `OrderPayTccCoordinator` | Try / Confirm / Cancel |
| `OrderPayService` | 业务层 TCC 入口 |
| `OrderPayController` | `POST /{orderId}/pay`、`GET /result/pay/{payRequestId}`、`POST /{orderId}/pay/callback` |
| `OrderStatusMapper` | `updateStatusForPayment`（乐观锁）/ `updateStatusByUser` |

---

## 4. 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/v1/orders/seckill` | 秒杀下单（TCC Try） |
| GET | `/api/v1/orders/result/{requestId}` | 秒杀结果轮询 |
| POST | `/api/v1/orders/{orderId}/pay` | 发起支付（TCC Try） |
| GET | `/api/v1/orders/result/pay/{payRequestId}` | 支付结果轮询 |
| POST | `/api/v1/orders/{orderId}/pay/callback` | 模拟支付回调（TCC Confirm/Cancel） |

---

## 5. 数据库

新增 `tcc_outbox` 表（与 orders 同库，保证原子性）：

```sql
CREATE TABLE tcc_outbox (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    request_id VARCHAR(64) NOT NULL UNIQUE,
    xid VARCHAR(128) NOT NULL,
    action VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'INIT',
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    payload TEXT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP ON UPDATE,
    version INT NOT NULL DEFAULT 0
);
```

订单 `orders` 表需确保 `version` 字段存在（乐观锁扣减与状态更新）。

---

## 6. 配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `app.tcc.poll-interval-ms` | 3000 | Scheduler 轮询间隔（ms） |
| `app.tcc.batch-size` | 50 | 每批次处理记录数 |
| `app.tcc.max-retries` | 3 | 最大重试次数，超过标记 DEAD |

---

## 7. 选做：分库分表

分库分表（ShardingSphere）与 TCC 的结合思路：

- **分库键**：`user_id`（按 user_id % 2 路由到不同库）
- **分表键**：订单主键 `id`（Snowflake 顺序性保证均匀分布）
- 广播表：分片键无关的 `tcc_outbox`、`users`、`products`、`inventory` 可配置为单节点广播表或全量节点复制。
- 启用 ShardingSphere 后，需替换自定义读写分离 DataSource。

详细配置示例可参考 ShardingSphere 官方文档 `application-sharding.yml` 示例。
