package com.example.flashsale.tcc;

import com.example.flashsale.seckill.SeckillOrderConsumer;
import com.example.flashsale.seckill.SeckillRedisSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * TCC 协调器（秒杀下单）：
 * - Try：Redis Lua 原子扣预扣库存（幂等键保证每个用户每商品只扣一次）
 * - Confirm：落库订单 + DB 扣库存（通过 SeckillOrderConsumer）
 * - Cancel：回补 Redis 库存
 *
 * 事务保证：Try 成功 → Confirm；Try 失败 → Cancel（补偿）
 */
@Component
public class SeckillTccCoordinator {

    private static final Logger log = LoggerFactory.getLogger(SeckillTccCoordinator.class);

    private final SeckillRedisSupport redisSupport;
    private final TccOutboxMapper outboxMapper;
    private final SeckillOrderConsumer seckillOrderConsumer;
    private final ObjectMapper objectMapper;

    public SeckillTccCoordinator(
            SeckillRedisSupport redisSupport,
            TccOutboxMapper outboxMapper,
            SeckillOrderConsumer seckillOrderConsumer,
            ObjectMapper objectMapper) {
        this.redisSupport = redisSupport;
        this.outboxMapper = outboxMapper;
        this.seckillOrderConsumer = seckillOrderConsumer;
        this.objectMapper = objectMapper;
    }

    /**
     * TCC Try：Redis Lua 原子扣减 + 写 Outbox 记录（同库事务）
     */
    @Transactional
    public String tryReserve(long userId, long productId, int quantity, String requestId, String xid) {
        String code = redisSupport.tryReserve(productId, userId, quantity);
        if (!"OK".equals(code)) {
            return code;
        }
        try {
            OutboxMessage m = new OutboxMessage();
            m.setRequestId(requestId);
            m.setXid(xid);
            m.setAction(OutboxMessage.ACTION_SEC_KILL_TRY);
            m.setStatus(OutboxMessage.STATUS_INIT);
            m.setPayload(objectMapper.writeValueAsString(
                    java.util.Map.of("userId", userId, "productId", productId, "quantity", quantity)));
            m.setMaxRetries(3);
            outboxMapper.insert(m);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        return "OK";
    }

    /**
     * TCC Confirm（供 TccScheduler 调用）
     */
    public boolean confirm(String xid, String requestId, long productId, long userId, int quantity) {
        return seckillOrderConsumer.confirm(xid, requestId, productId, userId, quantity);
    }

    /**
     * TCC Cancel（回补 Redis 库存）
     */
    public void cancel(String xid, String requestId, long productId, long userId, int quantity) {
        redisSupport.rollbackReserve(productId, userId, quantity);
        log.info("Cancel 完成：xid={} userId={} productId={} qty={}", xid, userId, productId, quantity);
    }
}
