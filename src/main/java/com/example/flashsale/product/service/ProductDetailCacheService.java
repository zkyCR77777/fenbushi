package com.example.flashsale.product.service;

import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.product.model.Product;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 商品详情页缓存（Redis），并演示三类典型问题与对策：
 * <ul>
 *   <li><b>缓存穿透</b>：恶意/大量查询不存在 ID → 对「空结果」也写入短 TTL 占位（空值缓存），避免打穿 DB。</li>
 *   <li><b>缓存击穿</b>：热点 key 过期瞬间大量请求 → 使用分布式锁（SET NX EX），仅一个线程回源，其它自旋读缓存。</li>
 *   <li><b>缓存雪崩</b>：大量 key 同时过期 → 在基础 TTL 上增加随机抖动，分散过期时间。</li>
 * </ul>
 */
@Service
public class ProductDetailCacheService {

    private static final Logger log = LoggerFactory.getLogger(ProductDetailCacheService.class);

    /** 与正常 JSON 不会冲突的占位串，表示「数据库中不存在该商品」 */
    public static final String NULL_PLACEHOLDER = "__CACHE_NULL__";

    private static final String CACHE_KEY_PREFIX = "product:detail:";
    private static final String LOCK_KEY_PREFIX = "lock:product:detail:";

    private final ProductMapper productMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    private final int ttlBaseSeconds;
    private final int ttlJitterSeconds;
    private final int nullTtlSeconds;
    private final int lockTtlSeconds;

    public ProductDetailCacheService(
            ProductMapper productMapper,
            StringRedisTemplate stringRedisTemplate,
            @Qualifier("redisObjectMapper") ObjectMapper redisObjectMapper,
            @Value("${cache.product-detail.ttl-base-seconds:300}") int ttlBaseSeconds,
            @Value("${cache.product-detail.ttl-jitter-seconds:120}") int ttlJitterSeconds,
            @Value("${cache.product-detail.null-ttl-seconds:60}") int nullTtlSeconds,
            @Value("${cache.product-detail.lock-ttl-seconds:10}") int lockTtlSeconds) {
        this.productMapper = productMapper;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = redisObjectMapper;
        this.ttlBaseSeconds = ttlBaseSeconds;
        this.ttlJitterSeconds = ttlJitterSeconds;
        this.nullTtlSeconds = nullTtlSeconds;
        this.lockTtlSeconds = lockTtlSeconds;
    }

    /**
     * 查询商品详情（带缓存）。Redis 不可用时回退为直接查库。
     */
    @Transactional(readOnly = true)
    public Optional<Product> findById(long id) {
        try {
            return findByIdWithCache(id);
        } catch (Exception e) {
            log.warn("Redis 不可用，回退直连数据库: id={}", id, e);
            return Optional.ofNullable(productMapper.findById(id));
        }
    }

    private Optional<Product> findByIdWithCache(long id) throws JsonProcessingException, InterruptedException {
        String cacheKey = CACHE_KEY_PREFIX + id;
        String lockKey = LOCK_KEY_PREFIX + id;

        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return decodeCacheValue(cached);
        }

        Boolean locked = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", Duration.ofSeconds(lockTtlSeconds));

        if (Boolean.TRUE.equals(locked)) {
            try {
                // 双重检查（Double-check），减少重复回源
                cached = stringRedisTemplate.opsForValue().get(cacheKey);
                if (cached != null) {
                    return decodeCacheValue(cached);
                }
                Product fromDb = productMapper.findById(id);
                if (fromDb == null) {
                    // 缓存穿透：空值短 TTL
                    stringRedisTemplate.opsForValue()
                            .set(cacheKey, NULL_PLACEHOLDER, Duration.ofSeconds(nullTtlSeconds));
                    return Optional.empty();
                }
                String json = objectMapper.writeValueAsString(fromDb);
                Duration ttl = productTtlWithJitter();
                stringRedisTemplate.opsForValue().set(cacheKey, json, ttl);
                return Optional.of(fromDb);
            } finally {
                stringRedisTemplate.delete(lockKey);
            }
        }

        // 未拿到锁：其它实例/线程正在回源，自旋等待缓存被填充（缓存击穿）
        for (int i = 0; i < 50; i++) {
            Thread.sleep(20);
            cached = stringRedisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return decodeCacheValue(cached);
            }
        }

        // 极端情况：锁持有者过慢或失败，兜底查库（避免长时间阻塞）
        log.debug("等待缓存填充超时，兜底查询数据库: id={}", id);
        return Optional.ofNullable(productMapper.findById(id));
    }

    private Duration productTtlWithJitter() {
        int jitter = ttlJitterSeconds <= 0 ? 0 : ThreadLocalRandom.current().nextInt(ttlJitterSeconds + 1);
        return Duration.ofSeconds((long) ttlBaseSeconds + jitter);
    }

    private Optional<Product> decodeCacheValue(String cached) throws JsonProcessingException {
        if (NULL_PLACEHOLDER.equals(cached)) {
            return Optional.empty();
        }
        return Optional.of(objectMapper.readValue(cached, Product.class));
    }
}
