package com.example.mes.devices;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/equipment/devices/usage")
public class EquipmentUsageController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "equipmentCode", required = false) String equipmentCode,
            @RequestParam(value = "operator", required = false) String operator,
            @RequestParam(value = "workOrder", required = false) String workOrder
    ) {
        try {
            System.out.println("=== 开始查询设备使用记录真实数据 ===");
            
            // 构建查询条件
            StringBuilder whereClause = new StringBuilder("WHERE 1=1");
            List<Object> params = new ArrayList<>();

            if (equipmentCode != null && !equipmentCode.trim().isEmpty()) {
                whereClause.append(" AND equipment_code LIKE ?");
                params.add("%" + equipmentCode + "%");
            }
            if (operator != null && !operator.trim().isEmpty()) {
                whereClause.append(" AND operator LIKE ?");
                params.add("%" + operator + "%");
            }
            if (workOrder != null && !workOrder.trim().isEmpty()) {
                whereClause.append(" AND work_order LIKE ?");
                params.add("%" + workOrder + "%");
            }

            // 先查询总数
            String countSql = "SELECT COUNT(*) FROM equipment_usage " + whereClause.toString();
            System.out.println("=== 执行设备使用记录总数 SQL: " + countSql + " ===");
            System.out.println("=== 总数查询参数: " + params + " ===");
            Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
            System.out.println("=== 查询到的总数: " + total + " ===");
            
            // 计算分页参数
            int offset = (page - 1) * size;
            
            // 查询分页数据
            String dataSql = "SELECT * FROM equipment_usage " + 
                            whereClause.toString() + " ORDER BY id DESC LIMIT ? OFFSET ?";
            List<Object> dataParams = new ArrayList<>(params);
            dataParams.add(size);
            dataParams.add(offset);
            
            System.out.println("=== 执行设备使用记录分页 SQL: " + dataSql + " ===");
            System.out.println("=== 参数: " + dataParams + " ===");
            
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
            System.out.println("=== 设备使用记录查询结果数量: " + rawList.size() + " ===");

            // 转换字段名为前端期望的格式
            List<Map<String, Object>> convertedList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("equipmentId", raw.get("equipment_id"));
                item.put("code", raw.get("equipment_code")); // 前端期望的字段名
                item.put("name", raw.get("equipment_name")); // 前端期望的字段名
                item.put("model", ""); // 设备型号，暂时为空
                item.put("operator", raw.get("operator"));
                item.put("receiver", raw.get("operator")); // 前端期望的字段名，使用operator作为receiver
                item.put("ioDate", raw.get("start_time")); // 前端期望的字段名
                item.put("date", raw.get("start_time")); // 前端可能用这个字段
                item.put("type", getUsageType(raw.get("status"))); // 转换状态为类型
                item.put("typeText", getUsageTypeText(raw.get("status"))); // 前端期望的字段名
                item.put("startTime", raw.get("start_time"));
                item.put("endTime", raw.get("end_time"));
                item.put("duration", raw.get("duration"));
                item.put("workOrder", raw.get("work_order"));
                item.put("productCode", raw.get("product_code"));
                item.put("quantity", raw.get("quantity"));
                item.put("status", raw.get("status"));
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
            
            System.out.println("=== 设备使用记录查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + convertedList.size() + " ===");
            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("查询设备使用记录失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("查询设备使用记录失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getById(@PathVariable("id") Long id) {
        try {
            String sql = "SELECT * FROM equipment_usage WHERE id=?";
            Map<String, Object> raw = jdbcTemplate.queryForMap(sql, id);

            Map<String, Object> item = new HashMap<>();
            item.put("id", raw.get("id"));
            item.put("tenantId", raw.get("tenant_id"));
            item.put("equipmentId", raw.get("equipment_id"));
            item.put("code", raw.get("equipment_code"));
            item.put("name", raw.get("equipment_name"));
            item.put("model", "");
            item.put("operator", raw.get("operator"));
            item.put("receiver", raw.get("operator"));
            item.put("ioDate", raw.get("start_time"));
            item.put("type", getUsageType(raw.get("status")));
            item.put("typeText", getUsageTypeText(raw.get("status")));
            item.put("startTime", raw.get("start_time"));
            item.put("endTime", raw.get("end_time"));
            item.put("duration", raw.get("duration"));
            item.put("workOrder", raw.get("work_order"));
            item.put("productCode", raw.get("product_code"));
            item.put("quantity", raw.get("quantity"));
            item.put("status", raw.get("status"));
            item.put("remark", raw.get("remark"));
            item.put("createdAt", raw.get("created_at"));
            item.put("updatedAt", raw.get("updated_at"));

            return ApiResponse.ok(item);
        } catch (Exception e) {
            System.err.println("查询设备使用记录详情失败: " + e.getMessage());
            return ApiResponse.error("设备使用记录详情查询失败: " + e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<String> create(@RequestBody Map<String, Object> usage) {
        System.out.println("=== 创建设备使用记录 ===");
        System.out.println("接收到的数据: " + usage);
        
        try {
            // 动态检测表字段
            Set<String> availableFields = getTableColumns("equipment_usage");
            System.out.println("可用字段: " + availableFields);
            
            // 生成设备编号（如果没有提供）
            String equipmentCode = (String) usage.get("code");
            if (equipmentCode == null || equipmentCode.trim().isEmpty()) {
                equipmentCode = generateEquipmentCode();
            }
            
            // 构建动态SQL
            StringBuilder sql = new StringBuilder("INSERT INTO equipment_usage (");
            List<Object> params = new ArrayList<>();
            boolean firstField = true;
            
            // 设备编号
            if (availableFields.contains("equipment_code")) {
                if (!firstField) sql.append(", ");
                sql.append("equipment_code");
                params.add(equipmentCode);
                firstField = false;
            }
            
            // 设备名称 (前端字段: name)
            if (availableFields.contains("equipment_name") && usage.get("name") != null) {
                if (!firstField) sql.append(", ");
                sql.append("equipment_name");
                params.add(usage.get("name"));
                firstField = false;
            }
            
            // 操作人/领用人 (前端字段: receiver)
            if (availableFields.contains("operator") && usage.get("receiver") != null) {
                if (!firstField) sql.append(", ");
                sql.append("operator");
                params.add(usage.get("receiver"));
                firstField = false;
            }
            
            // 开始时间 (前端字段: ioDate)
            if (availableFields.contains("start_time") && usage.get("ioDate") != null) {
                if (!firstField) sql.append(", ");
                sql.append("start_time");
                params.add(usage.get("ioDate"));
                firstField = false;
            }
            
            // 状态 (前端字段: type)
            if (availableFields.contains("status")) {
                if (!firstField) sql.append(", ");
                sql.append("status");
                String type = (String) usage.get("type");
                params.add(convertTypeToStatus(type));
                firstField = false;
            }
            
            // 备注
            if (availableFields.contains("remark") && usage.get("remark") != null) {
                if (!firstField) sql.append(", ");
                sql.append("remark");
                params.add(usage.get("remark"));
                firstField = false;
            }
            
            // 创建时间
            if (availableFields.contains("created_at")) {
                if (!firstField) sql.append(", ");
                sql.append("created_at");
                params.add(new java.sql.Timestamp(System.currentTimeMillis()));
                firstField = false;
            }
            
            // 更新时间
            if (availableFields.contains("updated_at")) {
                if (!firstField) sql.append(", ");
                sql.append("updated_at");
                params.add(new java.sql.Timestamp(System.currentTimeMillis()));
                firstField = false;
            }
            
            sql.append(") VALUES (");
            for (int i = 0; i < params.size(); i++) {
                if (i > 0) sql.append(", ");
                sql.append("?");
            }
            sql.append(")");
            
            System.out.println("执行SQL: " + sql.toString());
            System.out.println("参数: " + params);
            
            jdbcTemplate.update(sql.toString(), params.toArray());
            
            System.out.println("设备使用记录创建成功");
            return ApiResponse.ok("设备使用记录创建成功");
        } catch (Exception e) {
            System.err.println("创建设备使用记录失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("创建设备使用记录失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<String> update(@PathVariable("id") Long id, @RequestBody Map<String, Object> usage) {
        try {
            String sql = "UPDATE equipment_usage SET equipment_id=?, equipment_code=?, equipment_name=?, operator=?, start_time=?, end_time=?, duration=?, work_order=?, product_code=?, quantity=?, status=?, remark=?, updated_at=NOW() WHERE id=?";
            
            int updated = jdbcTemplate.update(sql,
                usage.get("equipmentId"),
                usage.get("equipmentCode"),
                usage.get("equipmentName"),
                usage.get("operator"),
                usage.get("startTime"),
                usage.get("endTime"),
                usage.get("duration"),
                usage.get("workOrder"),
                usage.get("productCode"),
                usage.get("quantity"),
                usage.get("status"),
                usage.get("remark"),
                id
            );

            if (updated > 0) {
                return ApiResponse.ok("设备使用记录更新成功");
            } else {
                return ApiResponse.error("设备使用记录不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新设备使用记录失败: " + e.getMessage());
            return ApiResponse.error("更新设备使用记录失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable("id") Long id) {
        try {
            String sql = "DELETE FROM equipment_usage WHERE id=?";
            int deleted = jdbcTemplate.update(sql, id);

            if (deleted > 0) {
                return ApiResponse.ok("设备使用记录删除成功");
            } else {
                return ApiResponse.error("设备使用记录不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除设备使用记录失败: " + e.getMessage());
            return ApiResponse.error("删除设备使用记录失败: " + e.getMessage());
        }
    }

    private void insertTestUsageData() {
        try {
            System.out.println("开始插入设备使用记录测试数据...");
            
            String insertSql = "INSERT INTO equipment_usage (tenant_id, equipment_id, equipment_code, equipment_name, operator, start_time, end_time, duration, work_order, product_code, quantity, status, remark, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
            
            // 插入测试数据
            Object[][] testData = {
                {1L, 1L, "EQ001", "CNC加工中心", "操作员张三", "2024-09-23 08:00:00", "2024-09-23 16:00:00", 480, "WO001", "PROD001", 100, "completed", "正常生产"},
                {1L, 2L, "EQ002", "注塑机", "操作员李四", "2024-09-23 09:00:00", "2024-09-23 17:00:00", 480, "WO002", "PROD002", 200, "completed", "正常生产"},
                {1L, 3L, "EQ003", "激光切割机", "操作员王五", "2024-09-23 10:00:00", "2024-09-23 18:00:00", 480, "WO003", "PROD003", 150, "completed", "正常生产"},
                {1L, 4L, "EQ004", "焊接机器人", "操作员赵六", "2024-09-24 08:00:00", "2024-09-24 16:00:00", 480, "WO004", "PROD004", 80, "in_progress", "正在生产"},
                {1L, 5L, "EQ005", "包装机", "操作员孙七", "2024-09-24 09:00:00", "2024-09-24 17:00:00", 480, "WO005", "PROD005", 300, "in_progress", "正在生产"}
            };
            
            for (Object[] data : testData) {
                jdbcTemplate.update(insertSql, data);
            }
            
            System.out.println("成功插入 " + testData.length + " 条设备使用记录测试数据");
            
        } catch (Exception e) {
            System.err.println("插入设备使用记录测试数据失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getUsageType(Object status) {
        if (status == null) return "use_out";
        String statusStr = status.toString();
        switch (statusStr) {
            case "completed": return "use_in";
            case "in_progress": return "use_out";
            case "running": return "use_out";
            default: return "use_out";
        }
    }
    
    private String getUsageTypeText(Object status) {
        if (status == null) return "使用出库";
        String statusStr = status.toString();
        switch (statusStr) {
            case "completed": return "使用入库";
            case "in_progress": return "使用出库";
            case "running": return "使用出库";
            default: return "使用出库";
        }
    }

    private Map<String, Object> createMockUsage(Long id, String equipmentCode, String equipmentName, String operator, String workOrder, String productCode, Integer quantity) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("tenantId", 1L);
        item.put("equipmentId", id);
        item.put("code", equipmentCode); // 修改为前端期望的字段名
        item.put("name", equipmentName); // 修改为前端期望的字段名
        item.put("model", ""); // 设备型号
        item.put("operator", operator);
        item.put("receiver", operator); // 前端期望的字段名
        item.put("ioDate", "2024-09-23"); // 前端期望的字段名
        item.put("date", "2024-09-23"); // 前端可能用这个字段
        item.put("type", "use_in");
        item.put("typeText", "使用入库"); // 前端期望的字段名
        item.put("startTime", "2024-09-23 08:00:00");
        item.put("endTime", "2024-09-23 16:00:00");
        item.put("duration", 480);
        item.put("workOrder", workOrder);
        item.put("productCode", productCode);
        item.put("quantity", quantity);
        item.put("status", "completed");
        item.put("remark", "正常生产");
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
    }

    @PostMapping("/batch-delete")
    public ApiResponse<String> batchDelete(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> ids = (List<Object>) request.get("ids");
            if (ids == null || ids.isEmpty()) {
                return ApiResponse.error("请选择要删除的记录");
            }

            // 转换ID类型，支持字符串和数字
            List<Long> longIds = new ArrayList<>();
            for (Object id : ids) {
                if (id instanceof Number) {
                    longIds.add(((Number) id).longValue());
                } else if (id instanceof String) {
                    try {
                        longIds.add(Long.parseLong((String) id));
                    } catch (NumberFormatException e) {
                        System.err.println("无效的ID格式: " + id);
                        continue;
                    }
                }
            }

            if (longIds.isEmpty()) {
                return ApiResponse.error("没有有效的ID");
            }

            String sql = "DELETE FROM equipment_usage WHERE id IN (" + 
                String.join(",", Collections.nCopies(longIds.size(), "?")) + 
                ")";
            
            int deleted = jdbcTemplate.update(sql, longIds.toArray());
            return ApiResponse.ok("成功删除 " + deleted + " 条记录");
            
        } catch (Exception e) {
            System.err.println("批量删除设备使用记录失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }
    
    // 获取表字段信息
    private Set<String> getTableColumns(String tableName) {
        try {
            String sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
            List<String> columns = jdbcTemplate.queryForList(sql, String.class, tableName);
            return new HashSet<>(columns);
        } catch (Exception e) {
            System.err.println("获取表字段失败: " + e.getMessage());
            return new HashSet<>();
        }
    }
    
    // 生成设备编号
    private String generateEquipmentCode() {
        try {
            String sql = "SELECT equipment_code FROM equipment_usage WHERE equipment_code LIKE 'EQ%' ORDER BY equipment_code DESC LIMIT 1";
            List<String> codes = jdbcTemplate.queryForList(sql, String.class);
            if (codes.isEmpty()) {
                return "EQ001";
            }
            String lastCode = codes.get(0);
            int num = Integer.parseInt(lastCode.substring(2)) + 1;
            return String.format("EQ%03d", num);
        } catch (Exception e) {
            System.err.println("生成设备编号失败: " + e.getMessage());
            return "EQ001";
        }
    }
    
    // 转换前端类型到后端状态
    private String convertTypeToStatus(String type) {
        if (type == null) return "completed";
        switch (type) {
            case "use_in": return "in_use";
            case "use_out": return "returned";
            case "repair_in": return "repair";
            case "repair_out": return "repaired";
            case "scrap_in": return "scrapped";
            default: return "completed";
        }
    }
}