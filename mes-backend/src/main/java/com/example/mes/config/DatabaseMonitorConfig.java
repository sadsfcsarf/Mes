package com.example.mes.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * 数据库连接池监控配置
 * 提供连接池状态监控、健康检查和性能统计功能
 * 
 * @author System
 * @version 2.0.0
 */
@Configuration
@EnableScheduling
public class DatabaseMonitorConfig {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseMonitorConfig.class);

    /**
     * 数据库健康检查指示器
     */
    @Component
    public static class DatabaseHealthIndicator {

        @Autowired
        private DataSource dataSource;

        /**
         * 检查数据库健康状态
         */
        public Map<String, Object> checkHealth() {
            Map<String, Object> health = new HashMap<>();
            
            try {
                long startTime = System.currentTimeMillis();
                
                try (Connection connection = dataSource.getConnection()) {
                    // 执行简单查询测试连接
                    boolean isValid = connection.isValid(5); // 5秒超时
                    long responseTime = System.currentTimeMillis() - startTime;
                    
                    if (isValid && responseTime < 1000) { // 响应时间小于1秒认为健康
                        health.put("status", "UP");
                        health.put("database", "MySQL");
                        health.put("responseTime", responseTime + "ms");
                        health.put("message", "数据库连接正常");
                    } else {
                        health.put("status", "DOWN");
                        health.put("database", "MySQL");
                        health.put("responseTime", responseTime + "ms");
                        health.put("message", isValid ? "数据库响应缓慢" : "数据库连接无效");
                    }
                    
                    health.put("timestamp", System.currentTimeMillis());
                }
                
            } catch (SQLException e) {
                logger.error("[数据库健康检查] 检查失败", e);
                health.put("status", "DOWN");
                health.put("error", e.getMessage());
                health.put("timestamp", System.currentTimeMillis());
            }
            
            return health;
        }
    }

    /**
     * 连接池监控器（简化版本）
     */
    @Component
    public static class ConnectionPoolMonitor {

        private static final Logger logger = LoggerFactory.getLogger(ConnectionPoolMonitor.class);

        @Autowired
        private DataSource dataSource;

        /**
         * 定期监控连接池状态 - 每5分钟执行一次
         */
        @Scheduled(fixedRate = 300000)
        public void monitorConnectionPool() {
            try {
                long startTime = System.currentTimeMillis();
                
                // 测试连接获取性能
                try (Connection connection = dataSource.getConnection()) {
                    long connectionTime = System.currentTimeMillis() - startTime;
                    
                    logger.info("[连接池监控] 连接获取时间: {}ms", connectionTime);
                    
                    // 连接获取时间告警
                    if (connectionTime > 1000) {
                        logger.warn("[连接池告警] 连接获取时间过长: {}ms，可能存在连接池不足问题", connectionTime);
                    }
                }
                
            } catch (Exception e) {
                logger.error("[连接池监控] 获取连接失败", e);
            }
        }

        /**
         * 获取连接池状态信息（简化版本）
         */
        public ConnectionPoolStatus getConnectionPoolStatus() {
            ConnectionPoolStatus status = new ConnectionPoolStatus();
            
            try {
                long startTime = System.currentTimeMillis();
                
                try (Connection connection = dataSource.getConnection()) {
                    long connectionTime = System.currentTimeMillis() - startTime;
                    
                    status.setConnectionTime(connectionTime);
                    status.setHealthy(connectionTime < 1000);
                    status.setMessage(connectionTime < 1000 ? "连接池状态正常" : "连接获取缓慢");
                }
                
            } catch (Exception e) {
                logger.error("[连接池监控] 获取连接池状态失败", e);
                status.setHealthy(false);
                status.setMessage("连接池异常: " + e.getMessage());
            }
            
            return status;
        }

        /**
         * 连接池状态数据类（简化版本）
         */
        public static class ConnectionPoolStatus {
            private long connectionTime;
            private boolean healthy;
            private String message;

            // Getters and Setters
            public long getConnectionTime() { return connectionTime; }
            public void setConnectionTime(long connectionTime) { this.connectionTime = connectionTime; }

            public boolean isHealthy() { return healthy; }
            public void setHealthy(boolean healthy) { this.healthy = healthy; }

            public String getMessage() { return message; }
            public void setMessage(String message) { this.message = message; }
        }
    }

    /**
     * 数据库性能监控器
     */
    @Component
    public static class DatabasePerformanceMonitor {

        private static final Logger logger = LoggerFactory.getLogger(DatabasePerformanceMonitor.class);

        @Autowired
        private DataSource dataSource;

        /**
         * 定期检查数据库性能 - 每10分钟执行一次
         */
        @Scheduled(fixedRate = 600000)
        public void checkDatabasePerformance() {
            try {
                long startTime = System.currentTimeMillis();
                
                try (Connection connection = dataSource.getConnection()) {
                    // 测试连接获取时间
                    long connectionTime = System.currentTimeMillis() - startTime;
                    
                    // 测试简单查询性能
                    startTime = System.currentTimeMillis();
                    boolean isValid = connection.isValid(10);
                    long queryTime = System.currentTimeMillis() - startTime;
                    
                    logger.info("[数据库性能] 连接获取时间: {}ms, 查询响应时间: {}ms, 连接有效: {}", 
                        connectionTime, queryTime, isValid);
                    
                    // 性能告警
                    if (connectionTime > 1000) {
                        logger.warn("[数据库性能告警] 连接获取时间过长: {}ms", connectionTime);
                    }
                    
                    if (queryTime > 500) {
                        logger.warn("[数据库性能告警] 查询响应时间过长: {}ms", queryTime);
                    }
                }
                
            } catch (Exception e) {
                logger.error("[数据库性能监控] 性能检查失败", e);
            }
        }
    }
}