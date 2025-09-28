package com.example.mes.devices;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/devices/equipment")
public class EquipmentController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status
    ) {
        try {
            System.out.println("=== 开始查询设备列表真实数据 ===");
            
            // 构建查询条件
            StringBuilder whereClause = new StringBuilder("WHERE 1=1");
            List<Object> params = new ArrayList<>();

            if (code != null && !code.trim().isEmpty()) {
                whereClause.append(" AND code LIKE ?");
                params.add("%" + code + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                whereClause.append(" AND name LIKE ?");
                params.add("%" + name + "%");
            }
            if (category != null && !category.trim().isEmpty()) {
                whereClause.append(" AND category LIKE ?");
                params.add("%" + category + "%");
            }
            if (status != null && !status.trim().isEmpty()) {
                whereClause.append(" AND status = ?");
                params.add(status);
            }

            // 先查询总数
            String countSql = "SELECT COUNT(*) FROM equipment " + whereClause.toString();
            System.out.println("=== 执行设备总数 SQL: " + countSql + " ===");
            System.out.println("=== 总数查询参数: " + params + " ===");
            Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
            System.out.println("=== 查询到的总数: " + total + " ===");
            
            // 计算分页参数
            int offset = (page - 1) * size;
            
            // 查询分页数据
            String dataSql = "SELECT * FROM equipment " + 
                            whereClause.toString() + " ORDER BY id DESC LIMIT ? OFFSET ?";
            List<Object> dataParams = new ArrayList<>(params);
            dataParams.add(size);
            dataParams.add(offset);
            
            System.out.println("=== 执行设备分页 SQL: " + dataSql + " ===");
            System.out.println("=== 参数: " + dataParams + " ===");
            
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
            System.out.println("=== 设备查询结果数量: " + rawList.size() + " ===");

            // 转换字段名为驼峰格式
            List<Map<String, Object>> convertedList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                item.put("model", raw.get("model"));
                item.put("brand", raw.get("brand"));
                item.put("category", raw.get("category"));
                item.put("location", raw.get("location"));
                item.put("purchaseDate", raw.get("purchase_date"));
                item.put("warrantyDate", raw.get("warranty_date"));
                item.put("maintenanceCycle", raw.get("maintenance_cycle"));
                item.put("lastMaintenance", raw.get("last_maintenance"));
                item.put("nextMaintenance", raw.get("next_maintenance"));
                item.put("status", raw.get("status"));
                item.put("operator", raw.get("operator"));
                item.put("remark", raw.get("remark"));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                convertedList.add(item);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("items", convertedList);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            
            System.out.println("=== 设备查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + convertedList.size() + " ===");
            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("查询设备列表失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("查询设备列表失败: " + e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<String> create(@RequestBody Map<String, Object> equipment) {
        try {
            String sql = "INSERT INTO equipment (code, name, model, brand, category, location, purchase_date, warranty_date, maintenance_cycle, last_maintenance, next_maintenance, status, operator, remark, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
            
            jdbcTemplate.update(sql,
                equipment.get("code"),
                equipment.get("name"),
                equipment.get("model"),
                equipment.get("brand"),
                equipment.get("category"),
                equipment.get("location"),
                equipment.get("purchaseDate"),
                equipment.get("warrantyDate"),
                equipment.getOrDefault("maintenanceCycle", 30),
                equipment.get("lastMaintenance"),
                equipment.get("nextMaintenance"),
                equipment.getOrDefault("status", "normal"),
                equipment.get("operator"),
                equipment.get("remark"),
                1L  // 默认租户ID
            );

            return ApiResponse.ok("设备创建成功");
        } catch (Exception e) {
            System.err.println("创建设备失败: " + e.getMessage());
            return ApiResponse.error("创建设备失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<String> update(@PathVariable("id") Long id, @RequestBody Map<String, Object> equipment) {
        try {
            String sql = "UPDATE equipment SET code=?, name=?, model=?, brand=?, category=?, location=?, purchase_date=?, warranty_date=?, maintenance_cycle=?, last_maintenance=?, next_maintenance=?, status=?, operator=?, remark=?, updated_at=NOW() WHERE id=?";
            
            int updated = jdbcTemplate.update(sql,
                equipment.get("code"),
                equipment.get("name"),
                equipment.get("model"),
                equipment.get("brand"),
                equipment.get("category"),
                equipment.get("location"),
                equipment.get("purchaseDate"),
                equipment.get("warrantyDate"),
                equipment.get("maintenanceCycle"),
                equipment.get("lastMaintenance"),
                equipment.get("nextMaintenance"),
                equipment.get("status"),
                equipment.get("operator"),
                equipment.get("remark"),
                id
            );

            if (updated > 0) {
                return ApiResponse.ok("设备更新成功");
            } else {
                return ApiResponse.error("设备不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新设备失败: " + e.getMessage());
            return ApiResponse.error("更新设备失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable("id") Long id) {
        try {
            String sql = "DELETE FROM equipment WHERE id=?";
            int deleted = jdbcTemplate.update(sql, id);

            if (deleted > 0) {
                return ApiResponse.ok("设备删除成功");
            } else {
                return ApiResponse.error("设备不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除设备失败: " + e.getMessage());
            return ApiResponse.error("删除设备失败: " + e.getMessage());
        }
    }

    @PostMapping("/batch-delete")
    public ApiResponse<String> batchDelete(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> idsObj = (List<Object>) request.get("ids");
            if (idsObj == null || idsObj.isEmpty()) {
                return ApiResponse.error("请选择要删除的设备");
            }
            
            // 将ID转换为Long类型，支持String和Number类型的输入
            List<Long> ids = idsObj.stream()
                .map(id -> {
                    if (id instanceof String) {
                        return Long.parseLong((String) id);
                    } else if (id instanceof Number) {
                        return ((Number) id).longValue();
                    } else {
                        throw new IllegalArgumentException("无效的ID类型: " + id.getClass());
                    }
                })
                .collect(java.util.stream.Collectors.toList());

            String placeholders = String.join(",", ids.stream().map(id -> "?").toArray(String[]::new));
            String sql = "DELETE FROM equipment WHERE id IN (" + placeholders + ")";
            
            int deleted = jdbcTemplate.update(sql, ids.toArray());
            return ApiResponse.ok("批量删除成功，删除了" + deleted + "条记录");
        } catch (Exception e) {
            System.err.println("批量删除设备失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<String> updateStatus(@PathVariable("id") Long id, @RequestBody Map<String, Object> request) {
        try {
            String status = (String) request.get("status");
            if (status == null || status.trim().isEmpty()) {
                return ApiResponse.error("请提供有效的状态");
            }
            
            String sql = "UPDATE equipment SET status=?, updated_at=NOW() WHERE id=?";
            int updated = jdbcTemplate.update(sql, status, id);

            if (updated > 0) {
                return ApiResponse.ok("设备状态更新成功");
            } else {
                return ApiResponse.error("设备不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新设备状态失败: " + e.getMessage());
            return ApiResponse.error("更新设备状态失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getById(@PathVariable("id") Long id) {
        try {
            String sql = "SELECT * FROM equipment WHERE id=?";
            
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql, id);
            if (!result.isEmpty()) {
                Map<String, Object> raw = result.get(0);
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                item.put("model", raw.get("model"));
                item.put("brand", raw.get("brand"));
                item.put("category", raw.get("category"));
                item.put("location", raw.get("location"));
                item.put("purchaseDate", raw.get("purchase_date"));
                item.put("warrantyDate", raw.get("warranty_date"));
                item.put("maintenanceCycle", raw.get("maintenance_cycle"));
                item.put("lastMaintenance", raw.get("last_maintenance"));
                item.put("nextMaintenance", raw.get("next_maintenance"));
                item.put("status", raw.get("status"));
                item.put("operator", raw.get("operator"));
                item.put("remark", raw.get("remark"));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                
                return ApiResponse.ok(item);
            } else {
                return ApiResponse.error("设备不存在");
            }
        } catch (Exception e) {
            System.err.println("查询设备详情失败: " + e.getMessage());
            return ApiResponse.error("查询设备详情失败: " + e.getMessage());
        }
    }

    private Map<String, Object> createMockEquipment(Long id, String code, String name, String model, String brand, String category, String location, String status, String operator) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("tenantId", 1L);
        item.put("code", code);
        item.put("name", name);
        item.put("model", model);
        item.put("brand", brand);
        item.put("category", category);
        item.put("location", location);
        item.put("purchaseDate", "2023-01-15");
        item.put("warrantyDate", "2025-01-15");
        item.put("maintenanceCycle", 30);
        item.put("lastMaintenance", "2024-08-15");
        item.put("nextMaintenance", "2024-09-15");
        item.put("status", status);
        item.put("operator", operator);
        item.put("remark", "设备运行正常");
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
    }
}