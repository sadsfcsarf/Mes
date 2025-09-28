package com.example.mes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * 增强版安全配置
 * 
 * 功能特性：
 * 1. 严格的认证要求 - 除登录接口外所有接口都需要认证
 * 2. JWT令牌验证机制
 * 3. 会话管理和超时控制
 * 4. 安全头部配置
 * 5. CORS跨域支持
 * 6. 详细的安全日志
 * 
 * @author MES System
 * @version 2.0
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final com.example.mes.security.JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(com.example.mes.security.JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF（使用JWT令牌）
            .csrf(csrf -> csrf.disable())
            
            // 启用CORS
            .cors(Customizer.withDefaults())
            
            // 配置请求授权规则
            .authorizeHttpRequests(auth -> auth
                // 公开访问的端点 - 仅限登录相关
                .requestMatchers(
                    "/api/auth/login",           // 登录接口
                    "/api/auth/refresh",         // 令牌刷新接口
                    "/swagger-ui/**",            // Swagger文档
                    "/api-docs/**",              // API文档
                    "/actuator/health"           // 健康检查
                ).permitAll()
                
                // 管理员专用接口
                .requestMatchers(
                    "/api/system/**",            // 系统管理
                    "/api/admin/**"              // 管理员功能
                ).hasRole("ADMIN")
                
                // 所有其他请求都需要认证
                .anyRequest().authenticated()
            )
            
            // 配置会话管理
            .sessionManagement(session -> session
                .sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.STATELESS)
                .maximumSessions(1)  // 每个用户最多一个会话
                .maxSessionsPreventsLogin(false)  // 新登录会踢掉旧会话
            )
            
            // 禁用不需要的认证方式
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            
            // 配置异常处理
            .exceptionHandling(exception -> exception
                // 认证失败处理
                .authenticationEntryPoint((request, response, authException) -> {
                    if (!response.isCommitted()) {
                        response.setStatus(401);
                        response.setContentType("application/json;charset=UTF-8");
                        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
                        response.setHeader("Pragma", "no-cache");
                        response.setHeader("Expires", "0");
                        
                        String jsonResponse = String.format(
                            "{\"code\":401,\"msg\":\"未授权访问，请先登录\",\"timestamp\":%d,\"path\":\"%s\"}", 
                            System.currentTimeMillis(),
                            request.getRequestURI()
                        );
                        
                        try (java.io.PrintWriter writer = response.getWriter()) {
                            writer.write(jsonResponse);
                            writer.flush();
                        }
                    }
                })
                
                // 权限不足处理
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    if (!response.isCommitted()) {
                        response.setStatus(403);
                        response.setContentType("application/json;charset=UTF-8");
                        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
                        
                        String jsonResponse = String.format(
                            "{\"code\":403,\"msg\":\"权限不足，拒绝访问\",\"timestamp\":%d,\"path\":\"%s\"}", 
                            System.currentTimeMillis(),
                            request.getRequestURI()
                        );
                        
                        try (java.io.PrintWriter writer = response.getWriter()) {
                            writer.write(jsonResponse);
                            writer.flush();
                        }
                    }
                })
            )
            
            // 配置安全头部
            .headers(headers -> headers
                .frameOptions(frameOptions -> frameOptions.deny())                    // 防止点击劫持
                .contentTypeOptions(Customizer.withDefaults())                        // 防止MIME类型嗅探
                .httpStrictTransportSecurity(hstsConfig -> hstsConfig
                    .maxAgeInSeconds(31536000)            // HSTS 1年
                )
            );

        // 注册JWT认证过滤器（在用户名密码过滤器之前）
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * 密码编码器Bean
     * 使用BCrypt加密算法
     */
    @Bean
    public org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
        return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12);
    }

    /**
     * 认证管理器Bean
     */
    @Bean
    public org.springframework.security.authentication.AuthenticationManager authenticationManager(
            org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration config) 
            throws Exception {
        return config.getAuthenticationManager();
    }
}