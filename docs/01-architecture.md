# 系统架构草图（微服务拆分）

本作业从**逻辑上**将系统拆为四个微服务，便于边界清晰与独立演进。当前仓库为**单进程单体示例**（`com.example.flashsale` 下按领域分包），用于快速完成环境与接口联调；文档中的架构图描述的是**目标拆分形态**，与课堂「微服务分解」要求一致。

## 逻辑架构（示意）

```mermaid
flowchart TB
    subgraph clients[客户端]
        Web[Web / App]
    end
    subgraph gateway[接入层]
        GW[API Gateway / 负载均衡]
    end
    subgraph services[领域服务]
        US[用户服务 User]
        PS[商品服务 Product]
        IS[库存服务 Inventory]
        OS[订单服务 Order]
    end
    subgraph data[数据与中间件]
        MU[(用户库)]
        MP[(商品库)]
        MI[(库存库)]
        MO[(订单库)]
        MQ[消息队列 可选]
        RD[Redis 可选 限流/缓存]
    end

    Web --> GW
    GW --> US
    GW --> PS
    GW --> IS
    GW --> OS

    US --> MU
    PS --> MP
    IS --> MI
    OS --> MO

    OS -.下单扣减.-> IS
    OS -.异步通知.-> MQ
    IS -.缓存热点库存.-> RD
```

## 各服务职责（简述）

| 服务 | 职责 |
|------|------|
| **用户服务** | 注册、登录、鉴权、用户资料；对外提供 Token 或统一会话校验（与网关/订单等协作）。 |
| **商品服务** | 商品档案、价格、秒杀时间窗等展示与查询；一般不直接扣库存。 |
| **库存服务** | 库存数量、预占/扣减、乐观锁版本号；秒杀高峰时可配合缓存与队列削峰。 |
| **订单服务** | 创建订单、订单状态；下单时调用库存服务扣减（同步或异步），失败则关单/回补。 |

## 与本仓库代码的对应关系

| 文档中的服务 | 本工程包路径（示例实现） |
|--------------|--------------------------|
| 用户服务 | `com.example.flashsale.user` + `security` |
| 商品服务 | `com.example.flashsale.product` |
| 库存服务 | `com.example.flashsale.inventory` |
| 订单服务 | `com.example.flashsale.order` |

后续若拆成真正微服务，可将上述包分别提取为独立 Spring Boot 工程，数据库按表归属拆分，并通过 **OpenFeign / gRPC** 与 **消息队列** 协作即可。
