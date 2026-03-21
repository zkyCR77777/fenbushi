package com.example.flashsale.dev;

import com.example.flashsale.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 作业三：验证 MySQL 读写分离路由（配合 Docker 主从时，read 与 write 的 host/readOnly 通常不同）。
 */
@RestController
@RequestMapping("/api/v1/dev")
public class DevController {

    private final DbProbeMapper dbProbeMapper;

    public DevController(DbProbeMapper dbProbeMapper) {
        this.dbProbeMapper = dbProbeMapper;
    }

    @GetMapping("/db-routing/read")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> probeRead() {
        return ResponseEntity.ok(ApiResponse.ok(dbProbeMapper.selectMysqlVars()));
    }

    @GetMapping("/db-routing/write")
    @Transactional(readOnly = false)
    public ResponseEntity<ApiResponse<Map<String, Object>>> probeWrite() {
        return ResponseEntity.ok(ApiResponse.ok(dbProbeMapper.selectMysqlVars()));
    }
}
