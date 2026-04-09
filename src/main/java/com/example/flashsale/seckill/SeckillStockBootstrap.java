package com.example.flashsale.seckill;

import com.example.flashsale.inventory.InventoryMapper;
import com.example.flashsale.inventory.model.Inventory;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.product.model.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 将 DB 可售库存同步到 Redis 秒杀库存键（启动时执行）。
 */
@Component
@Order(5)
public class SeckillStockBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeckillStockBootstrap.class);

    private final ProductMapper productMapper;
    private final InventoryMapper inventoryMapper;
    private final SeckillRedisSupport seckillRedisSupport;

    public SeckillStockBootstrap(
            ProductMapper productMapper,
            InventoryMapper inventoryMapper,
            SeckillRedisSupport seckillRedisSupport) {
        this.productMapper = productMapper;
        this.inventoryMapper = inventoryMapper;
        this.seckillRedisSupport = seckillRedisSupport;
    }

    @Override
    @Transactional(readOnly = true)
    public void run(ApplicationArguments args) {
        List<Product> products = productMapper.listAll();
        for (Product p : products) {
            Inventory inv = inventoryMapper.findByProductId(p.getId());
            if (inv != null) {
                seckillRedisSupport.initStock(p.getId(), inv.getAvailableQty());
                log.info("秒杀 Redis 库存初始化 productId={} qty={}", p.getId(), inv.getAvailableQty());
            }
        }
    }
}
