package com.example.flashsale.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 读写分离：写库（主）与读库（从）JDBC 配置。
 */
@ConfigurationProperties(prefix = "app.datasource")
public class DatasourceRwProperties {

    private Node write = new Node();
    private Node read = new Node();

    public Node getWrite() {
        return write;
    }

    public void setWrite(Node write) {
        this.write = write;
    }

    public Node getRead() {
        return read;
    }

    public void setRead(Node read) {
        this.read = read;
    }

    public static class Node {
        /** JDBC URL，如 jdbc:mysql://localhost:3306/flash_sale?... */
        private String jdbcUrl;
        private String username = "root";
        private String password = "root";

        public String getJdbcUrl() {
            return jdbcUrl;
        }

        public void setJdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
