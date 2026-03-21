package com.example.flashsale.product.web;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.product.model.Product;
import com.example.flashsale.product.service.ProductDetailCacheService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductMapper productMapper;
    private final ProductDetailCacheService productDetailCacheService;

    public ProductController(ProductMapper productMapper, ProductDetailCacheService productDetailCacheService) {
        this.productMapper = productMapper;
        this.productDetailCacheService = productDetailCacheService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Product>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(productMapper.listAll()));
    }

    /**
     * 商品详情：走 Redis 缓存（穿透/击穿/雪崩策略见 {@link ProductDetailCacheService}）。
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Product>> detail(@PathVariable long id) {
        Optional<Product> p = productDetailCacheService.findById(id);
        return p.map(product -> ResponseEntity.ok(ApiResponse.ok(product)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
