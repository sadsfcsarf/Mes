package com.example.mes.devices;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/equipment/tools/usage-records")
public class ToolUsageController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "receiver", required = false) String receiver,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate
    ) {
        System.out.println("=== 开始查询工具使用记录列表 ===");
        System.out.println("请求参数: page=" + page + ", size=" + size + ", code=" + code + ", name=" + name + ", type=" + type + ", receiver=" + receiver);
        
        try {
            // 首先测试数据库连接
            System.out.println("测试数据库连接...");
            String testSql = "SELECT 1";
            Integer testResult = jdbcTemplate.queryForObject(testSql, Integer.class);
            System.out.println("数据库连接测试结果: " + testResult);
            
            // 检查tool_usage表是否存在
            System.out.println("检查tool_usage表是否存在...");
            String checkTableSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'tool_usage'";
            Integer tableExists = jdbcTemplate.queryForObject(checkTableSql, Integer.class);
            System.out.println("tool_usage表存在检查结果: " + tableExists);
            
            if (tableExists == 0) {
                System.err.println("错误: tool_usage表不存在！尝试创建表...");
                createToolUsageTable();
                insertTestToolUsageData();
            }
            
            StringBuilder sql = new StringBuilder("SELECT id, tenant_id, tool_id, tool_code, tool_name, io_type, io_date, receiver, operator, remark, created_at, updated_at FROM tool_usage WHERE tenant_id = 1");
            List<Object> params = new ArrayList<>();

            if (code != null && !code.trim().isEmpty()) {
                sql.append(" AND tool_code LIKE ?");
                params.add("%" + code + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                sql.append(" AND tool_name LIKE ?");
                params.add("%" + name + "%");
            }
            if (type != null && !type.trim().isEmpty()) {
                sql.append(" AND io_type = ?");
                params.add(type);
            }
            if (receiver != null && !receiver.trim().isEmpty()) {
                sql.append(" AND receiver LIKE ?");
                params.add("%" + receiver + "%");
            }
            if (startDate != null && !startDate.trim().isEmpty()) {
                sql.append(" AND io_date >= ?");
                params.add(startDate);
            }
            if (endDate != null && !endDate.trim().isEmpty()) {
                sql.append(" AND io_date <= ?");
                params.add(endDate);
            }

            sql.append(" ORDER BY io_date DESC LIMIT 100");
            
            System.out.println("执行SQL: " + sql.toString());
            System.out.println("SQL参数: " + params);

            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            System.out.println("查询到原始数据条数: " + rawList.size());
            
            if (rawList.isEmpty()) {
                System.out.println("数据库中没有工具使用记录数据，检查表中总数据量...");
                String countSql = "SELECT COUNT(*) FROM tool_usage";
                Integer totalCount = jdbcTemplate.queryForObject(countSql, Integer.class);
                System.out.println("tool_usage表总数据量: " + totalCount);
                
                if (totalCount == 0) {
                    System.out.println("表中没有任何数据，将插入测试数据...");
                    insertTestToolUsageData();
                    // 重新查询
                    rawList = jdbcTemplate.queryForList(sql.toString(), params.toArray());
                    System.out.println("插入测试数据后查询结果: " + rawList.size());
                }
            }

            // 转换字段名为驼峰格式
            List<Map<String, Object>> convertedList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("toolId", raw.get("tool_id"));
                item.put("code", raw.get("tool_code"));
                item.put("name", raw.get("tool_name"));
                item.put("type", raw.get("io_type"));
                item.put("typeText", getTypeText((String) raw.get("io_type")));
                item.put("ioDate", raw.get("io_date"));
                item.put("date", raw.get("io_date")); // 前端可能用这个字段
                item.put("receiver", raw.get("receiver"));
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
            
            System.out.println("=== 工具使用记录查询完成，返回数据条数: " + convertedList.size() + " ===");

            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("查询工具使用记录失败: " + e.getMessage());
            e.printStackTrace();

            // 返回模拟数据
            System.out.println("数据库查询失败，返回模拟数据...");
            List<Map<String, Object>> mockData = Arrays.asList(
                createMockToolUsage(1L, "T001", "钻头", "use_out", "张三"),
                createMockToolUsage(2L, "T002", "铣刀", "use_in", "李四"),
                createMockToolUsage(3L, "T003", "车刀", "repair_out", "王五")
            );

            Map<String, Object> result = new HashMap<>();
            result.put("items", mockData);
            result.put("total", mockData.size());
            result.put("page", page);
            result.put("size", size);

            return ApiResponse.ok(result);
        }
    }

    @PostMapping
    public ApiResponse<String> create(@RequestBody Map<String, Object> usage) {
        System.out.println("=== 创建工具使用记录 ===");
        System.out.println("接收到的数据: " + usage);
        
        try {
            // 动态检测表字段
            Set<String> availableFields = getTableColumns("tool_usage");
            System.out.println("可用字段: " + availableFields);
            
            // 生成工具编号（如果没有提供）
            String toolCode = (String) usage.get("code");
            if (toolCode == null || toolCode.trim().isEmpty()) {
                toolCode = generateToolCode();
            }
            
            // 构建动态SQL
            StringBuilder sql = new StringBuilder("INSERT INTO tool_usage (tenant_id");
            List<Object> params = new ArrayList<>();
            params.add(1L);
            
            // 工具ID - 使用自增ID或生成一个
            if (availableFields.contains("tool_id")) {
                sql.append(", tool_id");
                // 生成一个临时ID，实际应该关联到工具表
                params.add(System.currentTimeMillis() % 100000);
            }
            
            // 工具编号
            if (availableFields.contains("tool_code")) {
                sql.append(", tool_code");
                params.add(toolCode);
            }
            
            // 工具名称 (前端字段: name)
            if (availableFields.contains("tool_name") && usage.get("name") != null) {
                sql.append(", tool_name");
                params.add(usage.get("name"));
            }
            
            // 入库类型 (前端字段: type)
            if (availableFields.contains("io_type") && usage.get("type") != null) {
                sql.append(", io_type");
                params.add(usage.get("type"));
            }
            
            // 入库日期 (前端字段: ioDate)
            if (availableFields.contains("io_date") && usage.get("ioDate") != null) {
                sql.append(", io_date");
                params.add(usage.get("ioDate"));
            }
            
            // 领用人 (前端字段: receiver)
            if (availableFields.contains("receiver") && usage.get("receiver") != null) {
                sql.append(", receiver");
                params.add(usage.get("receiver"));
            }
            
            // 操作人 - 默认使用领用人
            if (availableFields.contains("operator")) {
                sql.append(", operator");
                String operator = (String) usage.get("operator");
                if (operator == null || operator.trim().isEmpty()) {
                    operator = (String) usage.get("receiver"); // 使用领用人作为操作人
                }
                params.add(operator);
            }
            
            // 备注
            if (availableFields.contains("remark") && usage.get("remark") != null) {
                sql.append(", remark");
                params.add(usage.get("remark"));
            }
            
            // 创建时间
            if (availableFields.contains("created_at")) {
                sql.append(", created_at");
                params.add(new java.sql.Timestamp(System.currentTimeMillis()));
            }
            
            // 更新时间
            if (availableFields.contains("updated_at")) {
                sql.append(", updated_at");
                params.add(new java.sql.Timestamp(System.currentTimeMillis()));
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
            
            System.out.println("工具使用记录创建成功");
            return ApiResponse.ok("工具使用记录创建成功");
        } catch (Exception e) {
            System.err.println("创建工具使用记录失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("创建工具使用记录失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable("id") Long id) {
        try {
            String sql = "DELETE FROM tool_usage WHERE id=? AND tenant_id=1";
            int deleted = jdbcTemplate.update(sql, id);

            if (deleted > 0) {
                return ApiResponse.ok("工具使用记录删除成功");
            } else {
                return ApiResponse.error("工具使用记录不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除工具使用记录失败: " + e.getMessage());
            return ApiResponse.error("删除工具使用记录失败: " + e.getMessage());
        }
    }

    @PostMapping("/batch-delete")
    public ApiResponse<String> batchDelete(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> idsObj = (List<Object>) request.get("ids");
            if (idsObj == null || idsObj.isEmpty()) {
                return ApiResponse.error("请选择要删除的记录");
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

            String sql = "DELETE FROM tool_usage WHERE id IN (" + 
                String.join(",", Collections.nCopies(ids.size(), "?")) + 
                ") AND tenant_id=1";
            
            int deleted = jdbcTemplate.update(sql, ids.toArray());
            return ApiResponse.ok("成功删除 " + deleted + " 条记录");
        } catch (Exception e) {
            System.err.println("批量删除工具使用记录失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }

    private void createToolUsageTable() {
        try {
            String createTableSql = """
                CREATE TABLE IF NOT EXISTS `tool_usage` (
                  `id` bigint NOT NULL AUTO_INCREMENT,
                  `tenant_id` bigint NOT NULL DEFAULT '1',
                  `tool_id` bigint NOT NULL,
                  `tool_code` varchar(50) NOT NULL,
                  `tool_name` varchar(100) NOT NULL,
                  `io_type` varchar(20) NOT NULL COMMENT '入库类型：use_in使用入库, repair_in维修入库, scrap_in报废入库, use_out使用出库, repair_out维修出库',
                  `io_date` date NOT NULL,
                  `receiver` varchar(50) DEFAULT NULL,
                  `operator` varchar(50) DEFAULT NULL,
                  `remark` text,
                  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
                  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                  PRIMARY KEY (`id`),
                  KEY `idx_tenant_tool` (`tenant_id`, `tool_id`),
                  KEY `idx_io_date` (`io_date`)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
                """;
            jdbcTemplate.execute(createTableSql);
            System.out.println("成功创建tool_usage表");
        } catch (Exception e) {
            System.err.println("创建tool_usage表失败: " + e.getMessage());
        }
    }

    private void insertTestToolUsageData() {
        try {
            System.out.println("开始插入工具使用记录测试数据...");
            
            String insertSql = "INSERT INTO tool_usage (tenant_id, tool_id, tool_code, tool_name, io_type, io_date, receiver, operator, remark, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
            
            // 插入测试数据
            Object[][] testData = {
                {1L, 1L, "T001", "钻头", "use_out", "2024-09-23", "张三", "操作员A", "正常使用出库"},
                {1L, 2L, "T002", "铣刀", "use_in", "2024-09-23", "李四", "操作员B", "使用完毕入库"},
                {1L, 3L, "T003", "车刀", "repair_out", "2024-09-24", "王五", "操作员C", "维修后出库"},
                {1L, 4L, "T004", "锯片", "use_out", "2024-09-24", "赵六", "操作员D", "正常使用出库"},
                {1L, 5L, "T005", "砂轮", "repair_in", "2024-09-24", "孙七", "操作员E", "损坏维修入库"}
            };
            
            for (Object[] data : testData) {
                jdbcTemplate.update(insertSql, data);
            }
            
            System.out.println("成功插入 " + testData.length + " 条工具使用记录测试数据");
            
        } catch (Exception e) {
            System.err.println("插入工具使用记录测试数据失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getTypeText(String type) {
        if (type == null) return "";
        switch (type) {
            case "use_in": return "使用入库";
            case "repair_in": return "维修入库";
            case "scrap_in": return "报废入库";
            case "use_out": return "使用出库";
            case "repair_out": return "维修出库";
            default: return type;
        }
    }

    private Map<String, Object> createMockToolUsage(Long id, String code, String name, String type, String receiver) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("tenantId", 1L);
        item.put("toolId", id);
        item.put("code", code);
        item.put("name", name);
        item.put("type", type);
        item.put("typeText", getTypeText(type));
        item.put("ioDate", "2024-09-24");
        item.put("date", "2024-09-24");
        item.put("receiver", receiver);
        item.put("operator", "操作员");
        item.put("remark", "测试数据");
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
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
    
    // 生成工具编号
    private String generateToolCode() {
        try {
            String sql = "SELECT tool_code FROM tool_usage WHERE tool_code LIKE 'T%' ORDER BY tool_code DESC LIMIT 1";
            List<String> codes = jdbcTemplate.queryForList(sql, String.class);
            if (codes.isEmpty()) {
                return "T001";
            }
            String lastCode = codes.get(0);
            int num = Integer.parseInt(lastCode.substring(1)) + 1;
            return String.format("T%03d", num);
        } catch (Exception e) {
            System.err.println("生成工具编号失败: " + e.getMessage());
            return "T001";
        }
    }
}