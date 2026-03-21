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

## 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.x（本地或远程）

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

## 接口速览

- `POST /api/v1/auth/register` — 注册  
- `POST /api/v1/auth/login` — 登录，返回 `token`  
- `GET /api/v1/users/me` — 当前用户（需 `Authorization: Bearer <token>`）  
- `GET /api/v1/products` — 商品列表  
- `GET /api/v1/inventory/{productId}` — 库存查询  
- `POST /api/v1/orders` — 创建订单（需登录）  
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
