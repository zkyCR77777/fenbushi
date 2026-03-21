package com.example.flashsale.config;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 根据当前事务是否 {@code readOnly} 选择数据源：
 * <ul>
 *   <li>只读事务 → 读库（从库）</li>
 *   <li>非只读或未开事务时首次取 JDBC 连接 → 写库（主库，亦为默认）</li>
 * </ul>
 * 需配合 {@link org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy}
 * 延迟拿连接，以便事务属性已生效后再路由。
 */
public class ReadWriteRoutingDataSource extends AbstractRoutingDataSource {

    public static final String WRITE_KEY = "write";
    public static final String READ_KEY = "read";

    @Override
    protected Object determineCurrentLookupKey() {
        return TransactionSynchronizationManager.isCurrentTransactionReadOnly() ? READ_KEY : WRITE_KEY;
    }
}
