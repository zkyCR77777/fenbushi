package com.example.flashsale.inventory;

import com.example.flashsale.inventory.model.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryMapper {

    Inventory findByProductId(@Param("productId") long productId);
}
