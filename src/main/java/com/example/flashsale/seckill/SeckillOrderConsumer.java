package com.example.flashsale.seckill;

import com.example.flashsale.inventory.InventoryMapper;
import com.example.flashsale.order.OrderMapper;
import com.example.flashsale.order.model.Order;
import com.example.flashsale.order.snowflake.SnowflakeIdGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 异步落库：Snowflake 订单号 + 扣减 DB 库存（乐观锁），结果写入 Redis 供客户端轮询。
 */
@Component
public class SeckillOrderConsumer {

    private static final Logger log = LoggerFactory.getLogger(SeckillOrderConsumer.class);

    private final ObjectMapper objectMapper;
    private final OrderMapper orderMapper;
    private final InventoryMapper inventoryMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final SeckillRedisSupport seckillRedisSupport;

    public SeckillOrderConsumer(
            ObjectMapper objectMapper,
            OrderMapper orderMapper,
            InventoryMapper inventoryMapper,
            SnowflakeIdGenerator snowflakeIdGenerator,
            SeckillRedisSupport seckillRedisSupport) {
        this.objectMapper = objectMapper;
        this.orderMapper = orderMapper;
        this.inventoryMapper = inventoryMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.seckillRedisSupport = seckillRedisSupport;
    }

    @KafkaListener(topics = "${app.seckill.kafka-topic:seckill-orders}", groupId = "${spring.kafka.consumer.group-id:flash-sale-order}")
    @Transactional
    public void onMessage(String json) {
        SeckillOrderMessage msg;
        try {
            msg = objectMapper.readValue(json, SeckillOrderMessage.class);
        } catch (Exception e) {
            log.error("Bad message: {}", e.getMessage());
            return;
        }
        try {
            long orderId = snowflakeIdGenerator.nextId();
            Order order = new Order();
            order.setId(orderId);
            order.setUserId(msg.getUserId());
            order.setProductId(msg.getProductId());
            order.setQuantity(msg.getQuantity());
            order.setStatus("CREATED");
            order.setRequestId(msg.getRequestId());
            orderMapper.insert(order);

            int rows = inventoryMapper.decrementAvailable(msg.getProductId(), msg.getQuantity());
            if (rows == 0) {
                throw new IllegalStateException("库存扣减失败，数据可能不一致，需人工核对");
            }
            String payload = "{\"orderId\":" + orderId + ",\"status\":\"" + order.getStatus() + "\"}";
            seckillRedisSupport.setOrderResult(msg.getRequestId(), payload);
        } catch (DuplicateKeyException e) {
            log.warn("幂等：requestId={} 已落库，忽略 Kafka 重复投递", msg.getRequestId());
        } catch (Exception e) {
            log.error("处理秒杀消息失败，回补 Redis: {}", e.getMessage());
            seckillRedisSupport.rollbackReserve(msg.getProductId(), msg.getUserId(), msg.getQuantity());
            throw e;
        }
    }
}
