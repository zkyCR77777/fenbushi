package com.example.flashsale.order.pay;

import com.example.flashsale.order.OrderStatusMapper;
import com.example.flashsale.order.model.Order;
import com.example.flashsale.order.OrderMapper;
import com.example.flashsale.seckill.SeckillRedisSupport;
import com.example.flashsale.tcc.OrderPayTccCoordinator;
import com.example.flashsale.tcc.OutboxMessage;
import com.example.flashsale.tcc.TccOutboxMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * 订单支付服务（TCC：状态更新一致性）。
 */
@Service
public class OrderPayService {

    private static final Logger log = LoggerFactory.getLogger(OrderPayService.class);

    private final OrderMapper orderMapper;
    private final OrderStatusMapper orderStatusMapper;
    private final OrderPayTccCoordinator tccCoordinator;
    private final TccOutboxMapper outboxMapper;
    private final SeckillRedisSupport redisSupport;
    private final ObjectMapper objectMapper;

    public OrderPayService(
            OrderMapper orderMapper,
            OrderStatusMapper orderStatusMapper,
            OrderPayTccCoordinator tccCoordinator,
            TccOutboxMapper outboxMapper,
            SeckillRedisSupport redisSupport,
            ObjectMapper objectMapper) {
        this.orderMapper = orderMapper;
        this.orderStatusMapper = orderStatusMapper;
        this.tccCoordinator = tccCoordinator;
        this.outboxMapper = outboxMapper;
        this.redisSupport = redisSupport;
        this.objectMapper = objectMapper;
    }

    /**
     * 支付下单（TCC Try）。
     *
     * @return 成功返回 payRequestId（用于轮询结果）；失败返回 null
     */
    @Transactional
    public String tryPay(long orderId, long userId) {
        Order order = orderMapper.findById(orderId);
        if (order == null || order.getUserId() != userId) {
            return null;
        }
        if (!"CREATED".equals(order.getStatus())) {
            log.warn("订单状态无法发起支付：orderId={} status={}", orderId, order.getStatus());
            return null;
        }
        if (!tccCoordinator.tryLockOrder(orderId, userId)) {
            return null;
        }
        String xid = UUID.randomUUID().toString();
        String payRequestId = UUID.randomUUID().toString();
        try {
            OutboxMessage m = new OutboxMessage();
            m.setRequestId(payRequestId);
            m.setXid(xid);
            m.setAction(OutboxMessage.ACTION_ORDER_PAY);
            m.setStatus(OutboxMessage.STATUS_INIT);
            m.setPayload(objectMapper.writeValueAsString(Map.of("orderId", orderId, "userId", userId)));
            m.setMaxRetries(3);
            outboxMapper.insert(m);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        return payRequestId;
    }

    /**
     * TCC Confirm（供 TccScheduler 调用）：更新状态为 PAID，写 Redis 结果
     */
    @Transactional
    public void confirmPay(String xid, String payRequestId, long orderId, long userId) {
        tccCoordinator.confirmPay(orderId, userId);
        String payload = "{\"orderId\":" + orderId + ",\"status\":\"PAID\"}";
        redisSupport.setPayResult(payRequestId, payload);
        log.info("Order Pay Confirm 完成：orderId={}", orderId);
    }

    /**
     * TCC Cancel（超时未支付）：恢复状态为 CREATED
     */
    @Transactional
    public void cancelPay(String xid, String payRequestId, long orderId, long userId) {
        tccCoordinator.cancelPay(orderId, userId);
        String payload = "{\"orderId\":" + orderId + ",\"status\":\"CANCELLED\"}";
        redisSupport.setPayResult(payRequestId, payload);
        log.info("Order Pay Cancel 完成：orderId={}", orderId);
    }

    /**
     * 同步确认支付（支付回调后直接调用，跳过 Scheduler 轮询）
     */
    @Transactional
    public boolean confirmPaySync(long orderId, long userId) {
        Order order = orderMapper.findById(orderId);
        if (order == null || order.getUserId() != userId) {
            return false;
        }
        if (!OrderPayTccCoordinator.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            return false;
        }
        tccCoordinator.confirmPay(orderId, userId);
        return true;
    }
}
