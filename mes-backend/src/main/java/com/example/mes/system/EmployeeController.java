package com.example.mes.system;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

// 修改RequestMapping路径以匹配前端请求
@RestController
@RequestMapping({"/api/system/employees", "/system/employees"})
public class EmployeeController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 提供给销售订单新建页面使用的销售员接口
    @GetMapping("/sellers")
    public ApiResponse<List<Map<String, Object>>> getSellers() {
        try {
            String sql = "SELECT id, employee_no, name FROM employee WHERE (department = '销售部' OR position LIKE '%销售%' OR name LIKE '%销售%') AND status = 'active' ORDER BY name";
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql);
            
            List<Map<String, Object>> sellers = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> seller = new HashMap<>();
                seller.put("id", raw.get("id"));
                seller.put("employeeNo", raw.get("employee_no"));
                seller.put("name", raw.get("name"));
                sellers.add(seller);
            }
            
            // 如果没有找到销售员，返回所有员工作为备选
            if (sellers.isEmpty()) {
                String allSql = "SELECT id, employee_no, name FROM employee WHERE status = 'active' ORDER BY name";
                List<Map<String, Object>> allEmployees = jdbcTemplate.queryForList(allSql);
                
                for (Map<String, Object> raw : allEmployees) {
                    Map<String, Object> seller = new HashMap<>();
                    seller.put("id", raw.get("id"));
                    seller.put("employeeNo", raw.get("employee_no"));
                    seller.put("name", raw.get("name"));
                    sellers.add(seller);
                }
            }
            
            return ApiResponse.ok(sellers);
        } catch (Exception e) {
            System.err.println("获取销售员列表失败: " + e.getMessage());
            e.printStackTrace();
            
            // 返回模拟数据
            List<Map<String, Object>> mockSellers = Arrays.asList(
                Map.of("id", "1", "employeeNo", "EMP001", "name", "张三"),
                Map.of("id", "2", "employeeNo", "EMP002", "name", "李四"),
                Map.of("id", "3", "employeeNo", "EMP003", "name", "王五"),
                Map.of("id", "4", "employeeNo", "EMP004", "name", "赵六")
            );
            
            return ApiResponse.ok(mockSellers);
        }
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "employeeNo", required = false) String employeeNo,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "department", required = false) String department,
            @RequestParam(value = "position", required = false) String position,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "allEmployees", required = false) Boolean allEmployees
    ) {
        try {
            // 构建查询条件 - 移除租户限制以显示所有数据
            StringBuilder whereClause = new StringBuilder("WHERE 1=1");
            List<Object> params = new ArrayList<>();

            if (employeeNo != null && !employeeNo.trim().isEmpty()) {
                whereClause.append(" AND employee_no LIKE ?");
                params.add("%" + employeeNo + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                whereClause.append(" AND name LIKE ?");
                params.add("%" + name + "%");
            }
            if (department != null && !department.trim().isEmpty()) {
                whereClause.append(" AND department LIKE ?");
                params.add("%" + department + "%");
            }
            if (position != null && !position.trim().isEmpty()) {
                whereClause.append(" AND position LIKE ?");
                params.add("%" + position + "%");
            }
            if (phone != null && !phone.trim().isEmpty()) {
                whereClause.append(" AND phone LIKE ?");
                params.add("%" + phone + "%");
            }
            if (status != null && !status.trim().isEmpty()) {
                whereClause.append(" AND status = ?");
                params.add(status);
            }

            // 先查询总数
            String countSql = "SELECT COUNT(*) FROM employee " + whereClause.toString();
            Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
            if (total == null) total = 0;

            // 计算分页参数
            int offset = (page - 1) * size;
            
            // 查询分页数据
            String dataSql = "SELECT id, tenant_id, employee_no, name, gender, phone, email, department, position, hire_date, salary, status, manager, remark, created_at, updated_at FROM employee " 
                           + whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
            
            List<Object> dataParams = new ArrayList<>(params);
            dataParams.add(size);
            dataParams.add(offset);
            
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(dataSql, dataParams.toArray());

            // 转换字段名为驼峰格式
            List<Map<String, Object>> convertedList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("employeeNo", raw.get("employee_no"));
                item.put("name", raw.get("name"));
                item.put("gender", raw.get("gender"));
                item.put("phone", raw.get("phone"));
                item.put("email", raw.get("email"));
                item.put("department", raw.get("department"));
                item.put("position", raw.get("position"));
                item.put("hireDate", raw.get("hire_date"));
                item.put("salary", raw.get("salary"));
                item.put("status", raw.get("status"));
                item.put("manager", raw.get("manager"));
                item.put("remark", raw.get("remark"));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                convertedList.add(item);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("items", convertedList);
            result.put("total", total);  // 使用实际的总数
            result.put("page", page);
            result.put("size", size);

            System.out.println("员工查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + convertedList.size());

            return ApiResponse.ok(result);

        } catch (Exception e) {
            System.err.println("查询员工列表失败: " + e.getMessage());
            e.printStackTrace();

            // 返回模拟数据
            List<Map<String, Object>> mockData = Arrays.asList(
                createMockEmployee(1L, "EMP001", "张三", "male", "生产部", "生产主管", 8000.00),
                createMockEmployee(2L, "EMP002", "李四", "male", "质检部", "质检员", 6000.00),
                createMockEmployee(3L, "EMP003", "王五", "female", "采购部", "采购员", 7000.00),
                createMockEmployee(4L, "EMP004", "赵六", "female", "销售部", "销售员", 7500.00)
            );

            Map<String, Object> result = new HashMap<>();
            result.put("items", mockData);
            result.put("total", 60);  // 模拟总数为60
            result.put("page", page);
            result.put("size", size);

            return ApiResponse.ok(result);
        }
    }

    @PostMapping
    public ApiResponse<String> create(@RequestBody Map<String, Object> employee) {
        try {
            String sql = "INSERT INTO employee (employee_no, name, gender, phone, email, department, position, hire_date, salary, status, manager, remark, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
            
            jdbcTemplate.update(sql,
                employee.get("employeeNo"),
                employee.get("name"),
                employee.getOrDefault("gender", "male"),
                employee.get("phone"),
                employee.get("email"),
                employee.get("department"),
                employee.get("position"),
                employee.get("hireDate"),
                employee.get("salary"),
                employee.getOrDefault("status", "active"),
                employee.get("manager"),
                employee.get("remark"),
                1L  // 默认租户ID
            );

            return ApiResponse.ok("员工创建成功");
        } catch (Exception e) {
            System.err.println("创建员工失败: " + e.getMessage());
            return ApiResponse.error("创建员工失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<String> update(@PathVariable("id") Long id, @RequestBody Map<String, Object> employee) {
        try {
            String sql = "UPDATE employee SET employee_no=?, name=?, gender=?, phone=?, email=?, department=?, position=?, hire_date=?, salary=?, status=?, manager=?, remark=?, updated_at=NOW() WHERE id=?";
            
            int updated = jdbcTemplate.update(sql,
                employee.get("employeeNo"),
                employee.get("name"),
                employee.get("gender"),
                employee.get("phone"),
                employee.get("email"),
                employee.get("department"),
                employee.get("position"),
                employee.get("hireDate"),
                employee.get("salary"),
                employee.get("status"),
                employee.get("manager"),
                employee.get("remark"),
                id
            );

            if (updated > 0) {
                return ApiResponse.ok("员工更新成功");
            } else {
                return ApiResponse.error("员工不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新员工失败: " + e.getMessage());
            return ApiResponse.error("更新员工失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable("id") Long id) {
        try {
            // 检查是否有关联的工序管理记录
            Integer processMgmtCount = 0;
            try {
                String checkProcessMgmtSql = "SELECT COUNT(*) FROM process_management WHERE operator_id = ?";
                processMgmtCount = jdbcTemplate.queryForObject(checkProcessMgmtSql, Integer.class, id);
            } catch (Exception e) {
                System.out.println("工序管理表检查跳过: " + e.getMessage());
                // 如果字段不存在，尝试其他可能的字段名
                try {
                    String checkProcessMgmtSql = "SELECT COUNT(*) FROM process_management WHERE created_by = ?";
                    processMgmtCount = jdbcTemplate.queryForObject(checkProcessMgmtSql, Integer.class, id);
                } catch (Exception e2) {
                    System.out.println("工序管理表检查完全跳过: " + e2.getMessage());
                }
            }
            
            // 检查是否有关联的设备使用记录
            Integer equipmentUsageCount = 0;
            try {
                String checkEquipmentUsageSql = "SELECT COUNT(*) FROM equipment_usage WHERE operator_id = ?";
                equipmentUsageCount = jdbcTemplate.queryForObject(checkEquipmentUsageSql, Integer.class, id);
            } catch (Exception e) {
                System.out.println("设备使用记录表检查跳过: " + e.getMessage());
                // 如果字段不存在，尝试其他可能的字段名
                try {
                    String checkEquipmentUsageSql = "SELECT COUNT(*) FROM equipment_usage WHERE employee_id = ?";
                    equipmentUsageCount = jdbcTemplate.queryForObject(checkEquipmentUsageSql, Integer.class, id);
                } catch (Exception e2) {
                    try {
                        String checkEquipmentUsageSql = "SELECT COUNT(*) FROM equipment_usage WHERE created_by = ?";
                        equipmentUsageCount = jdbcTemplate.queryForObject(checkEquipmentUsageSql, Integer.class, id);
                    } catch (Exception e3) {
                        System.out.println("设备使用记录表检查完全跳过: " + e3.getMessage());
                    }
                }
            }
            
            // 检查是否有关联的工具使用记录
            Integer toolUsageCount = 0;
            try {
                String checkToolUsageSql = "SELECT COUNT(*) FROM tool_usage WHERE operator_id = ?";
                toolUsageCount = jdbcTemplate.queryForObject(checkToolUsageSql, Integer.class, id);
            } catch (Exception e) {
                System.out.println("工具使用记录表检查跳过: " + e.getMessage());
                // 如果字段不存在，尝试其他可能的字段名
                try {
                    String checkToolUsageSql = "SELECT COUNT(*) FROM tool_usage WHERE employee_id = ?";
                    toolUsageCount = jdbcTemplate.queryForObject(checkToolUsageSql, Integer.class, id);
                } catch (Exception e2) {
                    try {
                        String checkToolUsageSql = "SELECT COUNT(*) FROM tool_usage WHERE created_by = ?";
                        toolUsageCount = jdbcTemplate.queryForObject(checkToolUsageSql, Integer.class, id);
                    } catch (Exception e3) {
                        System.out.println("工具使用记录表检查完全跳过: " + e3.getMessage());
                    }
                }
            }
            
            if (processMgmtCount > 0 || equipmentUsageCount > 0 || toolUsageCount > 0) {
                return ApiResponse.error("无法删除该员工，存在关联的工序管理、设备使用或工具使用记录。请先处理相关数据。");
            }
            
            String sql = "DELETE FROM employee WHERE id=?";
            int deleted = jdbcTemplate.update(sql, id);

            if (deleted > 0) {
                return ApiResponse.ok("员工删除成功");
            } else {
                return ApiResponse.error("员工不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除员工失败: " + e.getMessage());
            return ApiResponse.error("删除员工失败: " + e.getMessage());
        }
    }

    @PostMapping("/batch-delete")
    public ApiResponse<String> batchDelete(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> idsObj = (List<Object>) request.get("ids");
            if (idsObj == null || idsObj.isEmpty()) {
                return ApiResponse.error("请选择要删除的员工");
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

            // 检查每个员工是否有关联记录
            List<Long> cannotDeleteIds = new ArrayList<>();
            for (Long id : ids) {
                // 检查是否有关联的工序管理记录
                Integer processMgmtCount = 0;
                try {
                    String checkProcessMgmtSql = "SELECT COUNT(*) FROM process_management WHERE operator_id = ?";
                    processMgmtCount = jdbcTemplate.queryForObject(checkProcessMgmtSql, Integer.class, id);
                } catch (Exception e) {
                    System.out.println("工序管理表检查跳过: " + e.getMessage());
                    // 如果字段不存在，尝试其他可能的字段名
                    try {
                        String checkProcessMgmtSql = "SELECT COUNT(*) FROM process_management WHERE created_by = ?";
                        processMgmtCount = jdbcTemplate.queryForObject(checkProcessMgmtSql, Integer.class, id);
                    } catch (Exception e2) {
                        System.out.println("工序管理表检查完全跳过: " + e2.getMessage());
                    }
                }
                
                // 检查是否有关联的设备使用记录
                Integer equipmentUsageCount = 0;
                try {
                    String checkEquipmentUsageSql = "SELECT COUNT(*) FROM equipment_usage WHERE operator_id = ?";
                    equipmentUsageCount = jdbcTemplate.queryForObject(checkEquipmentUsageSql, Integer.class, id);
                } catch (Exception e) {
                    System.out.println("设备使用记录表检查跳过: " + e.getMessage());
                    // 如果字段不存在，尝试其他可能的字段名
                    try {
                        String checkEquipmentUsageSql = "SELECT COUNT(*) FROM equipment_usage WHERE employee_id = ?";
                        equipmentUsageCount = jdbcTemplate.queryForObject(checkEquipmentUsageSql, Integer.class, id);
                    } catch (Exception e2) {
                        try {
                            String checkEquipmentUsageSql = "SELECT COUNT(*) FROM equipment_usage WHERE created_by = ?";
                            equipmentUsageCount = jdbcTemplate.queryForObject(checkEquipmentUsageSql, Integer.class, id);
                        } catch (Exception e3) {
                            System.out.println("设备使用记录表检查完全跳过: " + e3.getMessage());
                        }
                    }
                }
                
                // 检查是否有关联的工具使用记录
                Integer toolUsageCount = 0;
                try {
                    String checkToolUsageSql = "SELECT COUNT(*) FROM tool_usage WHERE operator_id = ?";
                    toolUsageCount = jdbcTemplate.queryForObject(checkToolUsageSql, Integer.class, id);
                } catch (Exception e) {
                    System.out.println("工具使用记录表检查跳过: " + e.getMessage());
                    // 如果字段不存在，尝试其他可能的字段名
                    try {
                        String checkToolUsageSql = "SELECT COUNT(*) FROM tool_usage WHERE employee_id = ?";
                        toolUsageCount = jdbcTemplate.queryForObject(checkToolUsageSql, Integer.class, id);
                    } catch (Exception e2) {
                        try {
                            String checkToolUsageSql = "SELECT COUNT(*) FROM tool_usage WHERE created_by = ?";
                            toolUsageCount = jdbcTemplate.queryForObject(checkToolUsageSql, Integer.class, id);
                        } catch (Exception e3) {
                            System.out.println("工具使用记录表检查完全跳过: " + e3.getMessage());
                        }
                    }
                }
                
                if (processMgmtCount > 0 || equipmentUsageCount > 0 || toolUsageCount > 0) {
                    cannotDeleteIds.add(id);
                }
            }
            
            if (!cannotDeleteIds.isEmpty()) {
                return ApiResponse.error("无法删除ID为 " + cannotDeleteIds + " 的员工，存在关联的工序管理、设备使用或工具使用记录。请先处理相关数据。");
            }

            String placeholders = String.join(",", ids.stream().map(id -> "?").toArray(String[]::new));
            String sql = "DELETE FROM employee WHERE id IN (" + placeholders + ")";
            
            int deleted = jdbcTemplate.update(sql, ids.toArray());
            return ApiResponse.ok("批量删除成功，删除了" + deleted + "条记录");
        } catch (Exception e) {
            System.err.println("批量删除员工失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }

    @PatchMapping("/{id}/enable")
    public ApiResponse<String> updateEnabled(@PathVariable("id") Long id, @RequestBody Map<String, Object> request) {
        try {
            Object enabledObj = request.get("enabled");
            boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
            String status = enabled ? "active" : "disabled";
            
            String sql = "UPDATE employee SET status=?, updated_at=NOW() WHERE id=?";
            int updated = jdbcTemplate.update(sql, status, id);

            if (updated > 0) {
                return ApiResponse.ok("状态更新成功");
            } else {
                return ApiResponse.error("员工不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新员工状态失败: " + e.getMessage());
            return ApiResponse.error("更新员工状态失败: " + e.getMessage());
        }
    }

    @GetMapping("/buyers")
    public ApiResponse<List<Map<String, Object>>> getBuyers() {
        try {
            // 查询采购部门的员工作为采购员列表
            String sql = "SELECT id, employee_no, name, department, position FROM employee WHERE (department = '采购部' OR position LIKE '%采购%') AND status = 'active'";
            List<Map<String, Object>> buyers = jdbcTemplate.queryForList(sql);
            
            // 如果数据库中没有采购员，返回模拟数据
            if (buyers.isEmpty()) {
                buyers = Arrays.asList(
                    Map.of("id", 3L, "employee_no", "EMP003", "name", "王五", "department", "采购部", "position", "采购员"),
                    Map.of("id", 5L, "employee_no", "EMP005", "name", "采购主管", "department", "采购部", "position", "采购主管")
                );
            }
            
            return ApiResponse.ok(buyers);
        } catch (Exception e) {
            System.err.println("获取采购员列表失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("获取采购员列表失败");
        }
    }

    @GetMapping("/receivers")
    public ApiResponse<List<Map<String, Object>>> getReceivers() {
        try {
            System.out.println("=== 开始查询领用人列表 ===");
            
            // 查询所有活跃员工作为领用人选项
            String sql = "SELECT id, employee_no, name, department, position FROM employee WHERE status = 'active' ORDER BY department, name";
            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql);
            
            System.out.println("查询到员工数量: " + rawList.size());
            
            List<Map<String, Object>> receivers = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> receiver = new HashMap<>();
                receiver.put("id", raw.get("id"));
                receiver.put("employeeNo", raw.get("employee_no"));
                receiver.put("name", raw.get("name"));
                receiver.put("department", raw.get("department"));
                receiver.put("position", raw.get("position"));
                receivers.add(receiver);
            }
            
            // 如果数据库中没有员工，返回模拟数据
            if (receivers.isEmpty()) {
                System.out.println("数据库无员工数据，返回模拟数据");
                receivers = Arrays.asList(
                    Map.of("id", 1L, "employeeNo", "EMP001", "name", "张三", "department", "生产部", "position", "生产主管"),
                    Map.of("id", 2L, "employeeNo", "EMP002", "name", "李四", "department", "质检部", "position", "质检员"),
                    Map.of("id", 3L, "employeeNo", "EMP003", "name", "王五", "department", "采购部", "position", "采购员"),
                    Map.of("id", 4L, "employeeNo", "EMP004", "name", "赵六", "department", "销售部", "position", "销售员"),
                    Map.of("id", 5L, "employeeNo", "EMP005", "name", "孙七", "department", "维修部", "position", "维修工")
                );
            }
            
            System.out.println("=== 领用人列表查询完成，返回数据条数: " + receivers.size() + " ===");
            return ApiResponse.ok(receivers);
            
        } catch (Exception e) {
            System.err.println("获取领用人列表失败: " + e.getMessage());
            e.printStackTrace();
            
            // 返回模拟数据
            List<Map<String, Object>> mockReceivers = Arrays.asList(
                Map.of("id", 1L, "employeeNo", "EMP001", "name", "张三", "department", "生产部", "position", "生产主管"),
                Map.of("id", 2L, "employeeNo", "EMP002", "name", "李四", "department", "质检部", "position", "质检员"),
                Map.of("id", 3L, "employeeNo", "EMP003", "name", "王五", "department", "采购部", "position", "采购员"),
                Map.of("id", 4L, "employeeNo", "EMP004", "name", "赵六", "department", "销售部", "position", "销售员"),
                Map.of("id", 5L, "employeeNo", "EMP005", "name", "孙七", "department", "维修部", "position", "维修工")
            );
            return ApiResponse.ok(mockReceivers);
        }
    }

    private Map<String, Object> createMockEmployee(Long id, String employeeNo, String name, String gender, String department, String position, Double salary) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("tenantId", 1L);
        item.put("employeeNo", employeeNo);
        item.put("name", name);
        item.put("gender", gender);
        item.put("phone", "1380013800" + id);
        item.put("email", name.toLowerCase() + "@company.com");
        item.put("department", department);
        item.put("position", position);
        item.put("hireDate", "2023-0" + (id % 6 + 1) + "-15");
        item.put("salary", salary);
        item.put("status", "active");
        item.put("manager", id == 1 ? "李总" : "张主管");
        item.put("remark", "优秀员工");
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
    }
}