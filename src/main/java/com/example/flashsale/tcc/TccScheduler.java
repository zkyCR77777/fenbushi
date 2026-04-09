package com.example.flashsale.tcc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * TCC 定时补偿器：轮询 Outbox 表，推动 INIT → CONFIRMING/CANCELLING → CONFIRMED/CANCELLED。
 *
 * 策略：
 * - 同一 xid 下，若任意子事务 Try 失败 → 驱动 Cancel（回滚）
 * - 所有 Try 成功后 → 驱动 Confirm（提交）
 * - 失败重试超过 maxRetries → 标记 DEAD（可人工处理）
 */
@Component
public class TccScheduler {

    private static final Logger log = LoggerFactory.getLogger(TccScheduler.class);

    private final TccOutboxMapper outboxMapper;
    private final SeckillTccCoordinator seckillTccCoordinator;
    private final OrderPayTccCoordinator orderPayTccCoordinator;
    private final ObjectMapper objectMapper;
    private final int batchSize;
    private final int maxRetries;

    public TccScheduler(
            TccOutboxMapper outboxMapper,
            SeckillTccCoordinator seckillTccCoordinator,
            OrderPayTccCoordinator orderPayTccCoordinator,
            ObjectMapper objectMapper,
            @Value("${app.tcc.batch-size:50}") int batchSize,
            @Value("${app.tcc.max-retries:3}") int maxRetries) {
        this.outboxMapper = outboxMapper;
        this.seckillTccCoordinator = seckillTccCoordinator;
        this.orderPayTccCoordinator = orderPayTccCoordinator;
        this.objectMapper = objectMapper;
        this.batchSize = batchSize;
        this.maxRetries = maxRetries;
    }

    @Scheduled(fixedDelayString = "${app.tcc.poll-interval-ms:3000}")
    public void pollAndProcess() {
        pollSeckillConfirm();
        pollPayConfirm();
        pollSeckillCancel();
        pollPayCancel();
    }

    private void pollSeckillConfirm() {
        List<OutboxMessage> pending = outboxMapper.findPendingByAction(
                OutboxMessage.STATUS_INIT, OutboxMessage.ACTION_SEC_KILL_TRY, batchSize);
        for (OutboxMessage msg : pending) {
            processSeckillConfirm(msg);
        }
    }

    private void pollPayConfirm() {
        List<OutboxMessage> pending = outboxMapper.findPendingByAction(
                OutboxMessage.STATUS_INIT, OutboxMessage.ACTION_ORDER_PAY, batchSize);
        for (OutboxMessage msg : pending) {
            processPayConfirm(msg);
        }
    }

    private void processSeckillConfirm(OutboxMessage msg) {
        if (msg.getRetryCount() >= maxRetries) {
            outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_DEAD);
            log.error("TCC 死信：id={} xid={} 超过最大重试次数，请人工处理", msg.getId(), msg.getXid());
            return;
        }
        boolean cas = outboxMapper.updateStatusOptimistic(msg.getId(), OutboxMessage.STATUS_CONFIRMING, msg.getVersion()) != 0;
        if (!cas) {
            return;
        }
        try {
            Map<?, ?> payload = objectMapper.readValue(msg.getPayload(), Map.class);
            long userId = ((Number) payload.get("userId")).longValue();
            long productId = ((Number) payload.get("productId")).longValue();
            int quantity = ((Number) payload.get("quantity")).intValue();
            seckillTccCoordinator.confirm(msg.getXid(), msg.getRequestId(), productId, userId, quantity);
            outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_CONFIRMED);
            log.info("TCC SecKill Confirm 完成：xid={} requestId={}", msg.getXid(), msg.getRequestId());
        } catch (Exception e) {
            log.error("TCC SecKill Confirm 失败：id={} xid={}", msg.getId(), msg.getXid(), e);
            outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_INIT);
        }
    }

    private void processPayConfirm(OutboxMessage msg) {
        if (msg.getRetryCount() >= maxRetries) {
            outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_DEAD);
            log.error("TCC 支付死信：id={} xid={} 超过最大重试次数，请人工处理", msg.getId(), msg.getXid());
            return;
        }
        boolean cas = outboxMapper.updateStatusOptimistic(msg.getId(), OutboxMessage.STATUS_CONFIRMING, msg.getVersion()) != 0;
        if (!cas) {
            return;
        }
        try {
            Map<?, ?> payload = objectMapper.readValue(msg.getPayload(), Map.class);
            long orderId = ((Number) payload.get("orderId")).longValue();
            long userId = ((Number) payload.get("userId")).longValue();
            orderPayTccCoordinator.confirmPay(orderId, userId);
            outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_CONFIRMED);
            log.info("TCC Pay Confirm 完成：xid={} requestId={}", msg.getXid(), msg.getRequestId());
        } catch (Exception e) {
            log.error("TCC Pay Confirm 失败：id={} xid={}", msg.getId(), msg.getXid(), e);
            outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_INIT);
        }
    }

    private void pollSeckillCancel() {
        List<OutboxMessage> dead = outboxMapper.findPendingByAction(
                OutboxMessage.STATUS_DEAD, OutboxMessage.ACTION_SEC_KILL_TRY, batchSize);
        for (OutboxMessage msg : dead) {
            try {
                Map<?, ?> payload = objectMapper.readValue(msg.getPayload(), Map.class);
                long userId = ((Number) payload.get("userId")).longValue();
                long productId = ((Number) payload.get("productId")).longValue();
                int quantity = ((Number) payload.get("quantity")).intValue();
                seckillTccCoordinator.cancel(msg.getXid(), msg.getRequestId(), productId, userId, quantity);
                outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_CANCELLED);
            } catch (Exception e) {
                log.error("TCC SecKill Cancel 失败：id={} xid={}", msg.getId(), msg.getXid(), e);
            }
        }
    }

    private void pollPayCancel() {
        List<OutboxMessage> payDead = outboxMapper.findPendingByAction(
                OutboxMessage.STATUS_DEAD, OutboxMessage.ACTION_ORDER_PAY, batchSize);
        for (OutboxMessage msg : payDead) {
            try {
                Map<?, ?> payload = objectMapper.readValue(msg.getPayload(), Map.class);
                long orderId = ((Number) payload.get("orderId")).longValue();
                long userId = ((Number) payload.get("userId")).longValue();
                orderPayTccCoordinator.cancelPay(orderId, userId);
                outboxMapper.updateStatus(msg.getId(), OutboxMessage.STATUS_CANCELLED);
            } catch (Exception e) {
                log.error("TCC Pay Cancel 失败：id={} xid={}", msg.getId(), msg.getXid(), e);
            }
        }
    }
}
