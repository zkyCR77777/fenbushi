# 作业二：高并发读（容器 / 负载均衡 / 动静分离 / Redis 缓存）

本仓库已实现第二次作业要求，对应关系如下。

## 1. 容器环境

| 组件 | 说明 |
|------|------|
| `Dockerfile` | 多阶段构建：Maven 打包 + JRE 运行 |
| `docker-compose.yml` | **MySQL**、**Redis**、**后端 ×2**、**Nginx** 分容器启动 |

启动：

```bash
docker compose up -d --build
```

- 浏览器：`http://localhost/`（静态页）
- 直连后端（调试用）：`http://localhost:8081`、`http://localhost:8082`
- Nginx 统一入口：`http://localhost` 的 `/api/` 走负载均衡

## 2. 负载均衡（Nginx）

- 配置文件：`nginx/nginx.conf`
- `upstream api_backend` 中默认使用 **`least_conn`**（最少连接）；可改为 **`ip_hash`** 或去掉 `least_conn` 使用 **轮询（round-robin，默认）**。
- 每台后端在响应头中返回 **`X-App-Instance`**（环境变量 `INSTANCE_ID`，compose 中为 `backend-8081` / `backend-8082`），便于与 JMeter 结果对照。

**JMeter 建议**：线程组 → HTTP 请求默认值 `http://localhost`，路径 `/api/v1/products/1`，并发压测后查看两台容器日志或响应头分布，观察是否大致均衡（`ip_hash` 下会按 IP 粘性，不一定均匀）。

## 3. 动静分离

| 类型 | 路径示例 | 说明 |
|------|----------|------|
| 静态 | `/`、`/static/css/app.css`、`/static/js/app.js` | Nginx 直接读 `nginx/html` |
| 动态 | `/api/v1/...` | 反代到 `app1`/`app2` |

**JMeter 对比**：分别对静态 URL 与 `/api/v1/products/1` 压测，对比响应时间（静态通常明显更快）。

## 4. 分布式缓存（Redis）— 商品详情

- 接口：`GET /api/v1/products/{id}` 走 **`ProductDetailCacheService`**（Redis + MySQL）。
- **缓存穿透**：对不存在的 `id` 写入短 TTL 占位（`__CACHE_NULL__`），避免反复打库。
- **缓存击穿**：热点 key 过期时，用 Redis **`SET NX` + 过期** 作为分布式锁，仅一个请求回源，其它短轮询读缓存；超时则兜底查库。
- **缓存雪崩**：正常商品缓存 TTL = `cache.product-detail.ttl-base-seconds` + **随机 0～ttl-jitter-seconds**（见 `application.yml`）。

本地需 Redis 时（非 compose）：`docker run -d -p 6379:6379 redis:7-alpine`，默认连接 `localhost:6379`。

## 5. 相关源码位置

| 内容 | 路径 |
|------|------|
| 商品详情缓存 | `ProductDetailCacheService.java` |
| Redis ObjectMapper | `RedisConfig.java` |
| 实例响应头 | `AppInstanceHeaderFilter.java` |
| Docker / Nginx | 项目根目录 `Dockerfile`、`docker-compose.yml`、`nginx/` |
