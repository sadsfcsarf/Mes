package com.example.mes.system;

import com.example.mes.config.DatabaseMonitorConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.RuntimeMXBean;
import java.util.HashMap;
import java.util.Map;

/**
 * 系统监控控制器
 * 提供系统状态、数据库连接池状态等监控接口
 * 
 * @author System
 * @version 2.0.0
 */
@RestController
@RequestMapping("/api/system")
public class SystemMonitorController {

    private static final Logger logger = LoggerFactory.getLogger(SystemMonitorController.class);

    @Autowired
    private DatabaseMonitorConfig.DatabaseHealthIndicator databaseHealthIndicator;

    @Autowired
    private DatabaseMonitorConfig.ConnectionPoolMonitor connectionPoolMonitor;

    /**
     * 获取系统健康状态
     * GET /api/system/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getSystemHealth() {
        try {
            Map<String, Object> healthStatus = new HashMap<>();
            
            // 数据库健康状态
            Map<String, Object> dbHealth = databaseHealthIndicator.checkHealth();
            healthStatus.put("database", dbHealth);
            
            // JVM内存状态
            MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
            long usedMemory = memoryBean.getHeapMemoryUsage().getUsed();
            long maxMemory = memoryBean.getHeapMemoryUsage().getMax();
            double memoryUsage = maxMemory > 0 ? (double) usedMemory / maxMemory * 100 : 0;
            
            healthStatus.put("memory", Map.of(
                "used", formatBytes(usedMemory),
                "max", formatBytes(maxMemory),
                "usage", String.format("%.2f%%", memoryUsage),
                "status", memoryUsage > 80 ? "warning" : "healthy"
            ));
            
            // 系统运行时间
            RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
            long uptime = runtimeBean.getUptime();
            healthStatus.put("uptime", Map.of(
                "milliseconds", uptime,
                "formatted", formatUptime(uptime)
            ));
            
            // 整体状态
            String overallStatus = "healthy";
            String dbStatus = (String) dbHealth.get("status");
            if (!"UP".equals(dbStatus) || memoryUsage > 90) {
                overallStatus = "unhealthy";
            } else if (memoryUsage > 80) {
                overallStatus = "warning";
            }
            
            healthStatus.put("overall", Map.of(
                "status", overallStatus,
                "timestamp", System.currentTimeMillis()
            ));
            
            logger.debug("[系统监控] 系统健康状态查询完成");
            return ResponseEntity.ok(healthStatus);
            
        } catch (Exception e) {
            logger.error("[系统监控] 获取系统健康状态失败", e);
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "获取系统健康状态失败: " + e.getMessage()));
        }
    }

    /**
     * 获取数据库连接池状态
     * GET /api/system/database/pool
     */
    @GetMapping("/database/pool")
    public ResponseEntity<Map<String, Object>> getDatabasePoolStatus() {
        try {
            DatabaseMonitorConfig.ConnectionPoolMonitor.ConnectionPoolStatus status = 
                connectionPoolMonitor.getConnectionPoolStatus();
            
            Map<String, Object> poolStatus = new HashMap<>();
            poolStatus.put("connectionTime", status.getConnectionTime() + "ms");
            poolStatus.put("healthy", status.isHealthy());
            poolStatus.put("message", status.getMessage());
            
            // 状态评估
            String poolHealth = status.isHealthy() ? "healthy" : "warning";
            if (status.getConnectionTime() > 2000) {
                poolHealth = "critical";
            }
            
            poolStatus.put("health", poolHealth);
            poolStatus.put("timestamp", System.currentTimeMillis());
            
            logger.debug("[系统监控] 数据库连接池状态查询完成");
            return ResponseEntity.ok(poolStatus);
            
        } catch (Exception e) {
            logger.error("[系统监控] 获取数据库连接池状态失败", e);
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "获取数据库连接池状态失败: " + e.getMessage()));
        }
    }

    /**
     * 获取系统性能指标
     * GET /api/system/metrics
     */
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> getSystemMetrics() {
        try {
            Map<String, Object> metrics = new HashMap<>();
            
            // JVM信息
            RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
            MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
            
            Map<String, Object> jvmMetrics = new HashMap<>();
            jvmMetrics.put("version", System.getProperty("java.version"));
            jvmMetrics.put("vendor", System.getProperty("java.vendor"));
            jvmMetrics.put("uptime", formatUptime(runtimeBean.getUptime()));
            jvmMetrics.put("startTime", runtimeBean.getStartTime());
            
            // 内存使用情况
            Map<String, Object> memoryMetrics = new HashMap<>();
            memoryMetrics.put("heap", Map.of(
                "used", formatBytes(memoryBean.getHeapMemoryUsage().getUsed()),
                "committed", formatBytes(memoryBean.getHeapMemoryUsage().getCommitted()),
                "max", formatBytes(memoryBean.getHeapMemoryUsage().getMax())
            ));
            memoryMetrics.put("nonHeap", Map.of(
                "used", formatBytes(memoryBean.getNonHeapMemoryUsage().getUsed()),
                "committed", formatBytes(memoryBean.getNonHeapMemoryUsage().getCommitted()),
                "max", formatBytes(memoryBean.getNonHeapMemoryUsage().getMax())
            ));
            
            // 线程信息
            Map<String, Object> threadMetrics = new HashMap<>();
            threadMetrics.put("current", ManagementFactory.getThreadMXBean().getThreadCount());
            threadMetrics.put("peak", ManagementFactory.getThreadMXBean().getPeakThreadCount());
            threadMetrics.put("daemon", ManagementFactory.getThreadMXBean().getDaemonThreadCount());
            
            // 系统属性
            Map<String, Object> systemMetrics = new HashMap<>();
            systemMetrics.put("osName", System.getProperty("os.name"));
            systemMetrics.put("osVersion", System.getProperty("os.version"));
            systemMetrics.put("osArch", System.getProperty("os.arch"));
            systemMetrics.put("availableProcessors", Runtime.getRuntime().availableProcessors());
            
            metrics.put("jvm", jvmMetrics);
            metrics.put("memory", memoryMetrics);
            metrics.put("threads", threadMetrics);
            metrics.put("system", systemMetrics);
            metrics.put("timestamp", System.currentTimeMillis());
            
            logger.debug("[系统监控] 系统性能指标查询完成");
            return ResponseEntity.ok(metrics);
            
        } catch (Exception e) {
            logger.error("[系统监控] 获取系统性能指标失败", e);
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "获取系统性能指标失败: " + e.getMessage()));
        }
    }

    /**
     * 格式化字节数
     */
    private String formatBytes(long bytes) {
        if (bytes < 0) return "N/A";
        
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unitIndex = 0;
        double size = bytes;
        
        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }
        
        return String.format("%.2f %s", size, units[unitIndex]);
    }

    /**
     * 格式化运行时间
     */
    private String formatUptime(long uptimeMillis) {
        long seconds = uptimeMillis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return String.format("%d天 %d小时 %d分钟", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%d小时 %d分钟", hours, minutes % 60);
        } else if (minutes > 0) {
            return String.format("%d分钟 %d秒", minutes, seconds % 60);
        } else {
            return String.format("%d秒", seconds);
        }
    }
}