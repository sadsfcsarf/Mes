package com.example.mes.basic;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private DataSource dataSource;

    @GetMapping("/login-info")
    public Map<String, Object> testLoginInfo() {
        Map<String, Object> result = new HashMap<>();
        result.put("message", "Use POST method for login test");
        result.put("testEndpoint", "/api/test/login");
        result.put("authEndpoint", "/api/auth/login");
        result.put("method", "POST");
        result.put("testBody", Map.of("username", "admin", "password", "123456"));
        result.put("authBody", Map.of("factoryCode", "FAC01", "account", "admin", "password", "123456"));
        return result;
    }

    @PostMapping("/login")
    public Map<String, Object> testLogin(@RequestBody Map<String, String> req) {
        Map<String, Object> result = new HashMap<>();
        try {
            String username = req.getOrDefault("username", "");
            String password = req.getOrDefault("password", "");
            
            result.put("received", true);
            result.put("username", username);
            result.put("password", password);
            result.put("message", "Test login endpoint working");
            
        } catch (Exception e) {
            result.put("error", e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    @GetMapping("/db")
    public Map<String, Object> testDatabase() {
        Map<String, Object> result = new HashMap<>();
        try (Connection conn = dataSource.getConnection()) {
            result.put("connected", true);
            result.put("url", conn.getMetaData().getURL());
            
            // 测试查询产品表
            String sql = "SELECT COUNT(*) as count FROM product";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result.put("productCount", rs.getInt("count"));
                }
            }
            
            // 查询前5条产品数据
            String sql2 = "SELECT id, code, name, brand FROM product LIMIT 5";
            try (PreparedStatement ps = conn.prepareStatement(sql2);
                 ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> products = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> product = new HashMap<>();
                    product.put("id", rs.getLong("id"));
                    product.put("code", rs.getString("code"));
                    product.put("name", rs.getString("name"));
                    product.put("brand", rs.getString("brand"));
                    products.add(product);
                }
                result.put("sampleProducts", products);
            }
            
        } catch (Exception e) {
            result.put("connected", false);
            result.put("error", e.getMessage());
            e.printStackTrace();
        }
        return result;
    }
}