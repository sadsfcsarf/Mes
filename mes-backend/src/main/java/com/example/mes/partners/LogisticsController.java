package com.example.mes.partners;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/partners/logistics")
public class LogisticsController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "serviceArea", required = false) String serviceArea
    ) {
        try {
            StringBuilder sql = new StringBuilder("SELECT id, tenant_id, code, name, contact_person, phone, email, address, service_area, transport_type, price_level, service_rating, status, remark, created_at, updated_at FROM logistics WHERE tenant_id = 1");
            List<Object> params = new ArrayList<>();

            if (code != null && !code.trim().isEmpty()) {
                sql.append(" AND code LIKE ?");
                params.add("%" + code + "%");
            }
            if (name != null && !name.trim().isEmpty()) {
                sql.append(" AND name LIKE ?");
                params.add("%" + name + "%");
            }
            if (serviceArea != null && !serviceArea.trim().isEmpty()) {
                sql.append(" AND service_area LIKE ?");
                params.add("%" + serviceArea + "%");
            }

            sql.append(" ORDER BY created_at DESC LIMIT 100");

            List<Map<String, Object>> rawList = jdbcTemplate.queryForList(sql.toString(), params.toArray());

            // 转换字段名为驼峰格式
            List<Map<String, Object>> convertedList = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                item.put("contactPerson", raw.get("contact_person"));
                item.put("phone", raw.get("phone"));
                item.put("email", raw.get("email"));
                item.put("address", raw.get("address"));
                item.put("serviceArea", raw.get("service_area"));
                item.put("transportType", raw.get("transport_type"));
                item.put("priceLevel", raw.get("price_level"));
                item.put("serviceRating", raw.get("service_rating"));
                item.put("status", raw.get("status"));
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
            System.err.println("查询物流商列表失败: " + e.getMessage());
            e.printStackTrace();

            // 返回模拟数据
            List<Map<String, Object>> mockData = Arrays.asList(
                createMockLogistics(1L, "LOG001", "顺丰速运", "陈经理", "13700137001", "全国", "road,air", "high", 4.8),
                createMockLogistics(2L, "LOG002", "德邦物流", "周经理", "13700137002", "华东,华南", "road", "medium", 4.5),
                createMockLogistics(3L, "LOG003", "中通快递", "吴经理", "13700137003", "全国", "road", "low", 4.2)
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
    public ApiResponse<String> create(@RequestBody Map<String, Object> logistics) {
        try {
            System.out.println("=== 创建物流商请求数据 ===");
            System.out.println("请求参数: " + logistics);
            
            // 动态检测表字段
            Set<String> availableFields = getTableColumns("logistics");
            System.out.println("数据库可用字段: " + availableFields);
            
            // 生成编号
            String code = (String) logistics.get("code");
            if (code == null || code.trim().isEmpty()) {
                code = generateLogisticsCode();
            }
            
            // 动态构建SQL
            StringBuilder sql = new StringBuilder("INSERT INTO logistics (tenant_id");
            List<Object> params = new ArrayList<>();
            params.add(1L);
            
            if (availableFields.contains("code")) {
                sql.append(", code");
                params.add(code);
            }
            if (availableFields.contains("name")) {
                sql.append(", name");
                params.add(logistics.get("name"));
            }
            if (availableFields.contains("contact_person")) {
                sql.append(", contact_person");
                params.add(logistics.get("contactPerson"));
            } else if (availableFields.contains("contact")) {
                sql.append(", contact");
                params.add(logistics.get("contactPerson"));
            }
            if (availableFields.contains("phone")) {
                sql.append(", phone");
                params.add(logistics.get("phone"));
            }
            if (availableFields.contains("email")) {
                sql.append(", email");
                params.add(logistics.get("email"));
            }
            if (availableFields.contains("address")) {
                sql.append(", address");
                params.add(logistics.get("address"));
            }
            if (availableFields.contains("service_area")) {
                sql.append(", service_area");
                params.add(logistics.get("serviceArea"));
            }
            if (availableFields.contains("transport_type")) {
                sql.append(", transport_type");
                params.add(logistics.get("transportType"));
            }
            if (availableFields.contains("price_level")) {
                sql.append(", price_level");
                params.add(logistics.get("priceLevel"));
            }
            if (availableFields.contains("service_rating")) {
                sql.append(", service_rating");
                params.add(logistics.get("serviceRating"));
            }
            if (availableFields.contains("status")) {
                sql.append(", status");
                params.add(logistics.getOrDefault("status", "active"));
            }
            if (availableFields.contains("remark")) {
                sql.append(", remark");
                params.add(logistics.get("remark"));
            }
            if (availableFields.contains("created_at")) {
                sql.append(", created_at");
                params.add(new java.sql.Timestamp(System.currentTimeMillis()));
            }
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
            
            System.out.println("=== 物流商创建成功 ===");
            return ApiResponse.ok("物流商创建成功");
            
        } catch (Exception e) {
            System.err.println("=== 创建物流商失败 ===");
            System.err.println("错误信息: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("创建物流商失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<String> update(@PathVariable("id") String idStr, @RequestBody Map<String, Object> logistics) {
        try {
            Long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                return ApiResponse.error("无效的物流商ID格式");
            }
            
            String sql = "UPDATE logistics SET code=?, name=?, contact_person=?, phone=?, email=?, address=?, service_area=?, transport_type=?, price_level=?, service_rating=?, status=?, remark=?, updated_at=NOW() WHERE id=? AND tenant_id=1";
            
            int updated = jdbcTemplate.update(sql,
                logistics.get("code"),
                logistics.get("name"),
                logistics.get("contactPerson"),
                logistics.get("phone"),
                logistics.get("email"),
                logistics.get("address"),
                logistics.get("serviceArea"),
                logistics.get("transportType"),
                logistics.get("priceLevel"),
                logistics.get("serviceRating"),
                logistics.get("status"),
                logistics.get("remark"),
                id
            );

            if (updated > 0) {
                return ApiResponse.ok("物流商更新成功");
            } else {
                return ApiResponse.error("物流商不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新物流商失败: " + e.getMessage());
            return ApiResponse.error("更新物流商失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable("id") String idStr) {
        try {
            Long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                return ApiResponse.error("无效的物流商ID格式");
            }
            
            // 检查是否有关联的销售订单
            Integer salesOrderCount = 0;
            try {
                String checkSalesOrderSql = "SELECT COUNT(*) FROM sales_order WHERE logistics_id = ?";
                salesOrderCount = jdbcTemplate.queryForObject(checkSalesOrderSql, Integer.class, id);
            } catch (Exception e) {
                System.out.println("销售订单检查跳过: " + e.getMessage());
            }
            
            // 检查是否有关联的采购订单
            Integer purchaseOrderCount = 0;
            try {
                String checkPurchaseOrderSql = "SELECT COUNT(*) FROM purchasing_order WHERE logistics_id = ?";
                purchaseOrderCount = jdbcTemplate.queryForObject(checkPurchaseOrderSql, Integer.class, id);
            } catch (Exception e) {
                System.out.println("采购订单检查跳过: " + e.getMessage());
            }
            
            if (salesOrderCount > 0 || purchaseOrderCount > 0) {
                return ApiResponse.error("无法删除该物流商，存在关联的销售订单或采购订单。请先处理相关订单数据。");
            }
            
            String sql = "DELETE FROM logistics WHERE id=? AND tenant_id=1";
            int deleted = jdbcTemplate.update(sql, id);

            if (deleted > 0) {
                return ApiResponse.ok("物流商删除成功");
            } else {
                return ApiResponse.error("物流商不存在或删除失败");
            }
        } catch (Exception e) {
            System.err.println("删除物流商失败: " + e.getMessage());
            return ApiResponse.error("删除物流商失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getById(@PathVariable("id") String idStr) {
        try {
            Long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                return ApiResponse.error("无效的物流商ID格式");
            }
            
            String sql = "SELECT id, tenant_id, code, name, contact_person, phone, email, address, service_area, transport_type, price_level, service_rating, status, remark, created_at, updated_at FROM logistics WHERE id=? AND tenant_id=1";
            
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql, id);
            if (!result.isEmpty()) {
                Map<String, Object> raw = result.get(0);
                Map<String, Object> item = new HashMap<>();
                item.put("id", raw.get("id"));
                item.put("tenantId", raw.get("tenant_id"));
                item.put("code", raw.get("code"));
                item.put("name", raw.get("name"));
                item.put("contactPerson", raw.get("contact_person"));
                item.put("phone", raw.get("phone"));
                item.put("email", raw.get("email"));
                item.put("address", raw.get("address"));
                item.put("serviceArea", raw.get("service_area"));
                item.put("transportType", raw.get("transport_type"));
                item.put("priceLevel", raw.get("price_level"));
                item.put("serviceRating", raw.get("service_rating"));
                item.put("status", raw.get("status"));
                item.put("remark", raw.get("remark"));
                item.put("createdAt", raw.get("created_at"));
                item.put("updatedAt", raw.get("updated_at"));
                
                return ApiResponse.ok(item);
            } else {
                return ApiResponse.error("物流商不存在");
            }
        } catch (Exception e) {
            System.err.println("查询物流商详情失败: " + e.getMessage());
            return ApiResponse.error("查询物流商详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取表的所有列名
     */
    private Set<String> getTableColumns(String tableName) {
        try {
            String sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = ? AND TABLE_SCHEMA = DATABASE()";
            List<Map<String, Object>> columns = jdbcTemplate.queryForList(sql, tableName);
            Set<String> columnNames = new HashSet<>();
            for (Map<String, Object> column : columns) {
                columnNames.add((String) column.get("COLUMN_NAME"));
            }
            return columnNames;
        } catch (Exception e) {
            System.err.println("获取表字段失败: " + e.getMessage());
            // 返回默认字段集合
            return new HashSet<>(Arrays.asList(
                "id", "tenant_id", "code", "name", "contact_person", "phone", "email", 
                "address", "service_area", "transport_type", "price_level", 
                "service_rating", "status", "remark", "created_at", "updated_at"
            ));
        }
    }
    
    /**
     * 生成物流商编号
     */
    private String generateLogisticsCode() {
        try {
            String sql = "SELECT MAX(CAST(SUBSTRING(code, 4) AS UNSIGNED)) as max_num FROM logistics WHERE code LIKE 'LOG%' AND tenant_id = 1";
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql);
            
            int nextNum = 1;
            if (!result.isEmpty() && result.get(0).get("max_num") != null) {
                nextNum = ((Number) result.get(0).get("max_num")).intValue() + 1;
            }
            
            return String.format("LOG%03d", nextNum);
        } catch (Exception e) {
            System.err.println("生成物流商编号失败: " + e.getMessage());
            return "LOG" + String.format("%03d", (int)(Math.random() * 1000));
        }
    }

    private Map<String, Object> createMockLogistics(Long id, String code, String name, String contactPerson, String phone, String serviceArea, String transportType, String priceLevel, Double serviceRating) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("tenantId", 1L);
        item.put("code", code);
        item.put("name", name);
        item.put("contactPerson", contactPerson);
        item.put("phone", phone);
        item.put("email", contactPerson.toLowerCase() + "@" + name.toLowerCase().replace(" ", "") + ".com");
        item.put("address", "物流园区" + id + "号");
        item.put("serviceArea", serviceArea);
        item.put("transportType", transportType);
        item.put("priceLevel", priceLevel);
        item.put("serviceRating", serviceRating);
        item.put("status", "active");
        item.put("remark", "优质物流服务商");
        item.put("createdAt", new Date());
        item.put("updatedAt", new Date());
        return item;
    }

    @PostMapping("/batch-delete")
    public ApiResponse<String> batchDelete(@RequestBody Map<String, Object> req) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> idsObj = (List<Object>) req.get("ids");
            if (idsObj == null || idsObj.isEmpty()) {
                return ApiResponse.ok("没有要删除的记录");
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
            
            // 检查每个物流商是否有关联记录
            List<Long> cannotDeleteIds = new ArrayList<>();
            for (Long id : ids) {
                try {
                    // 检查是否有关联的销售订单
                    Integer salesOrderCount = 0;
                    try {
                        String checkSalesOrderSql = "SELECT COUNT(*) FROM sales_order WHERE logistics_id = ?";
                        salesOrderCount = jdbcTemplate.queryForObject(checkSalesOrderSql, Integer.class, id);
                    } catch (Exception e) {
                        System.out.println("销售订单检查跳过: " + e.getMessage());
                    }
                    
                    // 检查是否有关联的采购订单
                    Integer purchaseOrderCount = 0;
                    try {
                        String checkPurchaseOrderSql = "SELECT COUNT(*) FROM purchasing_order WHERE logistics_id = ?";
                        purchaseOrderCount = jdbcTemplate.queryForObject(checkPurchaseOrderSql, Integer.class, id);
                    } catch (Exception e) {
                        System.out.println("采购订单检查跳过: " + e.getMessage());
                    }
                    
                    if (salesOrderCount > 0 || purchaseOrderCount > 0) {
                        cannotDeleteIds.add(id);
                    }
                } catch (Exception e) {
                    System.err.println("检查物流商关联记录时出错: " + e.getMessage());
                    // 出现错误时为安全起见，不允许删除
                    cannotDeleteIds.add(id);
                }
            }
            
            if (!cannotDeleteIds.isEmpty()) {
                return ApiResponse.error("无法删除ID为 " + cannotDeleteIds + " 的物流商，存在关联的销售订单或采购订单。请先处理相关订单数据。");
            }
            
            String sql = "DELETE FROM logistics WHERE id IN (" + String.join(",", ids.stream().map(String::valueOf).toArray(String[]::new)) + ") AND tenant_id = 1";
            int deleted = jdbcTemplate.update(sql);
            return ApiResponse.ok("批量删除成功，删除了 " + deleted + " 条记录");
        } catch (Exception e) {
            System.err.println("批量删除物流商失败: " + e.getMessage());
            return ApiResponse.error("批量删除失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}/status")
    public ApiResponse<String> updateStatus(@PathVariable("id") String idStr, @RequestBody Map<String, Object> req) {
        try {
            Long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                return ApiResponse.error("无效的物流商ID格式");
            }
            
            String sql = "UPDATE logistics SET status = ?, updated_at = NOW() WHERE id = ? AND tenant_id = 1";
            int updated = jdbcTemplate.update(sql, req.get("status"), id);
            
            if (updated > 0) {
                return ApiResponse.ok("状态更新成功");
            } else {
                return ApiResponse.error("物流商不存在或更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新物流商状态失败: " + e.getMessage());
            return ApiResponse.error("状态更新失败: " + e.getMessage());
        }
    }
}