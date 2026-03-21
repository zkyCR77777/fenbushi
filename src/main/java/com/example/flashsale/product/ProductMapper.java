package com.example.flashsale.product;

import com.example.flashsale.product.model.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {

    List<Product> listAll();

    Product findById(@Param("id") long id);
}
