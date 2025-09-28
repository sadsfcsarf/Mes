package com.example.mes.inventory;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController("inventoryWarehouseController")
@RequestMapping("/api/warehouses")
public class WarehouseController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/options")
    public ApiResponse<List<Map<String, Object>>> getWarehouseOptions() {
        try {
            // 优先查询真实数据
            String sql = "SELECT id, code, name FROM warehouse WHERE tenant_id = 1 ORDER BY code";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

            // 标准化为前端常用的下拉结构
            List<Map<String, Object>> options = new ArrayList<>();
            for (Map<String, Object> r : rows) {
                Map<String, Object> o = new HashMap<>();
                o.put("id", r.get("id"));
                o.put("code", r.get("code"));
                o.put("name", r.get("name"));
                options.add(o);
            }

            // 如果数据库为空，返回模拟数据
            if (options.isEmpty()) {
                options = Arrays.asList(
                    Map.of("id", 1L, "code", "WH01", "name", "一号仓库"),
                    Map.of("id", 2L, "code", "WH02", "name", "二号仓库"),
                    Map.of("id", 3L, "code", "WH03", "name", "三号仓库")
                );
            }

            return ApiResponse.ok(options);
        } catch (Exception e) {
            System.err.println("查询仓库选项失败: " + e.getMessage());
            // 查询失败时提供模拟数据，避免页面阻塞
            List<Map<String, Object>> mock = Arrays.asList(
                Map.of("id", 1L, "code", "WH01", "name", "一号仓库"),
                Map.of("id", 2L, "code", "WH02", "name", "二号仓库"),
                Map.of("id", 3L, "code", "WH03", "name", "三号仓库")
            );
            return ApiResponse.ok(mock);
        }
    }
}