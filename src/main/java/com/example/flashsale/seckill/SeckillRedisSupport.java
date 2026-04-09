package com.example.flashsale.seckill;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Redis Lua：原子校验幂等 + 扣减秒杀库存（与 DB 库存初始化对齐）。
 */
@Component
public class SeckillRedisSupport {

    public static final String STOCK_PREFIX = "seckill:stock:";
    public static final String IDEM_PREFIX = "seckill:idem:";
    public static final String RESULT_PREFIX = "seckill:result:";
    public static final String PAY_RESULT_PREFIX = "pay:result:";

    /**
     * KEYS[1]=stockKey KEYS[2]=idemKey ARGV[1]=qty
     * 返回：OK|DUPLICATE|NO_STOCK|NO_KEY
     */
    private static final String LUA = """
            local idem = KEYS[2]
            if redis.call('EXISTS', idem) == 1 then
              return 'DUPLICATE'
            end
            local stockKey = KEYS[1]
            local qty = tonumber(ARGV[1])
            local s = redis.call('GET', stockKey)
            if not s then
              return 'NO_KEY'
            end
            s = tonumber(s)
            if s < qty then
              return 'NO_STOCK'
            end
            redis.call('DECRBY', stockKey, qty)
            redis.call('SET', idem, '1')
            return 'OK'
            """;

    private final DefaultRedisScript<String> script = new DefaultRedisScript<>(LUA, String.class);

    private final StringRedisTemplate redis;

    public SeckillRedisSupport(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public String tryReserve(long productId, long userId, int quantity) {
        String stockKey = STOCK_PREFIX + productId;
        String idemKey = IDEM_PREFIX + userId + ":" + productId;
        return redis.execute(script, List.of(stockKey, idemKey), String.valueOf(quantity));
    }

    /** 消费失败时回补 Redis 库存并删除幂等键（尽力而为） */
    public void rollbackReserve(long productId, long userId, int quantity) {
        String stockKey = STOCK_PREFIX + productId;
        String idemKey = IDEM_PREFIX + userId + ":" + productId;
        redis.opsForValue().increment(stockKey, quantity);
        redis.delete(idemKey);
    }

    public void setOrderResult(String requestId, String orderIdJson) {
        redis.opsForValue().set(RESULT_PREFIX + requestId, orderIdJson, java.time.Duration.ofHours(24));
    }

    public String getOrderResult(String requestId) {
        return redis.opsForValue().get(RESULT_PREFIX + requestId);
    }

    public void initStock(long productId, int availableQty) {
        redis.opsForValue().set(STOCK_PREFIX + productId, String.valueOf(availableQty));
    }

    public void setPayResult(String payRequestId, String json) {
        redis.opsForValue().set(PAY_RESULT_PREFIX + payRequestId, json, java.time.Duration.ofHours(24));
    }

    public String getPayResult(String payRequestId) {
        return redis.opsForValue().get(PAY_RESULT_PREFIX + payRequestId);
    }
}
