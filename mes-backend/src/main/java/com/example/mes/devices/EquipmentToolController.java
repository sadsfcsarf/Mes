package com.example.mes.devices;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentToolController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 工具相关 API
    @GetMapping("/tools")
    public ApiResponse<Map<String, Object>> listTools(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "status", required = false) String status
    ) {
        System.out.println("=== 开始查询工具列表 ===");
        System.out.println("请求参数: page=" + page + ", size=" + size + ", code=" + code + ", name=" + name + ", status=" + status);
        
        try {
            // 首先测试数据库连接
            System.out.println("测试数据库连接...");
            String testSql = "SELECT 1";
            Integer testResult = jdbcTemplate.queryForObject(testSql, Integer.class);
            System.out.println("数据库连接测试结果: " + testResult);
            
            // 检查表是否存在
            System.out.println("检查material_tool表是否存在...");
            String checkTableSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'material_tool'";
            Integer tableExists = jdbcTemplate.queryForObject(checkTableSql, Integer.class);
            System.out.println("material_tool表存在检查结果: " + tableExists);
            
            if (tableExists == 0) {
                System.err.println("错误: material_tool表不存在！");
                return ApiResponse.error("数据库表不存在，请先执行数据库初始化脚本");
            }
            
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
            if (status != null && !status.trim().isEmpty()) {
                String dbStatus = "enabled".equals(status) ? "active" : "disabled";
                whereClause.append(" AND status = ?");
                params.add(dbStatus);
            }

            // 先查询总数
            String countSql = "SELECT COUNT(*) FROM material_tool " + whereClause.toString();
            System.out.println("统计SQL: " + countSql);
            System.out.println("统计参数: " + params);
            
            Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
            System.out.println("数据库总记录数: " + total);

            // 计算分页参数
            int offset = (page - 1) * size;
            System.out.println("分页计算: offset=" + offset + ", limit=" + size);

            // 查询分页数据
            String dataSql = "SELECT id, tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at, updated_at FROM material_tool " + 
                           whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
            
            List<Object> dataParams = new ArrayList<>(params);
            dataParams.add(size);
            dataParams.add(offset);
            
            System.out.println("数据查询SQL: " + dataSql);
            System.out.println("数据查询参数: " + dataParams);

            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
            System.out.println("查询到原始数据条数: " + rawList.size());

            // 转换字段名为驼峰格式
            List<Map<String, Object>> convertedList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                item.put("model", raw.get("model"));
                item.put("type", raw.get("type"));
                item.put("category", raw.get("category"));
                item.put("spec", raw.get("spec"));
                item.put("unit", raw.get("unit"));
                item.put("billingUnit", raw.get("billing_unit"));
                item.put("brand", raw.get("brand"));
                item.put("customerPartNo", raw.get("customer_part_no"));
                item.put("remark", raw.get("remark"));
                item.put("status", raw.get("status"));
                item.put("enabled", "active".equals(raw.get("status")));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                convertedList.add(item);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("items", convertedList);
            result.put("total", total != null ? total : 0);
            result.put("page", page);
            result.put("size", size);

            System.out.println("返回结果: items=" + convertedList.size() + ", total=" + total + ", page=" + page + ", size=" + size);
            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("查询工具列表失败: " + e.getMessage());
            e.printStackTrace();

            // 返回模拟数据
            List<Map<String, Object>> mockData = Arrays.asList(
                createMockTool(1L, "TL001", "高强度螺丝", "M6x20", "紧固件", "个", "标准品牌", "active"),
                createMockTool(2L, "TL002", "精密钻头", "φ6.0mm", "切削工具", "支", "精工品牌", "active"),
                createMockTool(3L, "TL003", "润滑油", "5L装", "润滑剂", "桶", "美孚", "disabled")
            );

            Map<String, Object> result = new HashMap<>();
            result.put("items", mockData);
            result.put("total", mockData.size());
            result.put("page", page);
            result.put("size", size);

            return ApiResponse.ok(result);
        }
    }

    @PostMapping("/tools")
    public ApiResponse<String> createTool(@RequestBody Map<String, Object> tool) {
        try {
            String sql = "INSERT INTO material_tool (code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, status, remark, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
            
            jdbcTemplate.update(sql,
                tool.get("code"),
                tool.get("name"),
                tool.get("model"),
                tool.get("type"),
                tool.get("category"),
                tool.get("spec"),
                tool.get("unit"),
                tool.get("billingUnit"),
                tool.get("brand"),
                tool.get("customerPartNo"),
                tool.getOrDefault("status", "active"),
                tool.get("remark"),
                1L  // 默认租户ID
            );

            return ApiResponse.ok("工具创建成功");
        } catch (Exception e) {
            System.err.println("创建工具失败: " + e.getMessage());
            return ApiResponse.error("创建工具失败: " + e.getMessage());
        }
    }

    @PutMapping("/tools/{id}")
    public ApiResponse<String> updateTool(@PathVariable("id") String id, @RequestBody Map<String, Object> tool) {
        try {
            String sql = "UPDATE material_tool SET code=?, name=?, model=?, type=?, category=?, spec=?, unit=?, billing_unit=?, brand=?, customer_part_no=?, status=?, remark=?, updated_at=NOW() WHERE id=?";
            
            int updated = jdbcTemplate.update(sql,
                tool.get("code"),
                tool.get("name"),
                tool.get("model"),
                tool.get("type"),
                tool.get("category"),
                tool.get("spec"),
                tool.get("unit"),
                tool.get("billingUnit"),
                tool.get("brand"),
                tool.get("customerPartNo"),
                tool.getOrDefault("status", "active"),
                tool.get("remark"),
                Long.parseLong(id)
            );

            if (updated > 0) {
                return ApiResponse.ok("工具更新成功");
            } else {
                return ApiResponse.error("工具不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新工具失败: " + e.getMessage());
            return ApiResponse.error("更新工具失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/tools/{id}")
    public ApiResponse<String> deleteTool(@PathVariable("id") String id) {
        try {
            String sql = "DELETE FROM material_tool WHERE id=?";
            int deleted = jdbcTemplate.update(sql, Long.parseLong(id));

            if (deleted > 0) {
                return ApiResponse.ok("工具删除成功");
            } else {
                return ApiResponse.error("工具不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除工具失败: " + e.getMessage());
            return ApiResponse.error("删除工具失败: " + e.getMessage());
        }
    }

    @PostMapping("/tools/batch-delete")
    public ApiResponse<String> batchDeleteTools(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> idsObj = (List<Object>) request.get("ids");
            if (idsObj == null || idsObj.isEmpty()) {
                return ApiResponse.error("请选择要删除的工具");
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
            String sql = "DELETE FROM material_tool WHERE id IN (" + placeholders + ")";
            
            int deleted = jdbcTemplate.update(sql, ids.toArray());
            return ApiResponse.ok("批量删除成功，删除了" + deleted + "条记录");
        } catch (Exception e) {
            System.err.println("批量删除工具失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }

    @PatchMapping("/tools/{id}/enable")
    public ApiResponse<String> updateToolEnabled(@PathVariable("id") String id, @RequestBody Map<String, Object> request) {
        try {
            Object enabledObj = request.get("enabled");
            boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
            String status = enabled ? "active" : "disabled";
            
            String sql = "UPDATE material_tool SET status=?, updated_at=NOW() WHERE id=?";
            int updated = jdbcTemplate.update(sql, status, Long.parseLong(id));

            if (updated > 0) {
                return ApiResponse.ok("工具状态更新成功");
            } else {
                return ApiResponse.error("工具不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新工具状态失败: " + e.getMessage());
            return ApiResponse.error("更新工具状态失败: " + e.getMessage());
        }
    }

    // 设备相关 API (代理到 EquipmentController)
    @GetMapping("/devices")
    public ApiResponse<Map<String, Object>> listDevices(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status
    ) {
        System.out.println("=== 开始查询设备列表 ===");
        System.out.println("请求参数: page=" + page + ", size=" + size + ", code=" + code + ", name=" + name + ", category=" + category + ", status=" + status);
        
        try {
            // 检查equipment表是否存在
            System.out.println("检查equipment表是否存在...");
            String checkTableSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'equipment'";
            Integer tableExists = jdbcTemplate.queryForObject(checkTableSql, Integer.class);
            System.out.println("equipment表存在检查结果: " + tableExists);
            
            if (tableExists == 0) {
                System.err.println("错误: equipment表不存在！");
                return ApiResponse.error("数据库表不存在，请先执行数据库初始化脚本");
            }
            
            StringBuilder sql = new StringBuilder("SELECT id, tenant_id, code, name, model, brand, category, location, purchase_date, warranty_date, maintenance_cycle, last_maintenance, next_maintenance, status, operator, remark, created_at, updated_at FROM equipment WHERE tenant_id = 1");
            List<Object> params = new ArrayList<>();

            if (code != null && !code.trim().isEmpty()) {
                sql.append(" AND code LIKE ?");
                params.add("%" + code + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                sql.append(" AND name LIKE ?");
                params.add("%" + name + "%");
            }
            if (category != null && !category.trim().isEmpty()) {
                sql.append(" AND category LIKE ?");
                params.add("%" + category + "%");
            }
            if (status != null && !status.trim().isEmpty()) {
                String dbStatus = "enabled".equals(status) ? "normal" : "disabled";
                sql.append(" AND status = ?");
                params.add(dbStatus);
            }

            sql.append(" ORDER BY created_at DESC LIMIT 100");
            
            System.out.println("执行SQL: " + sql.toString());
            System.out.println("SQL参数: " + params);

            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            System.out.println("查询到原始数据条数: " + rawList.size());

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
                item.put("enabled", "normal".equals(raw.get("status")));
                item.put("operator", raw.get("operator"));
                item.put("remark", raw.get("remark"));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                convertedList.add(item);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("items", convertedList);
            result.put("total", convertedList.size());
            result.put("page", page);
            result.put("size", size);

            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("查询设备列表失败: " + e.getMessage());
            e.printStackTrace();

            // 返回模拟数据
            List<Map<String, Object>> mockData = Arrays.asList(
                createMockDevice(1L, "EQ001", "CNC加工中心", "VMC850", "海天精工", "加工设备", "车间A-01", "normal", "操作员张三"),
                createMockDevice(2L, "EQ002", "注塑机", "HTF160X1", "海天国际", "成型设备", "车间B-02", "normal", "操作员李四"),
                createMockDevice(3L, "EQ003", "激光切割机", "LF3015GA", "大族激光", "切割设备", "车间C-03", "maintenance", "操作员王五")
            );

            Map<String, Object> result = new HashMap<>();
            result.put("items", mockData);
            result.put("total", mockData.size());
            result.put("page", page);
            result.put("size", size);

            return ApiResponse.ok(result);
        }
    }

    @PostMapping("/devices")
    public ApiResponse<Map<String, Object>> createDevice(@RequestBody Map<String, Object> device) {
        try {
            String sql = "INSERT INTO equipment (tenant_id, code, name, model, brand, category, location, purchase_date, warranty_date, maintenance_cycle, last_maintenance, next_maintenance, status, operator, remark, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
            
            jdbcTemplate.update(sql,
                1L, // tenant_id
                device.get("code"),
                device.get("name"),
                device.get("model"),
                device.get("brand"),
                device.get("category"),
                device.get("location"),
                device.get("purchaseDate"),
                device.get("warrantyDate"),
                device.getOrDefault("maintenanceCycle", 30),
                device.get("lastMaintenance"),
                device.get("nextMaintenance"),
                device.getOrDefault("status", "normal"),
                device.get("operator"),
                device.get("remark")
            );

            return ApiResponse.ok(Map.of("success", true, "message", "设备创建成功"));
        } catch (Exception e) {
            System.err.println("创建设备失败: " + e.getMessage());
            return ApiResponse.error("创建设备失败: " + e.getMessage());
        }
    }

    @PutMapping("/devices/{id}")
    public ApiResponse<Map<String, Object>> updateDevice(@PathVariable("id") String id, @RequestBody Map<String, Object> device) {
        try {
            String sql = "UPDATE equipment SET code=?, name=?, model=?, brand=?, category=?, location=?, purchase_date=?, warranty_date=?, maintenance_cycle=?, last_maintenance=?, next_maintenance=?, status=?, operator=?, remark=?, updated_at=NOW() WHERE id=? AND tenant_id=1";
            
            int updated = jdbcTemplate.update(sql,
                device.get("code"),
                device.get("name"),
                device.get("model"),
                device.get("brand"),
                device.get("category"),
                device.get("location"),
                device.get("purchaseDate"),
                device.get("warrantyDate"),
                device.getOrDefault("maintenanceCycle", 30),
                device.get("lastMaintenance"),
                device.get("nextMaintenance"),
                device.getOrDefault("status", "normal"),
                device.get("operator"),
                device.get("remark"),
                Long.parseLong(id)
            );

            if (updated > 0) {
                return ApiResponse.ok(Map.of("success", true, "message", "设备更新成功"));
            } else {
                return ApiResponse.error("设备不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新设备失败: " + e.getMessage());
            return ApiResponse.error("更新设备失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/devices/{id}")
    public ApiResponse<Map<String, Object>> deleteDevice(@PathVariable("id") String id) {
        try {
            String sql = "DELETE FROM equipment WHERE id=? AND tenant_id=1";
            int deleted = jdbcTemplate.update(sql, Long.parseLong(id));

            if (deleted > 0) {
                return ApiResponse.ok(Map.of("success", true, "message", "设备删除成功"));
            } else {
                return ApiResponse.error("设备不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除设备失败: " + e.getMessage());
            return ApiResponse.error("删除设备失败: " + e.getMessage());
        }
    }

    @PostMapping("/devices/batch-delete")
    public ApiResponse<Map<String, Object>> batchDeleteDevices(@RequestBody Map<String, Object> request) {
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
            String sql = "DELETE FROM equipment WHERE id IN (" + placeholders + ") AND tenant_id=1";
            
            int deleted = jdbcTemplate.update(sql, ids.toArray());
            return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了" + deleted + "条记录"));
        } catch (Exception e) {
            System.err.println("批量删除设备失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }

    @PatchMapping("/devices/{id}/enable")
    public ApiResponse<Map<String, Object>> updateDeviceEnabled(@PathVariable("id") String id, @RequestBody Map<String, Object> request) {
        try {
            Object enabledObj = request.get("enabled");
            boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
            String status = enabled ? "normal" : "disabled";
            
            String sql = "UPDATE equipment SET status=?, updated_at=NOW() WHERE id=? AND tenant_id=1";
            int updated = jdbcTemplate.update(sql, status, Long.parseLong(id));

            if (updated > 0) {
                return ApiResponse.ok(Map.of("success", true, "message", "设备状态更新成功"));
            } else {
                return ApiResponse.error("设备不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新设备状态失败: " + e.getMessage());
            return ApiResponse.error("更新设备状态失败: " + e.getMessage());
        }
    }

    @GetMapping("/devices/{id}")
    public ApiResponse<Map<String, Object>> getDeviceById(@PathVariable("id") String id) {
        try {
            String sql = "SELECT id, tenant_id, code, name, model, brand, category, location, purchase_date, warranty_date, maintenance_cycle, last_maintenance, next_maintenance, status, operator, remark, created_at, updated_at FROM equipment WHERE id=? AND tenant_id=1";
            
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql, Long.parseLong(id));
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
                item.put("enabled", "normal".equals(raw.get("status")));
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

    @GetMapping("/devices/simple")
    public ApiResponse<List<Map<String, Object>>> getSimpleDevices() {
        try {
            String sql = "SELECT id, code, name FROM equipment WHERE tenant_id=1 AND status='normal' ORDER BY code";
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql);
            
            List<Map<String, Object>> simpleList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                simpleList.add(item);
            }
            
            return ApiResponse.ok(simpleList);
        } catch (Exception e) {
            System.err.println("查询设备简单列表失败: " + e.getMessage());
            // 返回模拟数据
            List<Map<String, Object>> mockData = Arrays.asList(
                Map.of("id", 1L, "code", "EQ001", "name", "CNC加工中心"),
                Map.of("id", 2L, "code", "EQ002", "name", "注塑机"),
                Map.of("id", 3L, "code", "EQ003", "name", "激光切割机")
            );
            return ApiResponse.ok(mockData);
        }
    }

    @GetMapping("/devices/export")
    public ApiResponse<Map<String, Object>> exportDevices(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status
    ) {
        try {
            StringBuilder sql = new StringBuilder("SELECT id, code, name, model, brand, category, location, purchase_date, warranty_date, maintenance_cycle, last_maintenance, next_maintenance, status, operator, remark, created_at FROM equipment WHERE tenant_id = 1");
            List<Object> params = new ArrayList<>();

            if (code != null && !code.trim().isEmpty()) {
                sql.append(" AND code LIKE ?");
                params.add("%" + code + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                sql.append(" AND name LIKE ?");
                params.add("%" + name + "%");
            }
            if (category != null && !category.trim().isEmpty()) {
                sql.append(" AND category LIKE ?");
                params.add("%" + category + "%");
            }
            if (status != null && !status.trim().isEmpty()) {
                String dbStatus = "enabled".equals(status) ? "normal" : "disabled";
                sql.append(" AND status = ?");
                params.add(dbStatus);
            }

            sql.append(" ORDER BY created_at DESC");

            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql.toString(), params.toArray());

            // 转换为导出格式
            List<Map<String, Object>> exportList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("设备编码", raw.get("code"));
                item.put("设备名称", raw.get("name"));
                item.put("设备型号", raw.get("model"));
                item.put("品牌", raw.get("brand"));
                item.put("设备分类", raw.get("category"));
                item.put("设备位置", raw.get("location"));
                item.put("采购日期", raw.get("purchase_date"));
                item.put("保修到期日", raw.get("warranty_date"));
                item.put("保养周期(天)", raw.get("maintenance_cycle"));
                item.put("上次保养日期", raw.get("last_maintenance"));
                item.put("下次保养日期", raw.get("next_maintenance"));
                item.put("状态", "normal".equals(raw.get("status")) ? "正常" : 
                              "maintenance".equals(raw.get("status")) ? "保养中" :
                              "fault".equals(raw.get("status")) ? "故障" :
                              "scrapped".equals(raw.get("status")) ? "报废" : "停用");
                item.put("操作员", raw.get("operator"));
                item.put("备注", raw.get("remark"));
                item.put("创建时间", raw.get("created_at"));
                exportList.add(item);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("data", exportList);
            result.put("filename", "设备列表_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".xlsx");
            
            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("导出设备列表失败: " + e.getMessage());
            return ApiResponse.error("导出设备列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/devices/categories")
    public ApiResponse<List<String>> getDeviceCategories() {
        try {
            String sql = "SELECT DISTINCT category FROM equipment WHERE category IS NOT NULL AND tenant_id=1 ORDER BY category";
            List<String> categories = jdbcTemplate.queryForList(sql, String.class);
            return ApiResponse.ok(categories);
        } catch (Exception e) {
            System.err.println("查询设备分类失败: " + e.getMessage());
            // 返回默认分类
            List<String> defaultCategories = Arrays.asList("加工设备", "成型设备", "切割设备", "检测设备", "包装设备", "运输设备");
            return ApiResponse.ok(defaultCategories);
        }
    }

    @GetMapping("/tools/usage")
    public ApiResponse<Map<String, Object>> getToolsUsage() {
        try {
            // 返回工具使用情况统计
            Map<String, Object> usage = new HashMap<>();
            
            // 统计总工具数
            String totalSql = "SELECT COUNT(*) FROM material_tool";
            Integer total = jdbcTemplate.queryForObject(totalSql, Integer.class);
            
            // 统计活跃工具数
            String activeSql = "SELECT COUNT(*) FROM material_tool WHERE status='active'";
            Integer active = jdbcTemplate.queryForObject(activeSql, Integer.class);
            
            // 统计停用工具数
            String disabledSql = "SELECT COUNT(*) FROM material_tool WHERE status='disabled'";
            Integer disabled = jdbcTemplate.queryForObject(disabledSql, Integer.class);
            
            // 按分类统计
            String categorySql = "SELECT category, COUNT(*) as count FROM material_tool GROUP BY category";
            List<Map<String, Object>> categoryStats = jdbcTemplate.queryForList(categorySql);
            
            usage.put("total", total != null ? total : 0);
            usage.put("active", active != null ? active : 0);
            usage.put("disabled", disabled != null ? disabled : 0);
            usage.put("categoryStats", categoryStats);
            
            return ApiResponse.ok(usage);
        } catch (Exception e) {
            System.err.println("查询工具使用情况失败: " + e.getMessage());
            // 返回模拟数据
            Map<String, Object> mockUsage = new HashMap<>();
            mockUsage.put("total", 10);
            mockUsage.put("active", 8);
            mockUsage.put("disabled", 2);
            mockUsage.put("categoryStats", Arrays.asList(
                Map.of("category", "紧固件", "count", 3),
                Map.of("category", "切削工具", "count", 2),
                Map.of("category", "润滑剂", "count", 1)
            ));
            return ApiResponse.ok(mockUsage);
        }
    }

    @GetMapping("/tools/{id}")
    public ApiResponse<Map<String, Object>> getToolById(@PathVariable("id") String id) {
        try {
            // 验证ID是否为数字
            if (!id.matches("\\d+")) {
                return ApiResponse.error("无效的工具ID格式");
            }
            
            String sql = "SELECT id, tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at, updated_at FROM material_tool WHERE id=?";
            
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql, Long.parseLong(id));
            if (!result.isEmpty()) {
                Map<String, Object> raw = result.get(0);
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                item.put("model", raw.get("model"));
                item.put("type", raw.get("type"));
                item.put("category", raw.get("category"));
                item.put("spec", raw.get("spec"));
                item.put("unit", raw.get("unit"));
                item.put("billingUnit", raw.get("billing_unit"));
                item.put("brand", raw.get("brand"));
                item.put("customerPartNo", raw.get("customer_part_no"));
                item.put("remark", raw.get("remark"));
                item.put("status", raw.get("status"));
                item.put("enabled", "active".equals(raw.get("status")));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                
                return ApiResponse.ok(item);
            } else {
                return ApiResponse.error("工具不存在");
            }
        } catch (Exception e) {
            System.err.println("查询工具详情失败: " + e.getMessage());
            return ApiResponse.error("查询工具详情失败: " + e.getMessage());
        }
    }

    @GetMapping("/tools/simple")
    public ApiResponse<List<Map<String, Object>>> getSimpleTools() {
        try {
            String sql = "SELECT id, code, name FROM material_tool WHERE status='active' ORDER BY code";
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql);
            
            List<Map<String, Object>> simpleList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                simpleList.add(item);
            }
            
            return ApiResponse.ok(simpleList);
        } catch (Exception e) {
            System.err.println("查询工具简单列表失败: " + e.getMessage());
            // 返回模拟数据
            List<Map<String, Object>> mockData = Arrays.asList(
                Map.of("id", 1L, "code", "TL001", "name", "高强度螺丝"),
                Map.of("id", 2L, "code", "TL002", "name", "精密钻头"),
                Map.of("id", 3L, "code", "TL003", "name", "润滑油")
            );
            return ApiResponse.ok(mockData);
        }
    }

    @GetMapping("/tools/categories")
    public ApiResponse<List<String>> getToolCategories() {
        try {
            String sql = "SELECT DISTINCT category FROM material_tool WHERE category IS NOT NULL ORDER BY category";
            List<String> categories = jdbcTemplate.queryForList(sql, String.class);
            return ApiResponse.ok(categories);
        } catch (Exception e) {
            System.err.println("查询工具分类失败: " + e.getMessage());
            // 返回默认分类
            List<String> defaultCategories = Arrays.asList("紧固件", "切削工具", "润滑剂", "测量工具", "安全防护", "清洁用品");
            return ApiResponse.ok(defaultCategories);
        }
    }

    @GetMapping("/tools/export")
    public ApiResponse<Map<String, Object>> exportTools(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status
    ) {
        try {
            StringBuilder sql = new StringBuilder("SELECT id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at FROM material_tool WHERE 1=1");
            List<Object> params = new ArrayList<>();

            if (code != null && !code.trim().isEmpty()) {
                sql.append(" AND code LIKE ?");
                params.add("%" + code + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                sql.append(" AND name LIKE ?");
                params.add("%" + name + "%");
            }
            if (category != null && !category.trim().isEmpty()) {
                sql.append(" AND category = ?");
                params.add(category);
            }
            if (status != null && !status.trim().isEmpty()) {
                String dbStatus = "enabled".equals(status) ? "active" : "disabled";
                sql.append(" AND status = ?");
                params.add(dbStatus);
            }

            sql.append(" ORDER BY created_at DESC");

            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql.toString(), params.toArray());

            // 转换为导出格式
            List<Map<String, Object>> exportList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("工具编码", raw.get("code"));
                item.put("工具名称", raw.get("name"));
                item.put("工具型号", raw.get("model"));
                item.put("工具类型", raw.get("type"));
                item.put("工具分类", raw.get("category"));
                item.put("规格/尺寸", raw.get("spec"));
                item.put("单位", raw.get("unit"));
                item.put("对账单位", raw.get("billing_unit"));
                item.put("品牌", raw.get("brand"));
                item.put("客户料号", raw.get("customer_part_no"));
                item.put("状态", "active".equals(raw.get("status")) ? "启用" : "停用");
                item.put("备注", raw.get("remark"));
                item.put("创建时间", raw.get("created_at"));
                exportList.add(item);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("data", exportList);
            result.put("filename", "工具列表_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".xlsx");
            
            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("导出工具列表失败: " + e.getMessage());
            return ApiResponse.error("导出工具列表失败: " + e.getMessage());
        }
    }

    private Map<String, Object> createMockTool(Long id, String code, String name, String spec, String category, String unit, String brand, String status) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("code", code);
        item.put("name", name);
        item.put("model", "");
        item.put("type", "tool");
        item.put("category", category);
        item.put("spec", spec);
        item.put("unit", unit);
        item.put("billingUnit", unit);
        item.put("brand", brand);
        item.put("customerPartNo", "");
        item.put("remark", "");
        item.put("status", status);
        item.put("enabled", "active".equals(status));
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
    }

    private Map<String, Object> createMockDevice(Long id, String code, String name, String model, String brand, String category, String location, String status, String operator) {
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
        item.put("enabled", "normal".equals(status));
        item.put("operator", operator);
        item.put("remark", "设备运行正常");
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
    }
}