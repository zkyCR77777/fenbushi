package com.example.flashsale.order.pay;

import com.example.flashsale.common.ApiResponse;
import com.example.flashsale.order.OrderMapper;
import com.example.flashsale.order.model.Order;
import com.example.flashsale.seckill.SeckillRedisSupport;
import com.example.flashsale.user.UserMapper;
import com.example.flashsale.user.model.User;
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

import java.util.Map;

/**
 * 订单支付接口（TCC 事务一致性）。
 */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderPayController {

    private final OrderPayService orderPayService;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final SeckillRedisSupport redisSupport;

    public OrderPayController(
            OrderPayService orderPayService,
            OrderMapper orderMapper,
            UserMapper userMapper,
            SeckillRedisSupport redisSupport) {
        this.orderPayService = orderPayService;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.redisSupport = redisSupport;
    }

    /**
     * 发起支付（TCC Try：乐观锁锁定订单状态）。
     * 成功后返回 payRequestId，轮询 /result/pay/{payRequestId} 等待结果。
     */
    @PostMapping("/{orderId}/pay")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> pay(@PathVariable long orderId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userMapper.findByUsername(auth.getName());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.fail(40100, "未登录"));
        }
        String payRequestId = orderPayService.tryPay(orderId, user.getId());
        if (payRequestId == null) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(40001, "无法发起支付"));
        }
        return ResponseEntity.accepted().body(ApiResponse.ok(Map.of(
                "payRequestId", payRequestId,
                "status", "PENDING_PAYMENT")));
    }

    /**
     * 支付结果轮询
     */
    @GetMapping("/result/pay/{payRequestId}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> payResult(@PathVariable String payRequestId) {
        String json = redisSupport.getPayResult(payRequestId);
        if (json == null) {
            return ResponseEntity.status(202).body(ApiResponse.fail(20200, "支付处理中"));
        }
        return ResponseEntity.ok(ApiResponse.ok(Map.of("raw", json)));
    }

    public static class PayCallbackRequest {
        @NotNull
        private Boolean success;
        private String transactionId;

        public Boolean getSuccess() {
            return success;
        }

        public void setSuccess(Boolean success) {
            this.success = success;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public void setTransactionId(String transactionId) {
            this.transactionId = transactionId;
        }
    }

    /**
     * 模拟支付回调（TCC Confirm/Cancel：外部支付系统回调后触发）。
     * 实际项目中此接口由第三方支付平台回调，此处用于演示事务闭环。
     */
    @PostMapping("/{orderId}/pay/callback")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> payCallback(
            @PathVariable long orderId,
            @RequestBody PayCallbackRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userMapper.findByUsername(auth.getName());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.fail(40100, "未登录"));
        }
        Order order = orderMapper.findById(orderId);
        if (order == null || order.getUserId() != user.getId()) {
            return ResponseEntity.status(404).body(ApiResponse.fail(40400, "订单不存在"));
        }
        if (!com.example.flashsale.tcc.OrderPayTccCoordinator.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(40003, "订单状态不是待支付"));
        }
        if (Boolean.TRUE.equals(request.getSuccess())) {
            orderPayService.confirmPaySync(orderId, user.getId());
            return ResponseEntity.ok(ApiResponse.ok(Map.of("orderId", orderId, "status", "PAID")));
        } else {
            orderPayService.cancelPay("", "", orderId, user.getId());
            return ResponseEntity.ok(ApiResponse.ok(Map.of("orderId", orderId, "status", "CREATED")));
        }
    }
}
