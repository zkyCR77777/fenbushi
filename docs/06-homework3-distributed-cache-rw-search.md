# 作业三：分布式缓存、读写分离、Elasticsearch（可选）

## 1. 分布式缓存（Redis）

商品详情 `GET /api/v1/products/{id}` 使用 **Redis** 缓存，并处理：

- **缓存穿透**：不存在商品写入短 TTL 占位（`ProductDetailCacheService`）。
- **缓存击穿**：分布式锁 + 自旋等待（同上）。
- **缓存雪崩**：TTL 基础值 + 随机抖动（`application.yml` 中 `cache.product-detail.*`）。

详见 [05-homework2-high-concurrency-read.md](05-homework2-high-concurrency-read.md)。

## 2. MySQL 读写分离

### 原理

- 配置项：`app.datasource.write`（主库）、`app.datasource.read`（从库）。
- 路由：`ReadWriteRoutingDataSource` + `LazyConnectionDataSourceProxy`，按当前事务是否 **`@Transactional(readOnly = true)`** 选择读库或写库。
- 本地开发可将 **读写 URL 配成同一地址**，仅验证代码路径；Docker 中指向 **主从两个服务**。

### 代码中验证

启动 Docker 全套环境后（见根目录 `docker-compose.yml`，含 Bitnami **主从**）：

```http
GET http://localhost:8081/api/v1/dev/db-routing/read
GET http://localhost:8081/api/v1/dev/db-routing/write
```

响应体为 MySQL 变量：`host`（`@@hostname`）、`readOnly`（`@@read_only`）。  
在典型主从环境下，**只读**接口走从库时 `readOnly` 多为 **1**，写事务走主库时为 **0**；`host` 亦可能不同（视复制与容器主机名而定）。

> 说明：若从库尚未完成同步或镜像差异，以实际查询结果为准；作业重点为 **路由策略与可观测性**。

## 3. Elasticsearch 商品搜索（可选）

- 配置：`app.elasticsearch.enabled`（Docker  profile `application-docker.yml` 中默认为 `true`）。
- 启动后从 MySQL **全量重建索引**（`ElasticsearchIndexInitializer` → `ProductSearchService#reindexAll`）。
- 搜索接口：

```http
GET /api/v1/products/search?q=关键词
```

未启用 ES 时返回 **503**（本地可将 `app.elasticsearch.enabled=false` 或不设 `SPRING_PROFILES_ACTIVE=docker`）。

## 4. 相关源码

| 模块 | 说明 |
|------|------|
| `ReadWriteDataSourceConfig` / `ReadWriteRoutingDataSource` | 主从数据源与路由 |
| `DatasourceRwProperties` | JDBC 配置绑定 |
| `DevController` / `DbProbeMapper` | 读写分离探测 |
| `ElasticsearchClientConfig` / `ProductSearchService` | ES 客户端与搜索 |
| `ElasticsearchIndexInitializer` | 启动时建索引 |
