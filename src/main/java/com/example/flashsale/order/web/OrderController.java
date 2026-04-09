package com.example.flashsale.order.web;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.inventory.InventoryMapper;
import com.example.flashsale.order.OrderMapper;
import com.example.flashsale.order.dto.CreateOrderRequest;
import com.example.flashsale.order.model.Order;
import com.example.flashsale.order.snowflake.SnowflakeIdGenerator;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.seckill.SeckillOrderMessage;
import com.example.flashsale.seckill.SeckillRedisSupport;
import com.example.flashsale.seckill.SeckillSubmitResult;
import com.example.flashsale.seckill.SeckillSubmitService;
import com.example.flashsale.user.UserMapper;
import com.example.flashsale.user.model.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final SeckillSubmitService seckillSubmitService;
    private final SeckillRedisSupport seckillRedisSupport;
    private final InventoryMapper inventoryMapper;

    public OrderController(
            OrderMapper orderMapper,
            UserMapper userMapper,
            ProductMapper productMapper,
            SnowflakeIdGenerator snowflakeIdGenerator,
            SeckillSubmitService seckillSubmitService,
            SeckillRedisSupport seckillRedisSupport,
            InventoryMapper inventoryMapper) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.productMapper = productMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.seckillSubmitService = seckillSubmitService;
        this.seckillRedisSupport = seckillRedisSupport;
        this.inventoryMapper = inventoryMapper;
    }

    /**
     * 秒杀下单：Redis 扣库存 + Kafka 异步写库（Snowflake 订单号在消费者生成）。
     */
    @PostMapping("/seckill")
    @Transactional(readOnly = false)
    public ResponseEntity<ApiResponse<Map<String, Object>>> seckill(@Valid @RequestBody SeckillRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userMapper.findByUsername(auth.getName());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.fail(40100, "未登录"));
        }
        try {
            SeckillSubmitResult r = seckillSubmitService.tryEnqueue(user.getId(), request.getProductId(), request.getQuantity());
            if (!r.isSuccess()) {
                int code = switch (r.getErrorCode()) {
                    case "DUPLICATE" -> 40901;
                    case "NO_STOCK" -> 40902;
                    default -> 40900;
                };
                return ResponseEntity.status(409).body(ApiResponse.fail(
                        code,
                        seckillSubmitService.reserveErrorMessage(r.getErrorCode())));
            }
            SeckillOrderMessage msg = r.getMessage();
            return ResponseEntity.accepted().body(ApiResponse.ok(Map.of(
                    "requestId", msg.getRequestId(),
                    "status", "ACCEPTED",
                    "message", "已排队，请轮询 /api/v1/orders/result/{requestId}")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(40002, e.getMessage()));
        }
    }

    @GetMapping("/result/{requestId}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> seckillResult(@PathVariable String requestId) {
        String json = seckillRedisSupport.getOrderResult(requestId);
        if (json == null) {
            return ResponseEntity.status(202).body(ApiResponse.fail(20200, "处理中或请求不存在"));
        }
        return ResponseEntity.ok(ApiResponse.ok(Map.of("raw", json)));
    }

    @GetMapping("/{id:\\d+}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Order>> byId(@PathVariable long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userMapper.findByUsername(auth.getName());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.fail(40100, "未登录"));
        }
        Order o = orderMapper.findById(id);
        if (o == null) {
            return ResponseEntity.notFound().build();
        }
        if (o.getUserId() != user.getId()) {
            return ResponseEntity.status(403).body(ApiResponse.fail(40300, "无权查看该订单"));
        }
        return ResponseEntity.ok(ApiResponse.ok(o));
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
        order.setId(snowflakeIdGenerator.nextId());
        order.setUserId(user.getId());
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setStatus("CREATED");
        orderMapper.insert(order);
        int rows = inventoryMapper.decrementAvailable(request.getProductId(), request.getQuantity());
        if (rows == 0) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(40902, "库存不足"));
        }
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

    /** 秒杀请求体 */
    public static class SeckillRequest {
        @NotNull
        private Long productId;
        @NotNull
        @Min(1)
        private Integer quantity = 1;

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }
}
