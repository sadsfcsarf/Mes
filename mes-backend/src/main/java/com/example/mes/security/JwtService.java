package com.example.mes.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 增强版JWT服务：支持令牌刷新、会话管理、安全验证
 * 
 * 功能特性：
 * 1. HS256签名算法，确保令牌安全性
 * 2. 支持访问令牌和刷新令牌机制
 * 3. 会话超时自动检测和清理
 * 4. 令牌黑名单管理
 * 5. 用户会话状态跟踪
 * 
 * @author MES System
 * @version 2.0
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.expire-minutes}")
    private int expireMinutes;

    @Value("${jwt.refresh-expire-minutes}")
    private int refreshExpireMinutes;

    @Value("${jwt.session-timeout-check-minutes}")
    private int sessionTimeoutCheckMinutes;

    // 令牌黑名单 - 用于存储已注销的令牌
    private final Set<String> tokenBlacklist = ConcurrentHashMap.newKeySet();
    
    // 用户会话管理 - 跟踪活跃用户会话
    private final Map<String, UserSession> activeSessions = new ConcurrentHashMap<>();

    /**
     * 用户会话信息
     */
    public static class UserSession {
        private final String userId;
        private final String sessionId;
        private final long loginTime;
        private volatile long lastAccessTime;
        private final Set<String> activeTokens;

        public UserSession(String userId, String sessionId) {
            this.userId = userId;
            this.sessionId = sessionId;
            this.loginTime = Instant.now().getEpochSecond();
            this.lastAccessTime = this.loginTime;
            this.activeTokens = ConcurrentHashMap.newKeySet();
        }

        // Getters and setters
        public String getUserId() { return userId; }
        public String getSessionId() { return sessionId; }
        public long getLoginTime() { return loginTime; }
        public long getLastAccessTime() { return lastAccessTime; }
        public void updateLastAccessTime() { this.lastAccessTime = Instant.now().getEpochSecond(); }
        public Set<String> getActiveTokens() { return activeTokens; }
    }

    /**
     * 签发访问令牌
     * 
     * @param subject 用户标识
     * @param roles 用户角色列表
     * @return JWT访问令牌
     */
    public String issueAccessToken(String subject, Collection<String> roles) {
        return issueToken(subject, roles, expireMinutes, "access");
    }

    /**
     * 签发刷新令牌
     * 
     * @param subject 用户标识
     * @param roles 用户角色列表
     * @return JWT刷新令牌
     */
    public String issueRefreshToken(String subject, Collection<String> roles) {
        return issueToken(subject, roles, refreshExpireMinutes, "refresh");
    }

    /**
     * 创建用户会话并签发令牌对
     * 
     * @param subject 用户标识
     * @param roles 用户角色列表
     * @return 包含访问令牌和刷新令牌的Map
     */
    public Map<String, String> createUserSession(String subject, Collection<String> roles) {
        // 生成会话ID
        String sessionId = UUID.randomUUID().toString();
        
        // 创建用户会话
        UserSession session = new UserSession(subject, sessionId);
        activeSessions.put(subject, session);
        
        // 签发令牌对
        String accessToken = issueAccessToken(subject, roles);
        String refreshToken = issueRefreshToken(subject, roles);
        
        // 记录活跃令牌
        session.getActiveTokens().add(extractTokenId(accessToken));
        session.getActiveTokens().add(extractTokenId(refreshToken));
        
        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", accessToken);
        tokens.put("refreshToken", refreshToken);
        tokens.put("sessionId", sessionId);
        
        return tokens;
    }

    /**
     * 通用令牌签发方法
     */
    private String issueToken(String subject, Collection<String> roles, int expireMinutes, String tokenType) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", issuer);
        claims.put("sub", subject);
        claims.put("jti", UUID.randomUUID().toString()); // JWT ID
        claims.put("type", tokenType);
        
        long now = Instant.now().getEpochSecond();
        claims.put("iat", now);
        claims.put("exp", now + Math.max(1, expireMinutes) * 60L);
        
        if (roles != null && !roles.isEmpty()) {
            claims.put("roles", roles);
        }
        
        return sign(claims);
    }

    /**
     * 验证并解析令牌
     * 
     * @param token JWT令牌
     * @return 令牌声明信息
     * @throws RuntimeException 令牌无效时抛出异常
     */
    public Map<String, Object> verifyAndParse(String token) {
        // 检查令牌是否在黑名单中
        String tokenId = extractTokenId(token);
        if (tokenBlacklist.contains(tokenId)) {
            throw new RuntimeException("token revoked");
        }

        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new RuntimeException("invalid token format");
        }

        String headerB64 = parts[0];
        String payloadB64 = parts[1];
        String signB64 = parts[2];
        String data = headerB64 + "." + payloadB64;
        
        // 验证签名
        String expected = hmacSha256Base64Url(data, secret);
        if (!Objects.equals(signB64, expected)) {
            throw new RuntimeException("signature mismatch");
        }

        // 解析载荷
        String payloadJson = new String(base64UrlDecode(payloadB64), StandardCharsets.UTF_8);
        Map<String, Object> claims = parseJson(payloadJson);

        // 验证过期时间
        Object exp = claims.get("exp");
        long now = Instant.now().getEpochSecond();
        if (exp instanceof Number && ((Number) exp).longValue() < now) {
            throw new RuntimeException("token expired");
        }

        // 更新用户会话最后访问时间
        String subject = String.valueOf(claims.get("sub"));
        UserSession session = activeSessions.get(subject);
        if (session != null) {
            session.updateLastAccessTime();
        }

        return claims;
    }

    /**
     * 刷新访问令牌
     * 
     * @param refreshToken 刷新令牌
     * @return 新的访问令牌
     */
    public String refreshAccessToken(String refreshToken) {
        Map<String, Object> claims = verifyAndParse(refreshToken);
        
        // 验证令牌类型
        if (!"refresh".equals(claims.get("type"))) {
            throw new RuntimeException("invalid token type for refresh");
        }

        String subject = String.valueOf(claims.get("sub"));
        Object rolesObj = claims.get("roles");
        
        Collection<String> roles = new ArrayList<>();
        if (rolesObj instanceof Collection) {
            for (Object r : (Collection<?>) rolesObj) {
                roles.add(String.valueOf(r));
            }
        }

        return issueAccessToken(subject, roles);
    }

    /**
     * 注销用户会话
     * 
     * @param subject 用户标识
     */
    public void logoutUser(String subject) {
        UserSession session = activeSessions.remove(subject);
        if (session != null) {
            // 将用户的所有活跃令牌加入黑名单
            tokenBlacklist.addAll(session.getActiveTokens());
        }
    }

    /**
     * 注销特定令牌
     * 
     * @param token 要注销的令牌
     */
    public void revokeToken(String token) {
        String tokenId = extractTokenId(token);
        tokenBlacklist.add(tokenId);
    }

    /**
     * 检查用户会话是否有效
     * 
     * @param subject 用户标识
     * @return 会话是否有效
     */
    public boolean isSessionValid(String subject) {
        UserSession session = activeSessions.get(subject);
        if (session == null) {
            return false;
        }

        // 检查会话是否超时
        long now = Instant.now().getEpochSecond();
        long sessionTimeout = sessionTimeoutCheckMinutes * 60L;
        
        return (now - session.getLastAccessTime()) <= sessionTimeout;
    }

    /**
     * 清理过期会话和令牌
     * 定期调用此方法清理过期的会话和黑名单令牌
     */
    public void cleanupExpiredSessions() {
        long now = Instant.now().getEpochSecond();
        long sessionTimeout = sessionTimeoutCheckMinutes * 60L;

        // 清理过期会话
        activeSessions.entrySet().removeIf(entry -> {
            UserSession session = entry.getValue();
            boolean expired = (now - session.getLastAccessTime()) > sessionTimeout;
            if (expired) {
                // 将过期会话的令牌加入黑名单
                tokenBlacklist.addAll(session.getActiveTokens());
            }
            return expired;
        });

        // 清理过期的黑名单令牌（简单实现：定期清空，生产环境应该更精确）
        if (tokenBlacklist.size() > 10000) {
            tokenBlacklist.clear();
        }
    }

    /**
     * 获取活跃会话数量
     */
    public int getActiveSessionCount() {
        return activeSessions.size();
    }

    /**
     * 获取用户会话信息
     */
    public UserSession getUserSession(String subject) {
        return activeSessions.get(subject);
    }

    /**
     * 从令牌中提取令牌ID
     */
    private String extractTokenId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return token;
            
            String payloadJson = new String(base64UrlDecode(parts[1]), StandardCharsets.UTF_8);
            Map<String, Object> claims = parseJson(payloadJson);
            Object jti = claims.get("jti");
            return jti != null ? String.valueOf(jti) : token;
        } catch (Exception e) {
            return token; // 如果解析失败，使用整个令牌作为ID
        }
    }

    // ========== 以下为原有的加密和JSON处理方法 ==========

    private String sign(Map<String, Object> claims) {
        String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payloadJson = toJson(claims);
        String headerB64 = base64UrlEncode(headerJson.getBytes(StandardCharsets.UTF_8));
        String payloadB64 = base64UrlEncode(payloadJson.getBytes(StandardCharsets.UTF_8));
        String data = headerB64 + "." + payloadB64;
        String signB64 = hmacSha256Base64Url(data, secret);
        return data + "." + signB64;
    }

    private static String hmacSha256Base64Url(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return base64UrlEncode(raw);
        } catch (Exception e) {
            throw new RuntimeException("hmac error", e);
        }
    }

    private static String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] base64UrlDecode(String s) {
        return Base64.getUrlDecoder().decode(s);
    }

    // 极简 JSON 序列化/反序列化（claims 结构简单，避免引入依赖）
    private static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(e.getKey())).append("\":");
            Object v = e.getValue();
            if (v instanceof Number || v instanceof Boolean) {
                sb.append(String.valueOf(v));
            } else if (v instanceof Collection) {
                sb.append("[");
                boolean f2 = true;
                for (Object o : (Collection<?>) v) {
                    if (!f2) sb.append(",");
                    f2 = false;
                    sb.append("\"").append(escape(String.valueOf(o))).append("\"");
                }
                sb.append("]");
            } else {
                sb.append("\"").append(escape(String.valueOf(v))).append("\"");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    private static Map<String, Object> parseJson(String json) {
        // 为简化，仅解析扁平键值与 roles 数组（满足本项目 claims 使用）
        Map<String, Object> out = new LinkedHashMap<>();
        String s = json.trim();
        if (s.startsWith("{") && s.endsWith("}")) s = s.substring(1, s.length() - 1);
        if (s.isEmpty()) return out;
        
        // 简单 split，注意数组中逗号：先分割到顶层 key:value
        List<String> parts = new ArrayList<>();
        int depth = 0; 
        StringBuilder buf = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '[') depth++;
            if (c == ']') depth--;
            if (c == ',' && depth == 0) { 
                parts.add(buf.toString()); 
                buf.setLength(0); 
            } else {
                buf.append(c);
            }
        }
        parts.add(buf.toString());
        
        for (String kv : parts) {
            String[] p = kv.split(":", 2);
            if (p.length != 2) continue;
            String key = unquote(p[0].trim());
            String val = p[1].trim();
            if (val.startsWith("\"") && val.endsWith("\"")) {
                out.put(key, unquote(val));
            } else if (val.equals("true") || val.equals("false")) {
                out.put(key, Boolean.parseBoolean(val));
            } else if (val.startsWith("[") && val.endsWith("]")) {
                String arr = val.substring(1, val.length() - 1).trim();
                List<String> lst = new ArrayList<>();
                if (!arr.isEmpty()) {
                    for (String item : arr.split(",")) {
                        lst.add(unquote(item.trim()));
                    }
                }
                out.put(key, lst);
            } else {
                try {
                    out.put(key, Long.parseLong(val));
                } catch (NumberFormatException ex) {
                    out.put(key, val);
                }
            }
        }
        return out;
    }

    private static String unquote(String s) {
        s = s.trim();
        if (s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        return s.replace("\\\"", "\"");
    }

    private static String escape(String s) {
        return s.replace("\"", "\\\"");
    }
}