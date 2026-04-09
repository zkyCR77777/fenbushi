package com.example.flashsale.seckill;

/**
 * 秒杀入队结果：成功则携带 Kafka 消息（含 requestId）。
 */
public class SeckillSubmitResult {

    private final boolean success;
    private final String errorCode;
    private final SeckillOrderMessage message;

    private SeckillSubmitResult(boolean success, String errorCode, SeckillOrderMessage message) {
        this.success = success;
        this.errorCode = errorCode;
        this.message = message;
    }

    public static SeckillSubmitResult ok(SeckillOrderMessage message) {
        return new SeckillSubmitResult(true, null, message);
    }

    public static SeckillSubmitResult fail(String errorCode) {
        return new SeckillSubmitResult(false, errorCode, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public SeckillOrderMessage getMessage() {
        return message;
    }
}
