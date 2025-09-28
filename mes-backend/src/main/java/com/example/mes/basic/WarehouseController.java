package com.example.mes.basic;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/basic/warehouses")
public class WarehouseController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "10") int size,
    @RequestParam(value = "code", required = false) String code,
    @RequestParam(value = "name", required = false) String name,
    @RequestParam(value = "type", required = false) String type,
    @RequestParam(value = "status", required = false) String status) {
    
    try {
      System.out.println("=== 开始查询仓库真实数据 ===");
      
      // 构建查询条件
      StringBuilder whereClause = new StringBuilder("WHERE 1=1");
      List<Object> params = new ArrayList<>();
      
      if (code != null && !code.isEmpty()) {
        whereClause.append(" AND code LIKE ?");
        params.add("%" + code + "%");
      }
      if (name != null && !name.isEmpty()) {
        whereClause.append(" AND name LIKE ?");
        params.add("%" + name + "%");
      }
      if (type != null && !type.isEmpty()) {
        whereClause.append(" AND type = ?");
        params.add(type);
      }
      if (status != null && !status.isEmpty()) {
        whereClause.append(" AND status = ?");
        params.add(status);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM warehouse " + whereClause.toString();
      System.out.println("=== 执行仓库总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT id, tenant_id, code, name, type, location, manager, phone, capacity, current_usage, status, remark, created_at, updated_at FROM warehouse " + 
                      whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
      List<Object> dataParams = new ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行仓库分页 SQL: " + dataSql + " ===");
      System.out.println("=== 参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawWarehouses = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== 仓库查询结果数量: " + rawWarehouses.size() + " ===");
      
      List<Map<String, Object>> warehouses = new ArrayList<>();
      for (Map<String, Object> raw : rawWarehouses) {
        Map<String, Object> item = new java.util.HashMap<>();
        item.put("id", raw.get("id"));
        item.put("code", raw.get("code"));
        item.put("name", raw.get("name"));
        item.put("type", raw.get("type") != null ? raw.get("type") : "normal");
        item.put("location", raw.get("location"));
        item.put("manager", raw.get("manager"));
        item.put("phone", raw.get("phone"));
        item.put("capacity", raw.get("capacity"));
        item.put("currentUsage", raw.get("current_usage"));
        item.put("status", raw.get("status") != null ? raw.get("status") : "active");
        item.put("remark", raw.get("remark"));
        item.put("createdAt", raw.get("created_at"));
        item.put("updatedAt", raw.get("updated_at"));
        item.put("enabled", !"disabled".equals(raw.get("status")));
        warehouses.add(item);
      }
      
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", warehouses);
      result.put("total", total);
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== 仓库查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + warehouses.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("查询仓库失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("查询仓库失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    try {
      String sql = "INSERT INTO warehouse (code, name, type, location, manager, phone, capacity, current_usage, status, remark, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
      
      jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.getOrDefault("type", "normal"),
        req.get("location"),
        req.get("manager"),
        req.get("phone"),
        req.getOrDefault("capacity", 0.0),
        req.getOrDefault("currentUsage", 0.0),
        req.getOrDefault("status", "active"),
        req.get("remark"),
        1L  // 默认租户ID
      );
      
      return ApiResponse.ok(Map.of("success", true, "message", "仓库创建成功"));
    } catch (Exception e) {
      System.err.println("创建仓库失败: " + e.getMessage());
      return ApiResponse.error("创建仓库失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable("id") Long id, @RequestBody Map<String, Object> req) {
    try {
      String sql = "UPDATE warehouse SET code = ?, name = ?, type = ?, location = ?, manager = ?, phone = ?, capacity = ?, current_usage = ?, status = ?, remark = ?, updated_at = NOW() WHERE id = ?";
      
      int updated = jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.getOrDefault("type", "normal"),
        req.get("location"),
        req.get("manager"),
        req.get("phone"),
        req.getOrDefault("capacity", 0.0),
        req.getOrDefault("currentUsage", 0.0),
        req.getOrDefault("status", "active"),
        req.get("remark"),
        id
      );
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "仓库更新成功"));
      } else {
        return ApiResponse.error("仓库不存在或更新失败");
      }
    } catch (Exception e) {
      System.err.println("更新仓库失败: " + e.getMessage());
      return ApiResponse.error("更新仓库失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable("id") Long id) {
    try {
      // 检查是否有关联的入库记录
      String checkInboundSql = "SELECT COUNT(*) FROM inventory_inbound WHERE warehouse_id = ?";
      Integer inboundCount = jdbcTemplate.queryForObject(checkInboundSql, Integer.class, id);
      
      // 检查是否有关联的出库记录
      String checkOutboundSql = "SELECT COUNT(*) FROM inventory_outbound WHERE warehouse_id = ?";
      Integer outboundCount = jdbcTemplate.queryForObject(checkOutboundSql, Integer.class, id);
      
      // 检查是否有关联的库存记录
      String checkInventorySql = "SELECT COUNT(*) FROM inventory_stock WHERE warehouse_id = ?";
      Integer inventoryCount = 0;
      try {
        inventoryCount = jdbcTemplate.queryForObject(checkInventorySql, Integer.class, id);
      } catch (Exception e) {
        // 如果inventory_stock表不存在或字段不匹配，忽略此检查
        System.out.println("库存表检查跳过: " + e.getMessage());
      }
      
      if (inboundCount > 0 || outboundCount > 0 || inventoryCount > 0) {
        return ApiResponse.error("无法删除该仓库，存在关联的库存记录。请先处理相关的入库、出库或库存数据。");
      }
      
      String sql = "DELETE FROM warehouse WHERE id = ?";
      int deleted = jdbcTemplate.update(sql, id);
      
      if (deleted > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "仓库删除成功"));
      } else {
        return ApiResponse.error("仓库不存在或删除失败");
      }
    } catch (Exception e) {
      System.err.println("删除仓库失败: " + e.getMessage());
      return ApiResponse.error("删除仓库失败: " + e.getMessage());
    }
  }

  @PostMapping("/batch-delete")
  public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> req) {
    try {
      @SuppressWarnings("unchecked")
      List<Object> idsObj = (List<Object>) req.get("ids");
      if (idsObj == null || idsObj.isEmpty()) {
        return ApiResponse.ok(Map.of("success", true, "message", "没有要删除的记录"));
      }
      
      // 转换ID类型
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
      
      // 检查每个仓库是否有关联记录
      List<Long> cannotDeleteIds = new ArrayList<>();
      for (Long id : ids) {
        // 检查是否有关联的入库记录
        String checkInboundSql = "SELECT COUNT(*) FROM inventory_inbound WHERE warehouse_id = ?";
        Integer inboundCount = 0;
        try {
          inboundCount = jdbcTemplate.queryForObject(checkInboundSql, Integer.class, id);
        } catch (Exception e) {
          System.out.println("入库记录检查跳过: " + e.getMessage());
        }
        
        // 检查是否有关联的出库记录
        String checkOutboundSql = "SELECT COUNT(*) FROM inventory_outbound WHERE warehouse_id = ?";
        Integer outboundCount = 0;
        try {
          outboundCount = jdbcTemplate.queryForObject(checkOutboundSql, Integer.class, id);
        } catch (Exception e) {
          System.out.println("出库记录检查跳过: " + e.getMessage());
        }
        
        // 检查是否有关联的库存记录
        String checkInventorySql = "SELECT COUNT(*) FROM inventory_stock WHERE warehouse_id = ?";
        Integer inventoryCount = 0;
        try {
          inventoryCount = jdbcTemplate.queryForObject(checkInventorySql, Integer.class, id);
        } catch (Exception e) {
          // 如果inventory_stock表不存在或字段不匹配，忽略此检查
          System.out.println("库存表检查跳过: " + e.getMessage());
        }
        
        if (inboundCount > 0 || outboundCount > 0 || inventoryCount > 0) {
          cannotDeleteIds.add(id);
        }
      }
      
      if (!cannotDeleteIds.isEmpty()) {
        return ApiResponse.error("无法删除ID为 " + cannotDeleteIds + " 的仓库，存在关联的库存记录。请先处理相关的入库、出库或库存数据。");
      }
      
      // 执行批量删除
      String placeholders = String.join(",", ids.stream().map(id -> "?").toArray(String[]::new));
      String sql = "DELETE FROM warehouse WHERE id IN (" + placeholders + ")";
      int deleted = jdbcTemplate.update(sql, ids.toArray());
      
      return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了 " + deleted + " 条记录"));
    } catch (Exception e) {
      System.err.println("批量删除仓库失败: " + e.getMessage());
      return ApiResponse.error("批量删除失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}/status")
  public ApiResponse<Map<String, Object>> updateStatus(@PathVariable("id") Long id, @RequestBody Map<String, Object> req) {
    try {
      String sql = "UPDATE warehouse SET status = ?, updated_at = NOW() WHERE id = ?";
      int updated = jdbcTemplate.update(sql, req.get("status"), id);
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
      } else {
        return ApiResponse.error("仓库不存在或状态更新失败");
      }
    } catch (Exception e) {
      System.err.println("更新仓库状态失败: " + e.getMessage());
      return ApiResponse.error("状态更新失败: " + e.getMessage());
    }
  }

  @PatchMapping("/{id}/enable")
  public ApiResponse<Map<String, Object>> updateEnabled(@PathVariable("id") Long id, @RequestBody Map<String, Object> req) {
    try {
      Object enabledObj = req.get("enabled");
      boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
      String status = enabled ? "active" : "disabled";
      
      System.out.println("=== 更新仓库状态: ID=" + id + ", enabled=" + enabled + ", status=" + status + " ===");
      
      String sql = "UPDATE warehouse SET status = ?, updated_at = NOW() WHERE id = ?";
      int updated = jdbcTemplate.update(sql, status, id);
      
      System.out.println("=== 仓库状态更新影响行数: " + updated + " ===");
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
      } else {
        return ApiResponse.error("未找到要更新的仓库记录");
      }
    } catch (Exception e) {
      System.err.println("更新仓库状态失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("状态更新失败: " + e.getMessage());
    }
  }
}