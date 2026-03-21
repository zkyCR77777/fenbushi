# 数据库 ER 图说明

本设计包含作业要求的四张核心表：**用户表、商品表、库存表、订单表**，并体现主要外键关系。

## ER 图（Mermaid）

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    PRODUCTS ||--o{ ORDERS : contains
    PRODUCTS ||--|| INVENTORY : "stock for"

    USERS {
        BIGINT id PK
        VARCHAR username UK
        VARCHAR password_hash
        VARCHAR email
        TIMESTAMP created_at
    }

    PRODUCTS {
        BIGINT id PK
        VARCHAR name
        VARCHAR description
        BIGINT price_cents
        TIMESTAMP flash_sale_start
        TIMESTAMP flash_sale_end
        TIMESTAMP created_at
    }

    INVENTORY {
        BIGINT id PK
        BIGINT product_id FK
        INT total_qty
        INT available_qty
        INT version
    }

    ORDERS {
        BIGINT id PK
        BIGINT user_id FK
        BIGINT product_id FK
        INT quantity
        VARCHAR status
        TIMESTAMP created_at
    }
```

## 表关系说明

1. **users**：用户主数据；与 **orders** 为一对多（一用户多订单）。
2. **products**：商品主数据；与 **inventory** 建议一对一（每商品一行库存汇总）；与 **orders** 一对多。
3. **inventory**：按 `product_id` 唯一约束，保证一商品对应一条库存记录；`version` 用于乐观锁控制并发扣减（课堂扩展点）。
4. **orders**：通过 `user_id`、`product_id` 关联用户与商品；`status` 表示订单生命周期（示例中为简单字符串）。

## 与 `schema.sql` 的对应

建表脚本见仓库 `src/main/resources/schema.sql`，与上图字段一致。初始化示例数据见 `src/main/resources/data.sql`。
