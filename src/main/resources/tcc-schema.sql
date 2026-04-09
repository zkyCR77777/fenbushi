-- TCC / 消息一致性 Outbox 表（事务发件箱）
-- 业务流程中，状态机：INIT -> CONFIRMING -> CONFIRMED / CANCELLING -> CANCELLED
-- TccScheduler 定时扫描 INIT 记录，推动 Confirm 或 Cancel

CREATE TABLE IF NOT EXISTS tcc_outbox (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    request_id VARCHAR(64) NOT NULL UNIQUE,
    xid VARCHAR(128) NOT NULL,
    action VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'INIT',
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    payload TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version INT NOT NULL DEFAULT 0,
    INDEX idx_status_action (status, action),
    INDEX idx_xid (xid)
);

-- TCC 参与者状态记录（子事务视角）
CREATE TABLE IF NOT EXISTS tcc_participant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    xid VARCHAR(128) NOT NULL,
    participant VARCHAR(64) NOT NULL,
    action VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'TRYING',
    payload TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_xid_participant (xid, participant)
);
