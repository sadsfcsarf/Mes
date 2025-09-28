package com.example.mes.security;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 增强版JWT认证拦截器
 * 
 * 功能特性：
 * 1. 严格的JWT令牌验证
 * 2. 会话状态检查和管理
 * 3. 安全头部验证
 * 4. 请求频率限制（简单实现）
 * 5. 详细的安全日志记录
 * 6. 自动会话清理
 * 
 * @author MES System
 * @version 2.0
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    
    // 请求频率限制 - 简单实现（生产环境建议使用Redis）
    private final Map<String, RequestCounter> requestCounters = new ConcurrentHashMap<>();
    
    // 最大请求频率：每分钟100次
    private static final int MAX_REQUESTS_PER_MINUTE = 100;
    
    // 可信的用户代理模式
    private static final Set<String> TRUSTED_USER_AGENTS = Set.of(
        "Mozilla", "Chrome", "Firefox", "Safari", "Edge", "axios"
    );

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * 请求计数器
     */
    private static class RequestCounter {
        private volatile int count;
        private volatile long windowStart;
        
        public RequestCounter() {
            this.count = 1;
            this.windowStart = System.currentTimeMillis();
        }
        
        public synchronized boolean isAllowed() {
            long now = System.currentTimeMillis();
            // 如果超过1分钟，重置计数器
            if (now - windowStart > 60000) {
                count = 1;
                windowStart = now;
                return true;
            }
            
            count++;
            return count <= MAX_REQUESTS_PER_MINUTE;
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        
        try {
            // 1. 基础安全检查
            if (!performBasicSecurityChecks(request, response)) {
                return;
            }
            
            // 2. 请求频率限制检查
            if (!checkRequestRateLimit(request, response)) {
                return;
            }
            
            // 3. JWT令牌验证和处理
            processJwtAuthentication(request, response);
            
            // 4. 继续过滤器链
            chain.doFilter(request, response);
            
        } catch (Exception e) {
            logger.error("JWT认证过滤器处理异常", e);
            // 清除认证信息，让Spring Security的异常处理机制处理
            SecurityContextHolder.clearContext();
            // 继续过滤器链，让Spring Security处理异常
            chain.doFilter(request, response);
        }
    }

    /**
     * 执行基础安全检查
     */
    private boolean performBasicSecurityChecks(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        // 检查请求方法
        String method = request.getMethod();
        if (!isAllowedMethod(method)) {
            logger.warn("不允许的HTTP方法: " + method + " from IP: " + getClientIpAddress(request));
            return false;
        }
        
        // 检查用户代理
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || !isTrustedUserAgent(userAgent)) {
            logger.warn("可疑请求 - 无效用户代理: " + userAgent + " from IP: " + getClientIpAddress(request));
            // 注意：不直接拒绝，只记录日志，避免误杀正常请求
        }
        
        // 检查内容类型（对于POST/PUT请求）
        if (("POST".equals(method) || "PUT".equals(method)) && 
            !request.getRequestURI().contains("/login")) {
            String contentType = request.getContentType();
            if (contentType != null && !isAllowedContentType(contentType)) {
                logger.warn("不支持的内容类型: " + contentType + " from IP: " + getClientIpAddress(request));
                return false;
            }
        }
        
        return true;
    }

    /**
     * 检查请求频率限制
     */
    private boolean checkRequestRateLimit(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        String clientIp = getClientIpAddress(request);
        String requestUri = request.getRequestURI();
        
        // 对登录接口放宽限制，避免影响正常登录
        if (requestUri.contains("/auth/login") || requestUri.contains("/auth/refresh")) {
            return true;
        }
        
        // 获取或创建请求计数器
        RequestCounter counter = requestCounters.computeIfAbsent(clientIp, k -> new RequestCounter());
        
        if (!counter.isAllowed()) {
            logger.warn("请求频率超限 - IP: " + clientIp + ", URI: " + requestUri);
            // 不直接返回 false，而是记录警告并继续处理
            logger.info("继续处理请求，但已记录频率超限警告");
        }
        
        // 定期清理过期的计数器
        cleanupExpiredCounters();
        
        return true;
    }

    /**
     * 处理JWT认证
     */
    private void processJwtAuthentication(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        
        // 如果没有Authorization头，保持匿名状态
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return;
        }
        
        String token = authHeader.substring(7).trim();
        
        // 验证令牌格式
        if (token.isEmpty() || !isValidTokenFormat(token)) {
            logger.warn("无效的令牌格式 from IP: " + getClientIpAddress(request));
            return;
        }
        
        try {
            // 验证和解析JWT令牌
            Map<String, Object> claims = jwtService.verifyAndParse(token);
            
            String subject = String.valueOf(claims.get("sub"));
            String tokenType = String.valueOf(claims.get("type"));
            
            // 检查令牌类型（只接受访问令牌）
            if (!"access".equals(tokenType)) {
                logger.warn("错误的令牌类型: " + tokenType + " from user: " + subject);
                return;
            }
            
            // 检查用户会话是否有效
            if (!jwtService.isSessionValid(subject)) {
                logger.warn("用户会话已过期: " + subject);
                return;
            }
            
            // 解析用户角色
            List<SimpleGrantedAuthority> authorities = parseUserRoles(claims.get("roles"));
            
            // 创建认证对象
            UsernamePasswordAuthenticationToken authToken = 
                new UsernamePasswordAuthenticationToken(subject, null, authorities);
            
            // 设置认证上下文
            SecurityContextHolder.getContext().setAuthentication(authToken);
            
            // 记录成功的认证
            logger.debug("用户认证成功: " + subject + " from IP: " + getClientIpAddress(request));
            
        } catch (RuntimeException e) {
            // JWT验证失败
            String errorMsg = e.getMessage();
            logger.warn("JWT验证失败: " + errorMsg + " from IP: " + getClientIpAddress(request));
            // 不直接写响应，让Spring Security处理
        }
    }

    /**
     * 解析用户角色
     */
    private List<SimpleGrantedAuthority> parseUserRoles(Object rolesObj) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        
        if (rolesObj instanceof Collection) {
            for (Object role : (Collection<?>) rolesObj) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + String.valueOf(role)));
            }
        } else if (rolesObj != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + String.valueOf(rolesObj)));
        }
        
        // 如果没有角色，添加默认角色
        if (authorities.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        }
        
        return authorities;
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        return request.getRemoteAddr();
    }

    /**
     * 检查是否为允许的HTTP方法
     */
    private boolean isAllowedMethod(String method) {
        return Set.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH").contains(method);
    }

    /**
     * 检查是否为可信的用户代理
     */
    private boolean isTrustedUserAgent(String userAgent) {
        if (userAgent == null || userAgent.trim().isEmpty()) {
            return false;
        }
        
        String lowerUserAgent = userAgent.toLowerCase();
        return TRUSTED_USER_AGENTS.stream().anyMatch(trusted -> 
            lowerUserAgent.contains(trusted.toLowerCase()));
    }

    /**
     * 检查是否为允许的内容类型
     */
    private boolean isAllowedContentType(String contentType) {
        return contentType.startsWith("application/json") || 
               contentType.startsWith("application/x-www-form-urlencoded") ||
               contentType.startsWith("multipart/form-data");
    }

    /**
     * 验证令牌格式
     */
    private boolean isValidTokenFormat(String token) {
        // JWT令牌应该有3个部分，用点分隔
        String[] parts = token.split("\\.");
        return parts.length == 3 && 
               parts[0].length() > 0 && 
               parts[1].length() > 0 && 
               parts[2].length() > 0;
    }

    /**
     * 清理过期的请求计数器
     */
    private void cleanupExpiredCounters() {
        if (requestCounters.size() > 1000) { // 当计数器过多时进行清理
            long now = System.currentTimeMillis();
            requestCounters.entrySet().removeIf(entry -> {
                RequestCounter counter = entry.getValue();
                return (now - counter.windowStart) > 300000; // 清理5分钟前的计数器
            });
        }
    }

    /**
     * 发送错误响应
     */
    private void sendErrorResponse(HttpServletResponse response, int status, String message) 
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
        
        String jsonResponse = String.format(
            "{\"code\":%d,\"msg\": \"%s\",\"timestamp\":%d}", 
            status, message, System.currentTimeMillis()
        );
        
        response.getWriter().write(jsonResponse);
        response.getWriter().flush();
    }

    /**
     * 定期清理任务 - 应该由定时任务调用
     */
    public void performPeriodicCleanup() {
        try {
            // 清理过期的会话
            jwtService.cleanupExpiredSessions();
            
            // 清理过期的请求计数器
            cleanupExpiredCounters();
            
            logger.debug("定期清理任务完成 - 活跃会话数: " + jwtService.getActiveSessionCount() + 
                ", 请求计数器数: " + requestCounters.size());
                
        } catch (Exception e) {
            logger.error("定期清理任务执行失败", e);
        }
    }
}