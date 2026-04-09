package com.example.flashsale.tcc;

import com.example.flashsale.order.OrderStatusMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * TCC 协调器（订单支付）：
 * - Try：锁定订单状态为 PENDING_PAYMENT（乐观锁）
 * - Confirm：更新状态为 PAID
 * - Cancel：恢复订单状态为 CREATED（超时未支付）
 */
@Component
public class OrderPayTccCoordinator {

    private static final Logger log = LoggerFactory.getLogger(OrderPayTccCoordinator.class);

    public static final String STATUS_PENDING_PAYMENT = "PENDING_PAYMENT";

    private final OrderStatusMapper orderStatusMapper;

    public OrderPayTccCoordinator(OrderStatusMapper orderStatusMapper) {
        this.orderStatusMapper = orderStatusMapper;
    }

    /**
     * TCC Try（订单支付）：原子锁定订单状态（乐观锁）
     */
    @Transactional
    public boolean tryLockOrder(long orderId, long userId) {
        int rows = orderStatusMapper.updateStatusForPayment(orderId, userId, STATUS_PENDING_PAYMENT);
        return rows == 1;
    }

    /**
     * TCC Confirm（订单支付）：确认支付成功
     */
    @Transactional
    public void confirmPay(long orderId, long userId) {
        orderStatusMapper.updateStatusByUser(orderId, userId, "PAID");
        log.info("Order Pay Confirm：orderId={}", orderId);
    }

    /**
     * TCC Cancel（订单支付）：超时未支付，取消锁定
     */
    @Transactional
    public void cancelPay(long orderId, long userId) {
        orderStatusMapper.updateStatusByUser(orderId, userId, "CREATED");
        log.info("Order Pay Cancel：orderId={}", orderId);
    }
}
