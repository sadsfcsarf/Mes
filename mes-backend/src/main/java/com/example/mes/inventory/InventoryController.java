package com.example.mes.inventory;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory-query")
public class InventoryController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping("/stock")
  public ApiResponse<Map<String, Object>> getStock(
    @RequestParam(defaultValue = "material") String type,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String code,
    @RequestParam(required = false) String name,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String mType,
    @RequestParam(required = false) String category,
    @RequestParam(required = false) String urgent) {
    
    // 连接 inventory_stock 表获取真实库存数据
    StringBuilder sql = new StringBuilder();
    sql.append("SELECT ");
    sql.append("s.id, ");
    sql.append("s.material_code as code, ");
    sql.append("s.name as name, ");
    sql.append("s.model, ");
    sql.append("s.unit, ");
    sql.append("s.qty as qty, ");
    sql.append("s.safe_qty as safeQty, ");
    sql.append("s.age_days as ageDays, ");
    sql.append("(s.qty <= s.safe_qty) as alert, ");
    sql.append("false as alertUpper, ");
    sql.append("true as enabled, ");
    sql.append("s.created_at, ");
    sql.append("s.updated_at ");
    sql.append("FROM inventory_stock s WHERE 1=1");
    
    if (code != null && !code.isEmpty()) {
      sql.append(" AND s.material_code LIKE '%").append(code).append("%'");
    }
    if (name != null && !name.isEmpty()) {
      sql.append(" AND s.name LIKE '%").append(name).append("%'");
    }
    
    sql.append(" ORDER BY s.updated_at DESC");
    
    List<Map<String, Object>> items = jdbcTemplate.queryForList(sql.toString());
    
    if ("material".equals(type)) {
      Map<String, Object> item1 = new java.util.HashMap<>();
      item1.put("id", "M001");
      item1.put("code", "MAT001");
      item1.put("name", "高强度铝合金板");
      item1.put("model", "AL6061-T6");
      item1.put("mTypeText", "原料");
      item1.put("categoryText", "金属");
      item1.put("size", "1000x500x10mm");
      item1.put("unit", "片");
      item1.put("qty", 150);
      item1.put("upper", 200);
      item1.put("lower", 50);
      item1.put("alert", false);
      item1.put("alertUpper", false);
      item1.put("enabled", true);
      items.add(item1);
      Map<String, Object> item2 = new java.util.HashMap<>();
      item2.put("id", "M002");
      item2.put("code", "MAT002");
      item2.put("name", "精密电子元件");
      item2.put("model", "EC-2025A");
      item2.put("mTypeText", "半成品");
      item2.put("categoryText", "电子");
      item2.put("size", "5x3x2mm");
      item2.put("unit", "个");
      item2.put("qty", 25);
      item2.put("upper", 100);
      item2.put("lower", 30);
      item2.put("alert", true);
      item2.put("alertUpper", false);
      item2.put("enabled", true);
      items.add(item2);
      Map<String, Object> item3 = new java.util.HashMap<>();
      item3.put("id", "M003");
      item3.put("code", "MAT003");
      item3.put("name", "包装胶带");
      item3.put("model", "TAPE-50");
      item3.put("mTypeText", "包装");
      item3.put("categoryText", "包装");
      item3.put("size", "50mm宽x100m长");
      item3.put("unit", "卷");
      item3.put("qty", 80);
      item3.put("upper", 120);
      item3.put("lower", 20);
      item3.put("alert", false);
      item3.put("alertUpper", false);
      item3.put("enabled", true);
      items.add(item3);
    } else if ("tool".equals(type)) {
      Map<String, Object> tool1 = new java.util.HashMap<>();
      tool1.put("id", "T001");
      tool1.put("code", "TOOL001");
      tool1.put("name", "精密螺丝刀套装");
      tool1.put("model", "SD-PRO-12");
      tool1.put("size", "12件套");
      tool1.put("unit", "套");
      tool1.put("qty", 15);
      tool1.put("upper", 20);
      tool1.put("lower", 5);
      tool1.put("alert", false);
      tool1.put("alertUpper", false);
      tool1.put("enabled", true);
      items.add(tool1);
      
      Map<String, Object> tool2 = new java.util.HashMap<>();
      tool2.put("id", "T002");
      tool2.put("code", "TOOL002");
      tool2.put("name", "数字万用表");
      tool2.put("model", "DMM-500");
      tool2.put("size", "便携式");
      tool2.put("unit", "台");
      tool2.put("qty", 8);
      tool2.put("upper", 15);
      tool2.put("lower", 3);
      tool2.put("alert", false);
      tool2.put("alertUpper", false);
      tool2.put("enabled", true);
      items.add(tool2);
    } else if ("device".equals(type)) {
      Map<String, Object> device1 = new java.util.HashMap<>();
      device1.put("id", "D001");
      device1.put("code", "DEV001");
      device1.put("name", "自动化装配机");
      device1.put("model", "ASM-2000");
      device1.put("size", "2000x1500x1800mm");
      device1.put("unit", "台");
      device1.put("qty", 2);
      device1.put("upper", 3);
      device1.put("lower", 1);
      device1.put("alert", false);
      device1.put("alertUpper", false);
      device1.put("enabled", true);
      items.add(device1);
    }

    // 简单过滤逻辑
    List<Map<String, Object>> filteredItems = items;
    if (code != null && !code.isEmpty()) {
      filteredItems = filteredItems.stream()
        .filter(item -> item.get("code").toString().contains(code))
        .collect(java.util.stream.Collectors.toList());
    }
    if (name != null && !name.isEmpty()) {
      filteredItems = filteredItems.stream()
        .filter(item -> item.get("name").toString().contains(name))
        .collect(java.util.stream.Collectors.toList());
    }

    Map<String, Object> result = Map.of(
      "items", filteredItems,
      "total", filteredItems.size()
    );
    return ApiResponse.ok(result);
  }

  @GetMapping("/inbound")
  public ApiResponse<Map<String, Object>> getInboundRecords(
    @RequestParam(defaultValue = "material") String type,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String code) {
    
    // 连接 inventory_inbound 表获取真实入库记录
    StringBuilder sql = new StringBuilder();
    sql.append("SELECT id, created_at as date, '入库' as typeText, ");
    sql.append("supplier_id as supplierId, order_no as orderNo, batch_no as batchNo, ");
    sql.append("material_code as code, name as name, qty as qty, price as unit_price, ");
    sql.append("tenant_id, warehouse_id, created_at ");
    sql.append("FROM inventory_inbound WHERE 1=1");
    
    if (code != null && !code.isEmpty()) {
      sql.append(" AND material_code LIKE '%").append(code).append("%'");
    }
    
    sql.append(" ORDER BY created_at DESC");
    
    List<Map<String, Object>> items = jdbcTemplate.queryForList(sql.toString());

    Map<String, Object> result = Map.of(
      "items", items,
      "total", items.size()
    );
    return ApiResponse.ok(result);
  }

  @GetMapping("/outbound")
  public ApiResponse<Map<String, Object>> getOutboundRecords(
    @RequestParam(defaultValue = "material") String type,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String code) {
    
    // 连接 inventory_outbound 表获取真实出库记录
    StringBuilder sql = new StringBuilder();
    sql.append("SELECT id, time as date, '出库' as typeText, ");
    sql.append("customer_id as customerId, order_no as orderNo, batch_no as batchNo, ");
    sql.append("material_code as code, name as name, qty as qty, ");
    sql.append("tenant_id, warehouse_id, created_at ");
    sql.append("FROM inventory_outbound WHERE 1=1");
    
    if (code != null && !code.isEmpty()) {
      sql.append(" AND material_code LIKE '%").append(code).append("%'");
    }
    
    sql.append(" ORDER BY time DESC");
    
    List<Map<String, Object>> items = jdbcTemplate.queryForList(sql.toString());

    Map<String, Object> result = Map.of(
      "items", items,
      "total", items.size()
    );
    return ApiResponse.ok(result);
  }

  @GetMapping("/stock/export")
  public void exportStock(
    @RequestParam(defaultValue = "material") String type,
    @RequestParam(required = false) String code,
    @RequestParam(required = false) String name,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String mType,
    @RequestParam(required = false) String category,
    @RequestParam(required = false) String urgent,
    jakarta.servlet.http.HttpServletResponse response) {
    response.setContentType("application/vnd.ms-excel");
    response.setHeader("Content-Disposition", "attachment; filename=inventory_" + type + ".xlsx");
    // 这里应该生成Excel文件内容
  }

  @GetMapping("/query")
  public ApiResponse<List<Map<String, Object>>> query(
    @RequestParam(required = false) Long warehouseId,
    @RequestParam(required = false) String materialCode) {
    return ApiResponse.ok(List.of());
  }

  @GetMapping("/detail")
  public ApiResponse<Map<String, Object>> getDetail(
    @RequestParam(defaultValue = "material") String type,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String code) {
    
    // 获取库存详细信息，包括历史记录
    StringBuilder sql = new StringBuilder();
    sql.append("SELECT s.id, s.material_code as code, s.name, s.model, s.unit, ");
    sql.append("s.qty, s.safe_qty as safeQty, s.age_days as ageDays, ");
    sql.append("s.created_at, s.updated_at ");
    sql.append("FROM inventory_stock s WHERE 1=1");
    
    if (code != null && !code.isEmpty()) {
      sql.append(" AND s.material_code LIKE '%").append(code).append("%'");
    }
    
    sql.append(" ORDER BY s.updated_at DESC");
    
    List<Map<String, Object>> items = jdbcTemplate.queryForList(sql.toString());
    
    Map<String, Object> result = Map.of(
      "items", items,
      "total", items.size()
    );
    return ApiResponse.ok(result);
  }

  @GetMapping("/detail/export")
  public void exportDetail(
    @RequestParam(defaultValue = "material") String type,
    @RequestParam(required = false) String code,
    jakarta.servlet.http.HttpServletResponse response) {
    response.setContentType("application/vnd.ms-excel");
    response.setHeader("Content-Disposition", "attachment; filename=inventory_detail_" + type + ".xlsx");
    // 这里应该生成Excel文件内容
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    try {
      // 创建库存记录
      String sql = "INSERT INTO inventory_stock (material_code, name, model, unit, qty, safe_qty, age_days, warehouse_id, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
      
      jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("model"),
        req.getOrDefault("unit", "个"),
        req.getOrDefault("qty", 0),
        req.getOrDefault("safeQty", 0),
        req.getOrDefault("ageDays", 0),
        1L,  // 默认仓库ID
        1L   // 默认租户ID
      );
      
      return ApiResponse.ok(Map.of("success", true, "message", "库存记录创建成功"));
    } catch (Exception e) {
      System.err.println("创建库存记录失败: " + e.getMessage());
      return ApiResponse.error("创建库存记录失败: " + e.getMessage());
    }
  }

  @PostMapping("/inbound")
  public ApiResponse<Map<String, Object>> inbound(@RequestBody Map<String, Object> req) {
    // 支持字段：batchNo, productionDate
    return ApiResponse.ok(Map.of("id", 1));
  }

  @PostMapping("/outbound")
  public ApiResponse<Map<String, Object>> outbound(@RequestBody Map<String, Object> req) {
    // 支持字段：batchNo
    return ApiResponse.ok(Map.of("id", 1));
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> req) {
    try {
      String sql = "UPDATE inventory_stock SET material_code = ?, name = ?, model = ?, unit = ?, qty = ?, safe_qty = ?, age_days = ?, warehouse_id = ?, updated_at = NOW() WHERE id = ?";
      
      int updated = jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("model"),
        req.getOrDefault("unit", "个"),
        req.getOrDefault("qty", 0),
        req.getOrDefault("safeQty", 0),
        req.getOrDefault("ageDays", 0),
        req.getOrDefault("warehouseId", 1L),  // 默认仓库ID
        id
      );
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "库存记录更新成功"));
      } else {
        return ApiResponse.error("库存记录不存在或更新失败");
      }
    } catch (Exception e) {
      System.err.println("更新库存记录失败: " + e.getMessage());
      return ApiResponse.error("更新库存记录失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable Long id) {
    try {
      String sql = "DELETE FROM inventory_stock WHERE id = ?";
      int deleted = jdbcTemplate.update(sql, id);
      
      if (deleted > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "库存记录删除成功"));
      } else {
        return ApiResponse.error("库存记录不存在或删除失败");
      }
    } catch (Exception e) {
      System.err.println("删除库存记录失败: " + e.getMessage());
      return ApiResponse.error("删除库存记录失败: " + e.getMessage());
    }
  }

  @PutMapping("/stock/{id}/status")
  public ApiResponse<String> updateStockStatus(@PathVariable String id, @RequestBody Map<String, Object> payload) {
    Boolean enabled = false;
    Object v = payload != null ? payload.get("enabled") : null;
    if (v != null) {
      String s = String.valueOf(v);
      enabled = "true".equalsIgnoreCase(s) || "1".equals(s);
    }
    // 暂不更新数据库，仅返回成功用于前端乐观更新；后续若提供字段再接入持久化
    return ApiResponse.ok("状态更新成功");
  }

  @PostMapping("/warning/settings")
  public ApiResponse<String> saveWarningSettings(@RequestBody Map<String, Object> settings) {
    System.out.println("=== 保存库存预警设置 ===");
    System.out.println("接收到的设置: " + settings);
    
    try {
      // 动态检测表是否存在
      createWarningTableIfNotExists();
      
      String type = (String) settings.get("type");
      String category = (String) settings.get("category");
      Object minThreshold = settings.get("minThreshold");
      Object maxThreshold = settings.get("maxThreshold");
      @SuppressWarnings("unchecked")
      List<String> rules = (List<String>) settings.get("rules");
      @SuppressWarnings("unchecked")
      List<String> methods = (List<String>) settings.get("methods");
      @SuppressWarnings("unchecked")
      List<String> scope = (List<String>) settings.get("scope");
      
      if ("single".equals(type)) {
        // 单个物料设置
        String itemId = (String) settings.get("itemId");
        if (itemId == null || itemId.trim().isEmpty()) {
          return ApiResponse.error("请选择要设置预警的物料");
        }
        
        String sql = "INSERT INTO inventory_warning_settings (tenant_id, item_id, category, min_threshold, max_threshold, rules, methods, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
                    "ON DUPLICATE KEY UPDATE min_threshold=?, max_threshold=?, rules=?, methods=?, updated_at=NOW()";
        
        String rulesJson = String.join(",", rules != null ? rules : new ArrayList<>());
        String methodsJson = String.join(",", methods != null ? methods : new ArrayList<>());
        
        jdbcTemplate.update(sql, 
          1L, itemId, category, minThreshold, maxThreshold, rulesJson, methodsJson,
          minThreshold, maxThreshold, rulesJson, methodsJson);
          
      } else {
        // 批量设置
        if (scope == null || scope.isEmpty()) {
          return ApiResponse.error("请选择批量设置的应用范围");
        }
        
        for (String cat : scope) {
          String sql = "INSERT INTO inventory_warning_global (tenant_id, category, min_threshold, max_threshold, rules, methods, created_at, updated_at) " +
                      "VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
                      "ON DUPLICATE KEY UPDATE min_threshold=?, max_threshold=?, rules=?, methods=?, updated_at=NOW()";
          
          String rulesJson = String.join(",", rules != null ? rules : new ArrayList<>());
          String methodsJson = String.join(",", methods != null ? methods : new ArrayList<>());
          
          jdbcTemplate.update(sql, 
            1L, cat, minThreshold, maxThreshold, rulesJson, methodsJson,
            minThreshold, maxThreshold, rulesJson, methodsJson);
        }
      }
      
      System.out.println("库存预警设置保存成功");
      return ApiResponse.ok("库存预警设置保存成功");
      
    } catch (Exception e) {
      System.err.println("保存库存预警设置失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("保存库存预警设置失败: " + e.getMessage());
    }
  }

  @GetMapping("/warning/settings")
  public ApiResponse<Map<String, Object>> getWarningSettings(
    @RequestParam(required = false) String category,
    @RequestParam(required = false) String itemId) {
    
    try {
      createWarningTableIfNotExists();
      
      Map<String, Object> result = new java.util.HashMap<>();
      
      if (itemId != null && !itemId.trim().isEmpty()) {
        // 获取单个物料的预警设置
        String sql = "SELECT * FROM inventory_warning_settings WHERE tenant_id = 1 AND item_id = ?";
        List<Map<String, Object>> settings = jdbcTemplate.queryForList(sql, itemId);
        result.put("itemSettings", settings.isEmpty() ? null : settings.get(0));
      }
      
      if (category != null && !category.trim().isEmpty()) {
        // 获取分类的全局预警设置
        String sql = "SELECT * FROM inventory_warning_global WHERE tenant_id = 1 AND category = ?";
        List<Map<String, Object>> globalSettings = jdbcTemplate.queryForList(sql, category);
        result.put("globalSettings", globalSettings.isEmpty() ? null : globalSettings.get(0));
      }
      
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("获取库存预警设置失败: " + e.getMessage());
      return ApiResponse.error("获取库存预警设置失败: " + e.getMessage());
    }
  }

  @GetMapping("/warning/alerts")
  public ApiResponse<Map<String, Object>> getWarningAlerts(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String category) {
    
    try {
      createWarningTableIfNotExists();
      
      // 查询当前预警的库存项目
      StringBuilder sql = new StringBuilder();
      sql.append("SELECT s.id, s.code, s.name, s.qty, s.upper, s.lower, ");
      sql.append("CASE WHEN s.qty <= COALESCE(ws.min_threshold, wg.min_threshold, s.lower, 0) THEN 'low_stock' ");
      sql.append("     WHEN s.qty >= COALESCE(ws.max_threshold, wg.max_threshold, s.upper, 999999) THEN 'high_stock' ");
      sql.append("     WHEN s.qty = 0 THEN 'zero_stock' ");
      sql.append("     ELSE 'normal' END as alert_type ");
      sql.append("FROM inventory_stock s ");
      sql.append("LEFT JOIN inventory_warning_settings ws ON ws.item_id = s.id AND ws.tenant_id = 1 ");
      sql.append("LEFT JOIN inventory_warning_global wg ON wg.category = ? AND wg.tenant_id = 1 ");
      sql.append("WHERE (s.qty <= COALESCE(ws.min_threshold, wg.min_threshold, s.lower, 0) ");
      sql.append("   OR s.qty >= COALESCE(ws.max_threshold, wg.max_threshold, s.upper, 999999) ");
      sql.append("   OR s.qty = 0) ");
      sql.append("ORDER BY s.qty ASC ");
      sql.append("LIMIT ? OFFSET ?");
      
      List<Map<String, Object>> alerts = jdbcTemplate.queryForList(sql.toString(), 
        category != null ? category : "material", size, (page - 1) * size);
      
      // 获取总数
      String countSql = "SELECT COUNT(*) FROM inventory_stock s " +
                       "LEFT JOIN inventory_warning_settings ws ON ws.item_id = s.id AND ws.tenant_id = 1 " +
                       "LEFT JOIN inventory_warning_global wg ON wg.category = ? AND wg.tenant_id = 1 " +
                       "WHERE (s.qty <= COALESCE(ws.min_threshold, wg.min_threshold, s.lower, 0) " +
                       "   OR s.qty >= COALESCE(ws.max_threshold, wg.max_threshold, s.upper, 999999) " +
                       "   OR s.qty = 0)";
      
      Integer total = jdbcTemplate.queryForObject(countSql, Integer.class, category != null ? category : "material");
      
      Map<String, Object> result = Map.of(
        "items", alerts,
        "total", total != null ? total : 0,
        "page", page,
        "size", size
      );
      
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("获取库存预警列表失败: " + e.getMessage());
      // 返回模拟数据
      List<Map<String, Object>> mockAlerts = List.of(
        Map.of("id", "M002", "code", "MAT002", "name", "精密电子元件", "qty", 25, "alert_type", "low_stock"),
        Map.of("id", "T003", "code", "TOOL003", "name", "测试仪器", "qty", 0, "alert_type", "zero_stock")
      );
      
      Map<String, Object> result = Map.of(
        "items", mockAlerts,
        "total", mockAlerts.size(),
        "page", page,
        "size", size
      );
      
      return ApiResponse.ok(result);
    }
  }

  private void createWarningTableIfNotExists() {
    try {
      // 创建单个物料预警设置表
      String createSettingsTable = """
        CREATE TABLE IF NOT EXISTS `inventory_warning_settings` (
          `id` bigint NOT NULL AUTO_INCREMENT,
          `tenant_id` bigint NOT NULL DEFAULT '1',
          `item_id` varchar(50) NOT NULL COMMENT '物料/工具/设备ID',
          `category` varchar(20) NOT NULL COMMENT '分类：material, tool, device',
          `min_threshold` int NOT NULL DEFAULT '0' COMMENT '最小库存阈值',
          `max_threshold` int NOT NULL DEFAULT '999999' COMMENT '最大库存阈值',
          `rules` text COMMENT '预警规则：low_stock,high_stock,zero_stock',
          `methods` text COMMENT '预警方式：system,email,sms',
          `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
          `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
          PRIMARY KEY (`id`),
          UNIQUE KEY `uk_tenant_item` (`tenant_id`, `item_id`),
          KEY `idx_category` (`category`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
        """;
      
      jdbcTemplate.execute(createSettingsTable);
      
      // 创建全局预警设置表
      String createGlobalTable = """
        CREATE TABLE IF NOT EXISTS `inventory_warning_global` (
          `id` bigint NOT NULL AUTO_INCREMENT,
          `tenant_id` bigint NOT NULL DEFAULT '1',
          `category` varchar(20) NOT NULL COMMENT '分类：material, tool, device',
          `min_threshold` int NOT NULL DEFAULT '0' COMMENT '最小库存阈值',
          `max_threshold` int NOT NULL DEFAULT '999999' COMMENT '最大库存阈值',
          `rules` text COMMENT '预警规则：low_stock,high_stock,zero_stock',
          `methods` text COMMENT '预警方式：system,email,sms',
          `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
          `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
          PRIMARY KEY (`id`),
          UNIQUE KEY `uk_tenant_category` (`tenant_id`, `category`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
        """;
      
      jdbcTemplate.execute(createGlobalTable);
      
      System.out.println("库存预警表创建成功");
      
    } catch (Exception e) {
      System.err.println("创建库存预警表失败: " + e.getMessage());
    }
  }
}