package com.example.flashsale.tcc;

import java.time.LocalDateTime;

public class OutboxMessage {

    private Long id;
    private String requestId;
    private String xid;
    private String action;
    private String status;
    private int retryCount;
    private int maxRetries;
    private String payload;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int version;

    public static final String STATUS_INIT = "INIT";
    public static final String STATUS_CONFIRMING = "CONFIRMING";
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_CANCELLING = "CANCELLING";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_DEAD = "DEAD";

    public static final String ACTION_SEC_KILL_TRY = "SEC_KILL_TRY";
    public static final String ACTION_SEC_KILL_CONFIRM = "SEC_KILL_CONFIRM";
    public static final String ACTION_SEC_KILL_CANCEL = "SEC_KILL_CANCEL";
    public static final String ACTION_ORDER_PAY = "ORDER_PAY_TRY";
    public static final String ACTION_ORDER_PAY_CONFIRM = "ORDER_PAY_CONFIRM";
    public static final String ACTION_ORDER_PAY_CANCEL = "ORDER_PAY_CANCEL";

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getXid() {
        return xid;
    }

    public void setXid(String xid) {
        this.xid = xid;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}
