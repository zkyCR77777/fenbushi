package com.example.flashsale.seckill;

import com.example.flashsale.inventory.InventoryMapper;
import com.example.flashsale.order.OrderMapper;
import com.example.flashsale.order.model.Order;
import com.example.flashsale.order.snowflake.SnowflakeIdGenerator;
import com.example.flashsale.seckill.SeckillOrderMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Kafka 消费者（保留，用于补偿 / 其他异步消息）。
 * 秒杀主链路已迁移至 TCC（见 SeckillTccCoordinator + TccScheduler），
 * 此消费者仅处理非 TCC 的辅助消息。
 */
@Component
public class SeckillOrderConsumer {

    private static final Logger log = LoggerFactory.getLogger(SeckillOrderConsumer.class);

    private final ObjectMapper objectMapper;
    private final OrderMapper orderMapper;
    private final InventoryMapper inventoryMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public SeckillOrderConsumer(
            ObjectMapper objectMapper,
            OrderMapper orderMapper,
            InventoryMapper inventoryMapper,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        this.objectMapper = objectMapper;
        this.orderMapper = orderMapper;
        this.inventoryMapper = inventoryMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    /**
     * TCC Confirm 辅助落库（由 SeckillTccCoordinator.confirm() 直接调用）。
     * 此方法由 TccScheduler 通过 Outbox 驱动，无需 Kafka 注解。
     */
    @Transactional
    public boolean confirm(String xid, String requestId, long productId, long userId, int quantity) {
        try {
            long orderId = snowflakeIdGenerator.nextId();
            Order order = new Order();
            order.setId(orderId);
            order.setUserId(userId);
            order.setProductId(productId);
            order.setQuantity(quantity);
            order.setStatus("CREATED");
            order.setRequestId(requestId);
            orderMapper.insert(order);

            int rows = inventoryMapper.decrementAvailable(productId, quantity);
            if (rows == 0) {
                log.error("DB 库存不足：productId={} qty={}", productId, quantity);
                return false;
            }
            log.info("TCC Confirm 落库完成：orderId={} xid={}", orderId, xid);
            return true;
        } catch (DuplicateKeyException e) {
            log.warn("Confirm 幂等：requestId={} 订单已存在，忽略", requestId);
            return true;
        }
    }
}
