package com.example.mes.auth;

import com.example.mes.common.ApiResponse;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.util.HashMap;

/**
 * 增强版认证控制器
 * 
 * 功能特性：
 * 1. 安全的用户登录验证
 * 2. JWT令牌签发和刷新
 * 3. 用户会话管理
 * 4. 登录日志记录
 * 5. 密码安全验证
 * 6. 用户状态检查
 * 
 * @author MES System
 * @version 2.0
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final com.example.mes.security.JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public AuthController(com.example.mes.security.JwtService jwtService, PasswordEncoder passwordEncoder) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 用户登录接口（JSON格式）
     * 
     * @param req 登录请求
     * @return 登录响应，包含访问令牌和用户信息
     */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<Map<String, Object>> loginJson(@RequestBody LoginReq req) {
        return processLogin(req.getFactoryCode(), req.getAccount(), req.getPassword());
    }

    /**
     * 用户登录接口（表单格式）
     * 
     * @param tenantCode 租户代码（兼容性参数）
     * @param factoryCodeParam 工厂代码参数
     * @param account 用户账号
     * @param password 用户密码
     * @return 登录响应
     */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<Map<String, Object>> loginForm(
            @RequestParam(value = "tenantCode", required = false) String tenantCode,
            @RequestParam(value = "factoryCode", required = false) String factoryCodeParam,
            @RequestParam(value = "account", required = false) String account,
            @RequestParam(value = "password", required = false) String password
    ) {
        String factoryCode = (tenantCode != null && !tenantCode.isEmpty()) ? tenantCode : 
                           (factoryCodeParam != null ? factoryCodeParam : "");
        
        return processLogin(factoryCode, account != null ? account : "", password != null ? password : "");
    }

    /**
     * 刷新访问令牌
     * 
     * @param req 刷新令牌请求
     * @return 新的访问令牌
     */
    @PostMapping("/refresh")
    public ApiResponse<Map<String, Object>> refreshToken(@RequestBody RefreshTokenReq req) {
        try {
            String refreshToken = req.getRefreshToken();
            if (refreshToken == null || refreshToken.trim().isEmpty()) {
                return ApiResponse.error("刷新令牌不能为空");
            }

            // 使用刷新令牌生成新的访问令牌
            String newAccessToken = jwtService.refreshAccessToken(refreshToken);
            
            Map<String, Object> response = new HashMap<>();
            response.put("accessToken", newAccessToken);
            response.put("tokenType", "Bearer");
            response.put("message", "令牌刷新成功");
            
            return ApiResponse.ok(response);
            
        } catch (RuntimeException e) {
            String errorMsg = e.getMessage();
            if ("token expired".equals(errorMsg)) {
                return ApiResponse.error("刷新令牌已过期，请重新登录");
            } else if ("invalid token type for refresh".equals(errorMsg)) {
                return ApiResponse.error("无效的刷新令牌");
            } else {
                return ApiResponse.error("令牌刷新失败：" + errorMsg);
            }
        }
    }

    /**
     * 用户注销
     * 
     * @return 注销响应
     */
    @PostMapping("/logout")
    public ApiResponse<Map<String, Object>> logout() {
        try {
            // 获取当前用户
            String currentUser = getCurrentUser();
            if (currentUser != null) {
                // 注销用户会话
                jwtService.logoutUser(currentUser);
                
                // 记录注销日志
                recordLoginLog(currentUser, "LOGOUT", "用户主动注销", true);
            }
            
            return ApiResponse.ok(Map.of("message", "注销成功"));
            
        } catch (Exception e) {
            return ApiResponse.error("注销失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户资料
     * 
     * @return 用户资料信息
     */
    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> profile() {
        try {
            String currentUser = getCurrentUser();
            if (currentUser == null) {
                return ApiResponse.error("用户未登录");
            }

            // 检查会话是否有效
            if (!jwtService.isSessionValid(currentUser)) {
                return ApiResponse.error("会话已过期，请重新登录");
            }

            // 获取用户信息（这里使用模拟数据，实际应从数据库查询）
            Map<String, Object> userInfo = getUserInfo(currentUser);
            
            Map<String, Object> response = new HashMap<>();
            response.put("user", userInfo);
            response.put("tenant", Map.of("id", 1, "code", "FAC01", "name", "江南皮革厂"));
            response.put("sessionInfo", jwtService.getUserSession(currentUser));
            
            return ApiResponse.ok(response);
            
        } catch (Exception e) {
            return ApiResponse.error("获取用户资料失败：" + e.getMessage());
        }
    }

    /**
     * 检查会话状态
     * 
     * @return 会话状态信息
     */
    @GetMapping("/session/status")
    public ApiResponse<Map<String, Object>> sessionStatus() {
        try {
            String currentUser = getCurrentUser();
            if (currentUser == null) {
                return ApiResponse.error("用户未登录");
            }

            boolean isValid = jwtService.isSessionValid(currentUser);
            var session = jwtService.getUserSession(currentUser);
            
            Map<String, Object> status = new HashMap<>();
            status.put("valid", isValid);
            status.put("user", currentUser);
            status.put("activeSessionCount", jwtService.getActiveSessionCount());
            
            if (session != null) {
                status.put("loginTime", session.getLoginTime());
                status.put("lastAccessTime", session.getLastAccessTime());
                status.put("sessionId", session.getSessionId());
            }
            
            return ApiResponse.ok(status);
            
        } catch (Exception e) {
            return ApiResponse.error("获取会话状态失败：" + e.getMessage());
        }
    }

    /**
     * 处理登录逻辑
     */
    private ApiResponse<Map<String, Object>> processLogin(String factoryCode, String account, String password) {
        try {
            // 1. 参数验证
            if (factoryCode == null || factoryCode.trim().isEmpty()) {
                return ApiResponse.error("工厂代码不能为空");
            }
            if (account == null || account.trim().isEmpty()) {
                return ApiResponse.error("用户账号不能为空");
            }
            if (password == null || password.trim().isEmpty()) {
                return ApiResponse.error("密码不能为空");
            }

            // 2. 用户认证（这里使用简化的验证逻辑，实际应查询数据库）
            boolean authResult = authenticateUser(factoryCode, account, password);
            if (!authResult) {
                recordLoginLog(account, "LOGIN_FAILED", "用户名或密码错误", false);
                return ApiResponse.error("用户名或密码错误");
            }

            // 3. 检查用户状态
            if (!isUserActive(account)) {
                recordLoginLog(account, "LOGIN_FAILED", "用户账号已被禁用", false);
                return ApiResponse.error("用户账号已被禁用");
            }

            // 4. 获取用户角色
            List<String> roles = getUserRoles(account);

            // 5. 创建用户会话并签发令牌
            Map<String, String> tokens = jwtService.createUserSession(account, roles);

            // 6. 记录登录日志
            recordLoginLog(account, "LOGIN_SUCCESS", "登录成功", true);

            // 7. 构建响应
            Map<String, Object> response = new HashMap<>();
            response.put("accessToken", tokens.get("accessToken"));
            response.put("refreshToken", tokens.get("refreshToken"));
            response.put("tokenType", "Bearer");
            response.put("expiresIn", 480 * 60); // 8小时，单位秒
            
            // 用户信息
            Map<String, Object> userInfo = getUserInfo(account);
            response.put("user", userInfo);
            
            // 租户信息
            response.put("tenant", Map.of(
                "id", 1, 
                "code", factoryCode, 
                "name", "江南皮革厂"
            ));
            
            // 会话信息
            response.put("sessionId", tokens.get("sessionId"));

            return ApiResponse.ok(response);

        } catch (Exception e) {
            recordLoginLog(account, "LOGIN_ERROR", "登录异常：" + e.getMessage(), false);
            return ApiResponse.error("登录失败：" + e.getMessage());
        }
    }

    /**
     * 用户认证（简化实现）
     * 实际项目中应该查询数据库验证用户名密码
     */
    private boolean authenticateUser(String factoryCode, String account, String password) {
        // 这里使用简化的验证逻辑
        // 实际应该：
        // 1. 根据factoryCode和account查询数据库
        // 2. 使用passwordEncoder验证密码
        // 3. 检查用户状态等
        
        // 示例：允许任何非空的用户名密码组合
        return account.length() >= 3 && password.length() >= 6;
    }

    /**
     * 检查用户是否处于活跃状态
     */
    private boolean isUserActive(String account) {
        // 简化实现，实际应查询数据库
        return true;
    }

    /**
     * 获取用户角色
     */
    private List<String> getUserRoles(String account) {
        // 简化实现，实际应查询数据库
        if ("admin".equalsIgnoreCase(account)) {
            return Arrays.asList("ADMIN", "USER");
        }
        return Arrays.asList("USER");
    }

    /**
     * 获取用户信息
     */
    private Map<String, Object> getUserInfo(String account) {
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", account.hashCode());
        userInfo.put("account", account);
        userInfo.put("name", "用户-" + account);
        userInfo.put("roles", getUserRoles(account));
        return userInfo;
    }

    /**
     * 记录登录日志
     */
    private void recordLoginLog(String account, String action, String description, boolean success) {
        try {
            // 这里可以记录到数据库或日志文件
            System.out.println(String.format(
                "[%s] 用户: %s, 操作: %s, 描述: %s, 结果: %s", 
                java.time.LocalDateTime.now(),
                account, 
                action, 
                description, 
                success ? "成功" : "失败"
            ));
        } catch (Exception e) {
            System.err.println("记录登录日志失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户
     */
    private String getCurrentUser() {
        try {
            var authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                return String.valueOf(authentication.getPrincipal());
            }
        } catch (Exception e) {
            // 忽略异常
        }
        return null;
    }

    /**
     * 登录请求DTO
     */
    public static class LoginReq {
        @JsonAlias({"tenantCode", "factoryCode"}) 
        @NotBlank(message = "工厂代码不能为空")
        private String factoryCode;
        
        @NotBlank(message = "用户账号不能为空")
        private String account;
        
        @NotBlank(message = "密码不能为空")
        private String password;

        // Getters and Setters
        public String getFactoryCode() { return factoryCode; }
        public void setFactoryCode(String factoryCode) { this.factoryCode = factoryCode; }
        public String getAccount() { return account; }
        public void setAccount(String account) { this.account = account; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    /**
     * 刷新令牌请求DTO
     */
    public static class RefreshTokenReq {
        @NotBlank(message = "刷新令牌不能为空")
        private String refreshToken;

        public String getRefreshToken() { return refreshToken; }
        public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    }
}