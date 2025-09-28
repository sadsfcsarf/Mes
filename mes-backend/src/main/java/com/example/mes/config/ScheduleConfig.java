package com.example.mes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 定时任务配置
 * 
 * 功能特性：
 * 1. 定期清理过期的JWT会话
 * 2. 清理过期的请求计数器
 * 3. 系统性能监控和优化
 * 4. 安全日志统计
 * 
 * @author MES System
 * @version 2.0
 */
@Configuration
@EnableScheduling
public class ScheduleConfig {

    @Autowired
    private com.example.mes.security.JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 每5分钟清理一次过期会话和令牌
     */
    @Scheduled(fixedRate = 300000) // 5分钟 = 300,000毫秒
    public void cleanupExpiredSessions() {
        try {
            jwtAuthenticationFilter.performPeriodicCleanup();
        } catch (Exception e) {
            System.err.println("定时清理任务执行失败: " + e.getMessage());
        }
    }

    /**
     * 每小时输出系统状态统计
     */
    @Scheduled(fixedRate = 3600000) // 1小时 = 3,600,000毫秒
    public void logSystemStats() {
        try {
            // 这里可以添加系统状态统计逻辑
            System.out.println("=== 系统状态统计 ===");
            System.out.println("时间: " + java.time.LocalDateTime.now());
            System.out.println("JVM内存使用: " + 
                (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024 / 1024 + " MB");
            System.out.println("==================");
        } catch (Exception e) {
            System.err.println("系统状态统计失败: " + e.getMessage());
        }
    }
}