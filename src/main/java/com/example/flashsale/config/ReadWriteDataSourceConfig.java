package com.example.flashsale.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * 手动注册主从数据源与路由；关闭 Spring Boot 单数据源自动配置，避免与 {@code app.datasource.*} 冲突。
 */
@Configuration
@EnableConfigurationProperties(DatasourceRwProperties.class)
public class ReadWriteDataSourceConfig {

    @Bean
    @Primary
    public DataSource routingDataSource(DatasourceRwProperties props) {
        HikariDataSource writeDs = buildHikari(props.getWrite(), "write");
        HikariDataSource readDs = buildHikari(props.getRead(), "read");

        ReadWriteRoutingDataSource routing = new ReadWriteRoutingDataSource();
        Map<Object, Object> targets = new HashMap<>();
        targets.put(ReadWriteRoutingDataSource.WRITE_KEY, writeDs);
        targets.put(ReadWriteRoutingDataSource.READ_KEY, readDs);
        routing.setTargetDataSources(targets);
        routing.setDefaultTargetDataSource(writeDs);
        routing.afterPropertiesSet();

        return new LazyConnectionDataSourceProxy(routing);
    }

    private static HikariDataSource buildHikari(DatasourceRwProperties.Node node, String role) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(node.getJdbcUrl());
        ds.setUsername(node.getUsername());
        ds.setPassword(node.getPassword());
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setMaximumPoolSize(10);
        ds.setPoolName("flash-sale-" + role);
        return ds;
    }
}
