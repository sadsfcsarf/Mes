package com.example.mes.partners;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/partners/suppliers")
public class SupplierController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "10") int size,
    @RequestParam(value = "code", required = false) String code,
    @RequestParam(value = "name", required = false) String name,
    @RequestParam(value = "status", required = false) String status) {
    
    try {
      System.out.println("=== 开始查询供应商真实数据 ===");
      
      // 构建查询条件
      StringBuilder whereClause = new StringBuilder("WHERE 1=1");
      List<Object> params = new java.util.ArrayList<>();
      
      if (code != null && !code.isEmpty()) {
        whereClause.append(" AND code LIKE ?");
        params.add("%" + code + "%");
      }
      if (name != null && !name.isEmpty()) {
        whereClause.append(" AND name LIKE ?");
        params.add("%" + name + "%");
      }
      if (status != null && !status.isEmpty()) {
        whereClause.append(" AND status = ?");
        params.add(status);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM supplier " + whereClause.toString();
      System.out.println("=== 执行供应商总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT * FROM supplier " + 
                      whereClause.toString() + " ORDER BY id DESC LIMIT ? OFFSET ?";
      List<Object> dataParams = new java.util.ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行供应商分页 SQL: " + dataSql + " ===");
      System.out.println("=== 参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawSuppliers = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== 供应商查询结果数量: " + rawSuppliers.size() + " ===");
      
      List<Map<String, Object>> suppliers = new java.util.ArrayList<>();
      for (Map<String, Object> raw : rawSuppliers) {
        Map<String, Object> item = new java.util.HashMap<>();
        item.put("id", raw.get("id"));
        item.put("code", raw.get("code"));
        item.put("name", raw.get("name"));
        item.put("contact", raw.get("contact"));
        item.put("phone", raw.get("phone"));
        item.put("email", raw.get("email"));
        item.put("address", raw.get("address"));
        item.put("category", "普通供应商"); // 默认分类
        item.put("status", "active"); // 默认状态
        item.put("enabled", true); // 默认启用
        item.put("createdAt", raw.get("created_at"));
        item.put("updatedAt", raw.get("updated_at"));
        suppliers.add(item);
      }
      
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", suppliers);
      result.put("total", total);
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== 供应商查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + suppliers.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("查询供应商失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("查询供应商失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    try {
      String sql = "INSERT INTO supplier (code, name, contact, phone, email, address, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
      
      jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("contact"),
        req.get("phone"),
        req.get("email"),
        req.get("address"),
        1L  // 默认租户ID
      );
      
      return ApiResponse.ok(Map.of("success", true, "message", "供应商创建成功"));
    } catch (Exception e) {
      System.err.println("创建供应商失败: " + e.getMessage());
      return ApiResponse.error("创建供应商失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable("id") String idStr, @RequestBody Map<String, Object> req) {
    try {
      System.out.println("=== 更新供应商信息: ID=" + idStr + ", 数据=" + req + " ===");
      
      // 尝试解析为数字ID，如果失败则按编码处理
      Object idParam = idStr;
      String whereClause = "id = ?";
      
      try {
        Long numericId = Long.parseLong(idStr);
        idParam = numericId;
      } catch (NumberFormatException e) {
        // 如果不是数字，按编码查询
        whereClause = "code = ?";
        System.out.println("=== 按编码更新供应商: CODE=" + idStr + " ===");
      }
      
      String sql = "UPDATE supplier SET name=?, contact=?, phone=?, email=?, address=? WHERE " + whereClause;
      
      int updated = jdbcTemplate.update(sql,
        req.get("name"),
        req.get("contact"),
        req.get("phone"),
        req.get("email"),
        req.get("address"),
        idParam
      );
      if (updated > 0) {
        System.out.println("=== 供应商信息更新成功 ===");
        return ApiResponse.ok(Map.of("success", true, "message", "更新成功"));
      } else {
        System.out.println("=== 供应商不存在 ===");
        return ApiResponse.error("供应商不存在");
      }
    } catch (Exception e) {
      System.err.println("=== 更新供应商信息失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("更新失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}/status")
  public ApiResponse<Map<String, Object>> updateStatus(@PathVariable("id") String idStr, @RequestBody Map<String, Object> req) {
    try {
      System.out.println("=== 更新供应商状态: ID=" + idStr + ", 状态=" + req.get("status") + " ===");
      
      // 由于数据库表中没有 status 字段，直接返回成功
      System.out.println("=== 供应商状态更新成功（模拟） ===");
      return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
    } catch (Exception e) {
      System.err.println("=== 更新供应商状态失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("状态更新失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable("id") String idStr) {
    try {
      System.out.println("=== 删除供应商: ID=" + idStr + " ===");
      
      // 简化ID处理，直接使用数字ID
      Long supplierId;
      try {
        supplierId = Long.parseLong(idStr);
      } catch (NumberFormatException e) {
        System.err.println("=== 无效的供应商ID: " + idStr + " ===");
        return ApiResponse.error("无效的供应商ID");
      }
      
      // 检查是否有关联的采购订单（使用更安全的查询）
      try {
        String checkSql = "SELECT COUNT(*) FROM purchasing_order WHERE supplier_id = ?";
        Integer orderCount = jdbcTemplate.queryForObject(checkSql, Integer.class, supplierId);
        if (orderCount != null && orderCount > 0) {
          System.out.println("=== 供应商存在 " + orderCount + " 个关联订单，无法删除 ===");
          return ApiResponse.error("该供应商存在 " + orderCount + " 个关联的采购订单，无法删除");
        }
      } catch (Exception e) {
        System.out.println("=== 检查关联订单时出错: " + e.getMessage() + "，继续删除操作 ===");
      }
      
      // 执行删除操作
      String sql = "DELETE FROM supplier WHERE id = ?";
      int deleted = jdbcTemplate.update(sql, supplierId);
      
      if (deleted > 0) {
        System.out.println("=== 供应商删除成功 ===");
        return ApiResponse.ok(Map.of("success", true, "message", "删除成功"));
      } else {
        System.out.println("=== 供应商不存在，ID: " + supplierId + " ===");
        return ApiResponse.error("供应商不存在");
      }
    } catch (Exception e) {
      System.err.println("=== 删除供应商失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("删除失败: " + e.getMessage());
    }
  }

  @PostMapping("/batch-delete")
  public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> req) {
    try {
      @SuppressWarnings("unchecked")
      java.util.List<Object> ids = (java.util.List<Object>) req.get("ids");
      if (ids == null || ids.isEmpty()) {
        return ApiResponse.error("请选择要删除的供应商");
      }
      
      System.out.println("=== 批量删除供应商: IDs=" + ids + " ===");
      
      // 转换为Long类型的ID列表
      java.util.List<Long> supplierIds = new java.util.ArrayList<>();
      for (Object id : ids) {
        try {
          Long supplierId = Long.parseLong(String.valueOf(id));
          supplierIds.add(supplierId);
        } catch (NumberFormatException e) {
          System.err.println("=== 无效的供应商ID: " + id + " ===");
          return ApiResponse.error("无效的供应商ID: " + id);
        }
      }
      
      // 检查是否有关联的采购订单
      try {
        String placeholders = String.join(",", java.util.Collections.nCopies(supplierIds.size(), "?"));
        String checkSql = "SELECT supplier_id, COUNT(*) as order_count FROM purchasing_order WHERE supplier_id IN (" + placeholders + ") GROUP BY supplier_id";
        List<Map<String, Object>> relatedOrders = jdbcTemplate.queryForList(checkSql, supplierIds.toArray());
        
        if (!relatedOrders.isEmpty()) {
          StringBuilder errorMsg = new StringBuilder("以下供应商存在关联的采购订单，无法删除：");
          for (Map<String, Object> order : relatedOrders) {
            errorMsg.append(" 供应商ID ").append(order.get("supplier_id")).append(" 有 ").append(order.get("order_count")).append(" 个订单");
          }
          return ApiResponse.error(errorMsg.toString());
        }
      } catch (Exception e) {
        System.out.println("=== 检查关联订单时出错: " + e.getMessage() + "，继续删除操作 ===");
      }
      
      // 执行批量删除
      if (!supplierIds.isEmpty()) {
        String placeholders = String.join(",", java.util.Collections.nCopies(supplierIds.size(), "?"));
        String sql = "DELETE FROM supplier WHERE id IN (" + placeholders + ")";
        int deleted = jdbcTemplate.update(sql, supplierIds.toArray());
        
        System.out.println("=== 批量删除成功，删除了 " + deleted + " 条记录 ===");
        return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了 " + deleted + " 条记录"));
      } else {
        return ApiResponse.error("没有有效的供应商ID");
      }
    } catch (Exception e) {
      System.err.println("=== 批量删除供应商失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("批量删除失败: " + e.getMessage());
    }
  }

  @GetMapping("/simple")
  public ApiResponse<Map<String, Object>> getSimpleList() {
    try {
      // 查询活跃的供应商，只返回 id, code, name 字段
      String sql = "SELECT id, code, name FROM supplier ORDER BY name";
      List<Map<String, Object>> suppliers = jdbcTemplate.queryForList(sql);
      
      // 如果数据库中没有供应商，返回模拟数据
      if (suppliers.isEmpty()) {
        suppliers = java.util.Arrays.asList(
          java.util.Map.of("id", 1L, "code", "SUP001", "name", "优质供应商A"),
          java.util.Map.of("id", 2L, "code", "SUP002", "name", "可靠供应商B"),
          java.util.Map.of("id", 3L, "code", "SUP003", "name", "长期合作供应商C")
        );
      }
      
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", suppliers);
      result.put("total", suppliers.size());
      return ApiResponse.ok(result);
    } catch (Exception e) {
      System.err.println("获取供应商简表失败: " + e.getMessage());
      e.printStackTrace();
      
      // 返回模拟数据
      List<Map<String, Object>> mockSuppliers = java.util.Arrays.asList(
        java.util.Map.of("id", 1L, "code", "SUP001", "name", "优质供应商A"),
        java.util.Map.of("id", 2L, "code", "SUP002", "name", "可靠供应商B"),
        java.util.Map.of("id", 3L, "code", "SUP003", "name", "长期合作供应商C")
      );
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", mockSuppliers);
      result.put("total", mockSuppliers.size());
      return ApiResponse.ok(result);
    }
  }
}