package com.example.flashsale.tcc;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface TccOutboxMapper {

    int insert(OutboxMessage msg);

    @Select("SELECT id, request_id AS requestId, xid, action, status, retry_count AS retryCount, " +
            "max_retries AS maxRetries, payload, created_at AS createdAt, updated_at AS updatedAt, version " +
            "FROM tcc_outbox WHERE status = #{status} AND action = #{action} ORDER BY id ASC LIMIT #{limit}")
    List<OutboxMessage> findPendingByAction(@Param("status") String status,
                                            @Param("action") String action,
                                            @Param("limit") int limit);

    @Update("UPDATE tcc_outbox SET status = #{status}, retry_count = retry_count + 1, " +
            "updated_at = CURRENT_TIMESTAMP, version = version + 1 WHERE id = #{id}")
    int updateStatus(@Param("id") long id, @Param("status") String status);

    @Update("UPDATE tcc_outbox SET status = #{status}, updated_at = CURRENT_TIMESTAMP, " +
            "version = version + 1 WHERE id = #{id} AND version = #{version}")
    int updateStatusOptimistic(@Param("id") long id, @Param("status") String status, @Param("version") int version);

    @Select("SELECT id, request_id AS requestId, xid, action, status, retry_count AS retryCount, " +
            "max_retries AS maxRetries, payload, created_at AS createdAt, updated_at AS updatedAt, version " +
            "FROM tcc_outbox WHERE xid = #{xid}")
    List<OutboxMessage> findByXid(@Param("xid") String xid);
}
