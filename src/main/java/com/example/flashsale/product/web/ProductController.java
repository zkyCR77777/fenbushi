package com.example.flashsale.product.web;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.product.model.Product;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductMapper productMapper;

    public ProductController(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Product>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(productMapper.listAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Product>> detail(@PathVariable long id) {
        Product p = productMapper.findById(id);
        if (p == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.ok(p));
    }
}
