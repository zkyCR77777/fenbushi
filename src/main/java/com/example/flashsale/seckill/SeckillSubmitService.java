package com.example.flashsale.seckill;

import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.tcc.SeckillTccCoordinator;
import com.example.flashsale.tcc.TccOutboxMapper;
import com.example.flashsale.tcc.OutboxMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * 秒杀：Redis Lua 原子扣库存 + Outbox TCC 事务记录，异步 Confirm 落库。
 */
@Service
public class SeckillSubmitService {

    private static final Logger log = LoggerFactory.getLogger(SeckillSubmitService.class);

    private final SeckillRedisSupport seckillRedisSupport;
    private final SeckillOrderProducer seckillOrderProducer;
    private final ProductMapper productMapper;
    private final SeckillTccCoordinator tccCoordinator;
    private final TccOutboxMapper outboxMapper;

    public SeckillSubmitService(
            SeckillRedisSupport seckillRedisSupport,
            SeckillOrderProducer seckillOrderProducer,
            ProductMapper productMapper,
            SeckillTccCoordinator tccCoordinator,
            TccOutboxMapper outboxMapper) {
        this.seckillRedisSupport = seckillRedisSupport;
        this.seckillOrderProducer = seckillOrderProducer;
        this.productMapper = productMapper;
        this.tccCoordinator = tccCoordinator;
        this.outboxMapper = outboxMapper;
    }

    /**
     * 秒杀下单入口（TCC Try）。
     *
     * @return 成功返回 SeckillSubmitResult（含 requestId）；失败返回 fail（错误码 DUPLICATE/NO_STOCK/NO_KEY）
     */
    @Transactional
    public SeckillSubmitResult tryEnqueue(long userId, long productId, int quantity) {
        if (productMapper.findById(productId) == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        String requestId = UUID.randomUUID().toString();
        String xid = UUID.randomUUID().toString();
        String code = tccCoordinator.tryReserve(userId, productId, quantity, requestId, xid);
        if (!"OK".equals(code)) {
            return SeckillSubmitResult.fail(code);
        }
        return SeckillSubmitResult.ok(
                new SeckillOrderMessage(requestId, userId, productId, quantity));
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
