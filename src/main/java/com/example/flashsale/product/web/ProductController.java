package com.example.flashsale.product.web;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.product.model.Product;
import com.example.flashsale.product.service.ProductDetailCacheService;
import com.example.flashsale.product.service.ProductSearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductMapper productMapper;
    private final ProductDetailCacheService productDetailCacheService;
    private final ObjectProvider<ProductSearchService> productSearchService;

    public ProductController(
            ProductMapper productMapper,
            ProductDetailCacheService productDetailCacheService,
            ObjectProvider<ProductSearchService> productSearchService) {
        this.productMapper = productMapper;
        this.productDetailCacheService = productDetailCacheService;
        this.productSearchService = productSearchService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Product>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(productMapper.listAll()));
    }

    /**
     * 商品搜索（Elasticsearch，作业三可选）。未启用 ES 时返回 503。
     */
    @GetMapping("/search")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Product>>> search(@RequestParam("q") String q) {
        ProductSearchService svc = productSearchService.getIfAvailable();
        if (svc == null) {
            return ResponseEntity.status(503).body(ApiResponse.fail(50300, "Elasticsearch 未启用（设置 app.elasticsearch.enabled=true）"));
        }
        return ResponseEntity.ok(ApiResponse.ok(svc.searchProducts(q)));
    }

    /**
     * 商品详情：走 Redis 缓存（穿透/击穿/雪崩策略见 {@link ProductDetailCacheService}）。
     */
    /** 仅匹配数字 id，避免与 <code>/search</code> 冲突 */
    @GetMapping("/{id:\\d+}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Product>> detail(@PathVariable long id) {
        Optional<Product> p = productDetailCacheService.findById(id);
        return p.map(product -> ResponseEntity.ok(ApiResponse.ok(product)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
