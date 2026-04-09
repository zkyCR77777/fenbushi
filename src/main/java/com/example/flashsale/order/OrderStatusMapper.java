package com.example.flashsale.order;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderStatusMapper {

    /**
     * TCC Try：乐观锁更新订单状态为 PENDING_PAYMENT。
     * 仅当当前状态为 CREATED 时更新成功。
     */
    @Update("UPDATE orders SET status = #{status}, version = version + 1 " +
            "WHERE id = #{orderId} AND user_id = #{userId} AND status = 'CREATED'")
    int updateStatusForPayment(@Param("orderId") long orderId,
                              @Param("userId") long userId,
                              @Param("status") String status);

    /**
     * TCC Confirm/Cancel：任意状态更新（仅本人）。
     */
    @Update("UPDATE orders SET status = #{status}, version = version + 1 " +
            "WHERE id = #{orderId} AND user_id = #{userId}")
    int updateStatusByUser(@Param("orderId") long orderId,
                           @Param("userId") long userId,
                           @Param("status") String status);
}
