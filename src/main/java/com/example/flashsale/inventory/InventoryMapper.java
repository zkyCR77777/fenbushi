package com.example.flashsale.inventory;

import com.example.flashsale.inventory.model.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryMapper {

    Inventory findByProductId(@Param("productId") long productId);

    /** 扣减成功返回 1，库存不足返回 0 */
    int decrementAvailable(@Param("productId") long productId, @Param("quantity") int quantity);
}
