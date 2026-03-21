package com.example.flashsale.order.web;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.order.OrderMapper;
import com.example.flashsale.order.dto.CreateOrderRequest;
import com.example.flashsale.order.model.Order;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.user.UserMapper;
import com.example.flashsale.user.model.User;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;

    public OrderController(OrderMapper orderMapper, UserMapper userMapper, ProductMapper productMapper) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.productMapper = productMapper;
    }

    @PostMapping
    @Transactional(readOnly = false)
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CreateOrderRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userMapper.findByUsername(auth.getName());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.fail(40100, "未登录"));
        }
        if (productMapper.findById(request.getProductId()) == null) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(40002, "商品不存在"));
        }
        Order order = new Order();
        order.setUserId(user.getId());
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setStatus("CREATED");
        orderMapper.insert(order);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("orderId", order.getId(), "status", order.getStatus())));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Order>>> myOrders() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userMapper.findByUsername(auth.getName());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.fail(40100, "未登录"));
        }
        return ResponseEntity.ok(ApiResponse.ok(orderMapper.listByUserId(user.getId())));
    }
}
