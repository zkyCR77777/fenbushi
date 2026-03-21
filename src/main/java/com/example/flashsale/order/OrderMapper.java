package com.example.flashsale.order;

import com.example.flashsale.order.model.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderMapper {

    int insert(Order order);

    List<Order> listByUserId(@Param("userId") long userId);
}
