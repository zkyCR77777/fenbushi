package com.example.flashsale.seckill;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

/**
 * Kafka 异步建单消息体。
 */
public class SeckillOrderMessage {

    @JsonProperty("requestId")
    private String requestId;
    @JsonProperty("userId")
    private long userId;
    @JsonProperty("productId")
    private long productId;
    @JsonProperty("quantity")
    private int quantity;

    public SeckillOrderMessage() {
    }

    public SeckillOrderMessage(String requestId, long userId, long productId, int quantity) {
        this.requestId = requestId;
        this.userId = userId;
        this.productId = productId;
        this.quantity = quantity;
    }

    public static SeckillOrderMessage of(long userId, long productId, int quantity) {
        return new SeckillOrderMessage(UUID.randomUUID().toString(), userId, productId, quantity);
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
