package com.example.flashsale.inventory.web;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.inventory.InventoryMapper;
import com.example.flashsale.inventory.model.Inventory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryMapper inventoryMapper;

    public InventoryController(InventoryMapper inventoryMapper) {
        this.inventoryMapper = inventoryMapper;
    }

    @GetMapping("/{productId}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Inventory>> byProduct(@PathVariable long productId) {
        Inventory inv = inventoryMapper.findByProductId(productId);
        if (inv == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.ok(inv));
    }
}
