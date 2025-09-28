package com.example.mes.basic;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/basic/material-tools")
public class MaterialToolController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "10") int size,
    @RequestParam(value = "code", required = false) String code,
    @RequestParam(value = "name", required = false) String name,
    @RequestParam(value = "category", required = false) String category) {
    
    try {
      System.out.println("=== 开始查询原料工具真实数据 ===");
      
      // 先检查数据库中的总体情况
      try {
        String totalCountSql = "SELECT COUNT(*) FROM material_tool";
        Integer allCount = jdbcTemplate.queryForObject(totalCountSql, Integer.class);
        System.out.println("=== 数据库中原料工具总数（所有租户）: " + allCount + " ===");
        
        String tenantCountSql = "SELECT tenant_id, COUNT(*) as count FROM material_tool GROUP BY tenant_id";
        List<Map<String, Object>> tenantCounts = jdbcTemplate.queryForList(tenantCountSql);
        System.out.println("=== 各租户原料工具数量分布: " + tenantCounts + " ===");
      } catch (Exception e) {
        System.out.println("=== 查询数据库统计信息失败: " + e.getMessage() + " ===");
      }
      
      // 构建查询条件 - 显示所有租户的原料工具数据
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
        whereClause.append(" AND category = ?");
        params.add(category);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM material_tool " + whereClause.toString();
      System.out.println("=== 执行原料工具总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      if (total == null) total = 0;
      
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT id, tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, " +
                      "CASE WHEN created_at IS NULL OR created_at < '1970-01-01' THEN NOW() ELSE created_at END as created_at, " +
                      "CASE WHEN updated_at IS NULL OR updated_at < '1970-01-01' THEN NOW() ELSE updated_at END as updated_at " +
                      "FROM material_tool " + whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
      
      List<Object> dataParams = new ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行原料工具分页 SQL: " + dataSql + " ===");
      System.out.println("=== 分页查询参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawMaterials = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== 原料工具查询结果数量: " + rawMaterials.size() + " ===");
      
      // 转换字段名为驼峰格式
      List<Map<String, Object>> materials = new ArrayList<>();
      for (Map<String, Object> raw : rawMaterials) {
        Map<String, Object> item = new java.util.HashMap<>();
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
        item.put("createdAt", raw.get("created_at"));
        item.put("updatedAt", raw.get("updated_at"));
        // 处理状态字段
        Object statusObj = raw.get("status");
        item.put("status", statusObj != null ? statusObj : "active");
        item.put("enabled", !"disabled".equals(statusObj));
        materials.add(item);
      }
      
      // 返回符合前端期望的分页格式
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", materials);
      result.put("total", total); // 使用实际的总数
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== 原料工具查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + materials.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("=== 原料工具查询异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      
      // 返回空结果，不使用模拟数据
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", new ArrayList<>());
      result.put("total", 0);
      result.put("page", page);
      result.put("size", size);
      
      return ApiResponse.error("查询原料工具数据失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    try {
      // 生成工具编码（如果未提供）
      String toolCode = req.get("code") != null ? req.get("code").toString() : null;
      if (toolCode == null || toolCode.trim().isEmpty()) {
        try {
          String maxCodeSql = "SELECT MAX(CAST(SUBSTRING(code, 3) AS UNSIGNED)) as max_num FROM material_tool WHERE code REGEXP '^MT[0-9]+$'";
          List<Map<String, Object>> maxResults = jdbcTemplate.queryForList(maxCodeSql);
          int maxNum = 0;
          if (!maxResults.isEmpty() && maxResults.get(0).get("max_num") != null) {
            maxNum = ((Number) maxResults.get(0).get("max_num")).intValue();
          }
          toolCode = String.format("MT%03d", maxNum + 1);
        } catch (Exception e) {
          toolCode = "MT" + System.currentTimeMillis() % 10000;
        }
      }
      
      // 插入物料工具数据
      String sql = "INSERT INTO material_tool (tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, status, remark, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
      
      int inserted = jdbcTemplate.update(sql,
        1L, // 默认使用 tenant_id = 1
        toolCode,
        req.get("name"),
        req.get("model"),
        req.get("type"),
        req.get("category"),
        req.get("spec"),
        req.get("unit"),
        req.get("billingUnit"),
        req.get("brand"),
        req.get("customerPartNo"),
        req.getOrDefault("status", "active"),
        req.get("remark")
      );
      
      if (inserted > 0) {
        System.out.println("=== 物料工具创建成功，编码: " + toolCode + " ===");
        return ApiResponse.ok(Map.of("success", true, "message", "物料工具创建成功", "code", toolCode, "inserted", inserted));
      } else {
        return ApiResponse.error("物料工具创建失败：插入数据失败");
      }
    } catch (Exception e) {
      System.err.println("=== 创建物料工具异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("创建物料工具失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable("id") String id, @RequestBody Map<String, Object> req) {
    try {
      // 更新真实数据，支持通过ID或编码查找
      String sql = "UPDATE material_tool SET name=?, model=?, type=?, category=?, spec=?, unit=?, billing_unit=?, brand=?, customer_part_no=?, status=?, remark=?, updated_at=NOW() WHERE (id=? OR code=?)";
      
      String status = Boolean.TRUE.equals(req.get("enabled")) ? "active" : "disabled";
      
      int updated = jdbcTemplate.update(sql,
        req.get("name"),
        req.get("model"),
        req.get("type"),
        req.get("category"),
        req.get("spec"),
        req.get("unit"),
        req.get("billingUnit"),
        req.get("brand"),
        req.get("customerPartNo"),
        status,
        req.get("remark"),
        id, id
      );

      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "物料工具更新成功", "updated", updated));
      } else {
        return ApiResponse.error("物料工具不存在或更新失败，ID: " + id);
      }
    } catch (Exception e) {
      System.err.println("=== 更新物料工具异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("更新物料工具失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable("id") String id) {
    try {
      // 支持通过ID或编码删除
      String sql = "DELETE FROM material_tool WHERE (id=? OR code=?)";
      int deleted = jdbcTemplate.update(sql, id, id);

      if (deleted > 0) {
        System.out.println("=== 物料工具删除成功，ID: " + id + " ===");
        return ApiResponse.ok(Map.of("success", true, "message", "物料工具删除成功", "deleted", deleted));
      } else {
        System.out.println("=== 物料工具不存在或删除失败，ID: " + id + " ===");
        return ApiResponse.error("物料工具不存在或删除失败，ID: " + id);
      }
    } catch (Exception e) {
      System.err.println("=== 删除物料工具异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("删除物料工具失败: " + e.getMessage());
    }
  }

  @PostMapping("/batch-delete")
  public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> request) {
    try {
      @SuppressWarnings("unchecked")
      List<Object> ids = (List<Object>) request.get("ids");
      if (ids == null || ids.isEmpty()) {
        return ApiResponse.error("请选择要删除的物料工具");
      }

      // 分离数字ID和字符串代码
      List<Long> numericIds = new ArrayList<>();
      List<String> codes = new ArrayList<>();
      
      for (Object id : ids) {
        if (id instanceof Number) {
          numericIds.add(((Number) id).longValue());
        } else if (id instanceof String) {
          String strId = (String) id;
          try {
            // 尝试解析为数字
            numericIds.add(Long.parseLong(strId));
          } catch (NumberFormatException e) {
            // 如果不是数字，当作物料工具代码处理
            codes.add(strId);
          }
        }
      }

      int totalDeleted = 0;
      
      // 删除数字ID匹配的物料工具
      if (!numericIds.isEmpty()) {
        String idPlaceholders = String.join(",", numericIds.stream().map(id -> "?").toArray(String[]::new));
        String idSql = "DELETE FROM material_tool WHERE id IN (" + idPlaceholders + ")";
        totalDeleted += jdbcTemplate.update(idSql, numericIds.toArray());
      }
      
      // 删除代码匹配的物料工具
      if (!codes.isEmpty()) {
        String codePlaceholders = String.join(",", codes.stream().map(code -> "?").toArray(String[]::new));
        String codeSql = "DELETE FROM material_tool WHERE code IN (" + codePlaceholders + ")";
        totalDeleted += jdbcTemplate.update(codeSql, codes.toArray());
      }
      
      System.out.println("=== 批量删除物料工具成功，删除了 " + totalDeleted + " 条记录 ===");
      return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了" + totalDeleted + "条记录"));
    } catch (Exception e) {
      System.err.println("=== 批量删除物料工具异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("批量删除物料工具失败: " + e.getMessage());
    }
  }

  @PatchMapping("/{id}/enable")
  public ApiResponse<Map<String, Object>> updateEnabled(@PathVariable("id") String id, @RequestBody Map<String, Object> request) {
    try {
      Object enabledObj = request.get("enabled");
      boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
      String status = enabled ? "active" : "disabled";
      
      String sql = "UPDATE material_tool SET status=?, updated_at=NOW() WHERE (id=? OR code=?)";
      int updated = jdbcTemplate.update(sql, status, id, id);

      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
      } else {
        return ApiResponse.error("物料工具不存在或更新失败");
      }
    } catch (Exception e) {
      System.err.println("更新物料工具状态失败: " + e.getMessage());
      return ApiResponse.error("更新物料工具状态失败: " + e.getMessage());
    }
  }

  @GetMapping("/{id}")
  public ApiResponse<Map<String, Object>> getById(@PathVariable("id") String id) {
    try {
      // 查询真实数据
      String sql = "SELECT id, tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at, updated_at FROM material_tool WHERE (id = ? OR code = ?)";
      List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, id, id);
      
      if (results.isEmpty()) {
        return ApiResponse.error("物料工具不存在，ID: " + id);
      }
      
      // 转换字段名为驼峰格式
      Map<String, Object> raw = results.get(0);
      Map<String, Object> tool = new java.util.HashMap<>();
      tool.put("id", raw.get("id"));
      tool.put("code", raw.get("code"));
      tool.put("name", raw.get("name"));
      tool.put("model", raw.get("model"));
      tool.put("type", raw.get("type"));
      tool.put("category", raw.get("category"));
      tool.put("spec", raw.get("spec"));
      tool.put("unit", raw.get("unit"));
      tool.put("billingUnit", raw.get("billing_unit"));
      tool.put("brand", raw.get("brand"));
      tool.put("customerPartNo", raw.get("customer_part_no"));
      tool.put("remark", raw.get("remark"));
      tool.put("status", raw.get("status"));
      tool.put("enabled", !"disabled".equals(raw.get("status")));
      tool.put("createdAt", raw.get("created_at"));
      tool.put("updatedAt", raw.get("updated_at"));
      
      return ApiResponse.ok(tool);
    } catch (Exception e) {
      System.err.println("=== 物料工具详情查询异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("查询物料工具详情失败: " + e.getMessage());
    }
  }

  @GetMapping("/categories")
  public ApiResponse<List<String>> getCategories() {
    try {
      String sql = "SELECT DISTINCT category FROM material_tool WHERE category IS NOT NULL ORDER BY category";
      List<String> categories = jdbcTemplate.queryForList(sql, String.class);
      return ApiResponse.ok(categories);
    } catch (Exception e) {
      List<String> mockCategories = List.of("紧固件", "切削工具", "润滑剂", "焦接材料", "安全防护", "电子元件", "包装材料", "清洁用品");
      return ApiResponse.ok(mockCategories);
    }
  }


}