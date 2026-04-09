# RESTful API 接口定义

约定：

- **Base URL**：`http://localhost:8080`
- **版本前缀**：`/api/v1`
- **JSON**：`Content-Type: application/json`
- **鉴权**：除文档说明外，需登录的接口在请求头携带 `Authorization: Bearer <token>`（登录接口返回的 `token`）。

统一响应体（示例工程）：

```json
{
  "code": 0,
  "message": "ok",
  "data": { }
}
```

`code !== 0` 表示业务或参数错误（示例中部分错误码见各接口说明）。

---

## 1. 用户服务（User Service）

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/api/v1/auth/register` | 用户注册 | 否 |
| POST | `/api/v1/auth/login` | 登录，返回 JWT | 否 |
| GET | `/api/v1/users/me` | 当前登录用户基本信息 | 是 |

### POST `/api/v1/auth/register`

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | string | 是 | 用户名，3–64 字符 |
| password | string | 是 | 密码，6–128 字符 |
| email | string | 否 | 邮箱 |

**响应 `data` 示例**

```json
{ "userId": 1, "username": "alice" }
```

### POST `/api/v1/auth/login`

**请求体**

| 字段 | 类型 | 必填 |
|------|------|------|
| username | string | 是 |
| password | string | 是 |

**响应 `data` 示例**

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer"
}
```

### GET `/api/v1/users/me`

**响应 `data` 示例**

```json
{
  "userId": 1,
  "username": "alice",
  "email": "a@example.com"
}
```

---

## 2. 商品服务（Product Service）

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| GET | `/api/v1/products` | 商品列表 | 否 |
| GET | `/api/v1/products/{id}` | 商品详情（作业二：Redis 缓存；响应头可能含 `X-App-Instance` 标识后端实例） | 否 |
| GET | `/api/v1/products/search?q=` | 商品搜索（作业三：Elasticsearch，未启用时 503） | 否 |

### 作业三：读写分离探测（开发演示）

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| GET | `/api/v1/dev/db-routing/read` | 只读事务，走读库 | 否 |
| GET | `/api/v1/dev/db-routing/write` | 写事务，走写库 | 否 |

响应 `data` 示例：`{ "host": "...", "readOnly": 0 }`（字段来自 `@@hostname`、`@@read_only`）。

**商品对象主要字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | long | 主键 |
| name | string | 名称 |
| description | string | 描述 |
| priceCents | long | 价格（分） |
| flashSaleStart | string (ISO-8601) \| null | 秒杀开始时间 |
| flashSaleEnd | string (ISO-8601) \| null | 秒杀结束时间 |

---

## 3. 库存服务（Inventory Service）

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| GET | `/api/v1/inventory/{productId}` | 按商品 ID 查询库存行 | 否 |

**库存对象主要字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| productId | long | 商品 ID |
| totalQty | int | 总库存（示例） |
| availableQty | int | 可售库存（示例） |
| version | int | 乐观锁版本（预留秒杀扣减） |

---

## 4. 订单服务（Order Service）

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/api/v1/orders/seckill` | 秒杀：Redis 扣库存 + Kafka 异步落库（Snowflake 订单号在消费者生成） | 是 |
| GET | `/api/v1/orders/result/{requestId}` | 秒杀异步结果轮询（就绪前 `code=20200`） | 是 |
| GET | `/api/v1/orders/{orderId}` | 按 Snowflake 订单号查询（仅本人） | 是 |
| POST | `/api/v1/orders` | 普通下单：同步写库 + 乐观锁扣库存，订单号 Snowflake | 是 |
| GET | `/api/v1/orders` | 当前用户订单列表 | 是 |

### POST `/api/v1/orders/seckill`

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| productId | long | 是 | 商品 ID |
| quantity | int | 否 | 默认 1；同一用户对同一商品仅允许成功一次（Redis 幂等键） |

成功时 **HTTP 202**，`data` 含 `requestId`，客户端轮询 `GET /api/v1/orders/result/{requestId}`。冲突时 **HTTP 409**（重复秒杀、库存不足等）。

### POST `/api/v1/orders`

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| productId | long | 是 | 商品 ID |
| quantity | int | 是 | 数量 ≥ 1 |

**响应 `data` 示例**

```json
{ "orderId": 10, "status": "CREATED" }
```

---

## 错误码（示例工程占位）

| code | 含义 |
|------|------|
| 0 | 成功 |
| 40000 | 参数校验失败 |
| 40001 | 用户名已存在 |
| 40002 | 商品不存在 |
| 40100 | 未登录或用户不存在 |

实际生产环境应对齐网关、用户中心与业务错误码规范。
