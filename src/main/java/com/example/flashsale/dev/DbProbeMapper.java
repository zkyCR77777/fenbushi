package com.example.flashsale.dev;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 用于验证读写分离：只读事务走从库时 {@code @@read_only} 通常为 1（以实际复制配置为准）。
 */
@Mapper
public interface DbProbeMapper {

    @Select("SELECT @@hostname AS host, @@read_only AS readOnly")
    Map<String, Object> selectMysqlVars();
}
