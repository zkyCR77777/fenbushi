package com.example.flashsale.product.search;

import com.example.flashsale.product.service.ProductSearchService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 应用启动后重建 ES 索引（作业演示：MySQL 数据同步到 ES）。
 */
@Component
@Order(20)
@ConditionalOnBean(ProductSearchService.class)
public class ElasticsearchIndexInitializer implements ApplicationRunner {

    private final ProductSearchService productSearchService;

    public ElasticsearchIndexInitializer(ProductSearchService productSearchService) {
        this.productSearchService = productSearchService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        productSearchService.reindexAll();
    }
}
