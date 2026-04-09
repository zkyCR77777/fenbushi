package com.example.flashsale.seckill;

import com.example.flashsale.product.ProductMapper;
import org.springframework.stereotype.Service;

/**
 * 秒杀：Redis 原子扣库存 + Kafka 异步落库（削峰）。
 */
@Service
public class SeckillSubmitService {

    private final SeckillRedisSupport seckillRedisSupport;
    private final SeckillOrderProducer seckillOrderProducer;
    private final ProductMapper productMapper;

    public SeckillSubmitService(
            SeckillRedisSupport seckillRedisSupport,
            SeckillOrderProducer seckillOrderProducer,
            ProductMapper productMapper) {
        this.seckillRedisSupport = seckillRedisSupport;
        this.seckillOrderProducer = seckillOrderProducer;
        this.productMapper = productMapper;
    }

    public SeckillSubmitResult tryEnqueue(long userId, long productId, int quantity) {
        if (productMapper.findById(productId) == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        String code = seckillRedisSupport.tryReserve(productId, userId, quantity);
        if (!"OK".equals(code)) {
            return SeckillSubmitResult.fail(code);
        }
        SeckillOrderMessage msg = SeckillOrderMessage.of(userId, productId, quantity);
        seckillOrderProducer.send(msg);
        return SeckillSubmitResult.ok(msg);
    }

    public String reserveErrorMessage(String code) {
        if (code == null) {
            return "业务错误";
        }
        return switch (code) {
            case "DUPLICATE" -> "请勿重复秒杀同一商品";
            case "NO_STOCK" -> "库存不足";
            case "NO_KEY" -> "秒杀库存未初始化";
            default -> "秒杀失败: " + code;
        };
    }
}
