package com.example.mes.partners;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// 修改RequestMapping路径以匹配前端请求
@RestController
@RequestMapping({"/api/partners/customers", "/api/customers"})
public class CustomerController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  // 提供给销售订单新建页面使用的简化客户接口
  @GetMapping("/simple")
  public ApiResponse<List<Map<String, Object>>> getSimpleCustomers() {
    try {
      String sql = "SELECT id, code, name FROM customer WHERE status = 'active' ORDER BY created_at DESC";
      List<Map<String, Object>> rawCustomers = jdbcTemplate.queryForList(sql);
      
      List<Map<String, Object>> customers = new ArrayList<>();
      for (Map<String, Object> raw : rawCustomers) {
        Map<String, Object> item = new java.util.HashMap<>();
        item.put("id", raw.get("id"));
        item.put("code", raw.get("code"));
        item.put("name", raw.get("name"));
        customers.add(item);
      }
      
      return ApiResponse.ok(customers);
    } catch (Exception e) {
      System.err.println("获取客户简要信息失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("获取客户简要信息失败: " + e.getMessage());
    }
  }

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "10") int size,
    @RequestParam(value = "code", required = false) String code,
    @RequestParam(value = "name", required = false) String name,
    @RequestParam(value = "status", required = false) String status,
    @RequestParam(value = "industry", required = false) String industry) {
    
    try {
      System.out.println("=== 开始查询客户真实数据 ===");
      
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
      if (status != null && !status.isEmpty()) {
        whereClause.append(" AND status = ?");
        params.add(status);
      }
      if (industry != null && !industry.isEmpty()) {
        whereClause.append(" AND industry = ?");
        params.add(industry);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM customer " + whereClause.toString();
      System.out.println("=== 执行客户总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT id, code, name, contact_person, phone, email, address, industry, credit_level, status, created_at, updated_at FROM customer " + 
                      whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
      List<Object> dataParams = new ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行客户分页 SQL: " + dataSql + " ===");
      System.out.println("=== 参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawCustomers = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== 客户查询结果数量: " + rawCustomers.size() + " ===");
      
      List<Map<String, Object>> customers = new ArrayList<>();
      for (Map<String, Object> raw : rawCustomers) {
        Map<String, Object> item = new java.util.HashMap<>();
        item.put("id", raw.get("id"));
        item.put("code", raw.get("code"));
        item.put("name", raw.get("name"));
        item.put("contact", raw.get("contact_person"));
        item.put("phone", raw.get("phone"));
        item.put("email", raw.get("email"));
        item.put("address", raw.get("address"));
        item.put("industry", raw.get("industry"));
        item.put("creditLevel", raw.get("credit_level"));
        item.put("status", raw.get("status") != null ? raw.get("status") : "active");
        item.put("enabled", !"disabled".equals(raw.get("status")));
        item.put("createdAt", raw.get("created_at"));
        item.put("updatedAt", raw.get("updated_at"));
        customers.add(item);
      }
      
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", customers);
      result.put("total", total);
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== 客户查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + customers.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("查询客户失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("查询客户失败: " + e.getMessage());
    }
  }

  @GetMapping("/{id}")
  public ApiResponse<Map<String, Object>> getById(@PathVariable("id") Long id) {
    try {
      String sql = "SELECT id, code, name, contact_person, phone, email, address, industry, credit_level, status, remark, created_at, updated_at FROM customer WHERE id = ?";
      
      List<Map<String, Object>> result = jdbcTemplate.queryForList(sql, id);
      
      if (result.isEmpty()) {
        return ApiResponse.error("客户不存在");
      }
      
      Map<String, Object> raw = result.get(0);
      Map<String, Object> customer = new java.util.HashMap<>();
      customer.put("id", raw.get("id"));
      customer.put("code", raw.get("code"));
      customer.put("name", raw.get("name"));
      customer.put("contact", raw.get("contact_person"));
      customer.put("phone", raw.get("phone"));
      customer.put("email", raw.get("email"));
      customer.put("address", raw.get("address"));
      customer.put("industry", raw.get("industry"));
      customer.put("creditLevel", raw.get("credit_level"));
      customer.put("status", raw.get("status"));
      customer.put("remark", raw.get("remark"));
      customer.put("createdAt", raw.get("created_at"));
      customer.put("updatedAt", raw.get("updated_at"));
      customer.put("enabled", !"disabled".equals(raw.get("status")));
      
      return ApiResponse.ok(customer);
      
    } catch (Exception e) {
      System.err.println("客户详情查询失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("查询失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    String sql = "INSERT INTO customer (code, name, contact_person, phone, email, address, industry, credit_level, status, remark, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'active', ?, ?, NOW(), NOW())";
    
    jdbcTemplate.update(sql,
      req.get("code"),
      req.get("name"),
      req.get("contact"),
      req.get("phone"),
      req.get("email"),
      req.get("address"),
      req.get("industry"),
      req.get("creditLevel"),
      req.get("remark"),
      1L  // 默认租户ID
    );
    
    return ApiResponse.ok(Map.of("success", true, "message", "客户创建成功"));
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable("id") Long id, @RequestBody Map<String, Object> req) {
    String sql = "UPDATE customer SET code = ?, name = ?, contact_person = ?, phone = ?, email = ?, address = ?, industry = ?, credit_level = ?, status = ?, remark = ?, updated_at = NOW() WHERE id = ?";
    
    jdbcTemplate.update(sql,
      req.get("code"),
      req.get("name"),
      req.get("contact"),
      req.get("phone"),
      req.get("email"),
      req.get("address"),
      req.get("industry"),
      req.get("creditLevel"),
      req.get("status"),
      req.get("remark"),
      id
    );
    
    return ApiResponse.ok(Map.of("success", true, "message", "客户更新成功"));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable("id") String idStr) {
    try {
      System.out.println("=== 删除客户: ID=" + idStr + " ===");
      
      // 尝试解析为数字ID，如果失败则按编码处理
      Object idParam = idStr;
      String whereClause = "id = ?";
      
      try {
        Long numericId = Long.parseLong(idStr);
        idParam = numericId;
      } catch (NumberFormatException e) {
        // 如果不是数字，按编码查询
        whereClause = "code = ?";
        System.out.println("=== 按编码删除客户: CODE=" + idStr + " ===");
      }
      
      // 检查是否有关联的销售订单
      String checkSql = "SELECT COUNT(*) FROM sales_order WHERE customer_id = ?";
      try {
        Integer orderCount = jdbcTemplate.queryForObject(checkSql, Integer.class, idParam);
        if (orderCount != null && orderCount > 0) {
          return ApiResponse.error("该客户存在关联的销售订单，无法删除");
        }
      } catch (Exception e) {
        System.out.println("=== 检查关联订单时出错，继续删除操作 ===");
      }
      
      String sql = "DELETE FROM customer WHERE " + whereClause;
      int deleted = jdbcTemplate.update(sql, idParam);
      
      if (deleted > 0) {
        System.out.println("=== 客户删除成功 ===");
        return ApiResponse.ok(Map.of("success", true, "message", "客户删除成功"));
      } else {
        System.out.println("=== 客户不存在或无权限 ===");
        return ApiResponse.error("客户不存在或无权限");
      }
    } catch (Exception e) {
      System.err.println("=== 删除客户失败: " + e.getMessage() + " ===");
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
        return ApiResponse.error("请选择要删除的客户");
      }
      
      System.out.println("=== 批量删除客户: IDs=" + ids + " ===");
      
      // 分别处理数字ID和字符串编码
      java.util.List<Long> numericIds = new java.util.ArrayList<>();
      java.util.List<String> codeIds = new java.util.ArrayList<>();
      
      for (Object id : ids) {
        String idStr = String.valueOf(id);
        try {
          Long numericId = Long.parseLong(idStr);
          numericIds.add(numericId);
        } catch (NumberFormatException e) {
          codeIds.add(idStr);
        }
      }
      
      // 检查数字ID的客户是否有关联的销售订单
      if (!numericIds.isEmpty()) {
        String placeholders = String.join(",", java.util.Collections.nCopies(numericIds.size(), "?"));
        String checkSql = "SELECT customer_id, COUNT(*) as order_count FROM sales_order WHERE customer_id IN (" + placeholders + ") GROUP BY customer_id";
        try {
          List<Map<String, Object>> relatedOrders = jdbcTemplate.queryForList(checkSql, numericIds.toArray());
          if (!relatedOrders.isEmpty()) {
            StringBuilder errorMsg = new StringBuilder("以下客户存在关联的销售订单，无法删除：");
            for (Map<String, Object> order : relatedOrders) {
              errorMsg.append(" 客户ID ").append(order.get("customer_id")).append(" 有 ").append(order.get("order_count")).append(" 个订单");
            }
            return ApiResponse.error(errorMsg.toString());
          }
        } catch (Exception e) {
          System.out.println("=== 检查关联订单时出错: " + e.getMessage() + "，继续删除操作 ===");
        }
      }
      
      // 检查编码ID的客户是否有关联的销售订单
      if (!codeIds.isEmpty()) {
        String placeholders = String.join(",", java.util.Collections.nCopies(codeIds.size(), "?"));
        String checkSql = "SELECT c.code, COUNT(so.id) as order_count FROM customer c LEFT JOIN sales_order so ON c.id = so.customer_id WHERE c.code IN (" + placeholders + ") AND so.id IS NOT NULL GROUP BY c.code";
        try {
          List<Map<String, Object>> relatedOrders = jdbcTemplate.queryForList(checkSql, codeIds.toArray());
          if (!relatedOrders.isEmpty()) {
            StringBuilder errorMsg = new StringBuilder("以下客户存在关联的销售订单，无法删除：");
            for (Map<String, Object> order : relatedOrders) {
              errorMsg.append(" 客户编码 ").append(order.get("code")).append(" 有 ").append(order.get("order_count")).append(" 个订单");
            }
            return ApiResponse.error(errorMsg.toString());
          }
        } catch (Exception e) {
          System.out.println("=== 检查关联订单时出错: " + e.getMessage() + "，继续删除操作 ===");
        }
      }
      
      int totalDeleted = 0;
      
      // 删除数字ID的记录
      if (!numericIds.isEmpty()) {
        String placeholders = String.join(",", java.util.Collections.nCopies(numericIds.size(), "?"));
        String sql = "DELETE FROM customer WHERE id IN (" + placeholders + ")";
        int deleted = jdbcTemplate.update(sql, numericIds.toArray());
        totalDeleted += deleted;
        System.out.println("=== 按ID删除了 " + deleted + " 条记录 ===");
      }
      
      // 删除编码ID的记录
      if (!codeIds.isEmpty()) {
        String placeholders = String.join(",", java.util.Collections.nCopies(codeIds.size(), "?"));
        String sql = "DELETE FROM customer WHERE code IN (" + placeholders + ")";
        int deleted = jdbcTemplate.update(sql, codeIds.toArray());
        totalDeleted += deleted;
        System.out.println("=== 按编码删除了 " + deleted + " 条记录 ===");
      }
      
      System.out.println("=== 批量删除成功，总共删除了 " + totalDeleted + " 条记录 ===");
      return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了 " + totalDeleted + " 条记录"));
    } catch (Exception e) {
      System.err.println("=== 批量删除客户失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("批量删除失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}/status")
  public ApiResponse<Map<String, Object>> updateStatus(@PathVariable("id") String idStr, @RequestBody Map<String, Object> req) {
    try {
      System.out.println("=== 更新客户状态: ID=" + idStr + ", 状态=" + req.get("status") + " ===");
      
      // 尝试解析为数字ID，如果失败则按编码处理
      Object idParam = idStr;
      String whereClause = "id = ?";
      
      try {
        Long numericId = Long.parseLong(idStr);
        idParam = numericId;
      } catch (NumberFormatException e) {
        // 如果不是数字，按编码查询
        whereClause = "code = ?";
        System.out.println("=== 按编码更新客户状态: CODE=" + idStr + " ===");
      }
      
      String sql = "UPDATE customer SET status = ?, updated_at = NOW() WHERE " + whereClause;
      int updated = jdbcTemplate.update(sql, req.get("status"), idParam);
      
      if (updated > 0) {
        System.out.println("=== 客户状态更新成功 ===");
        return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
      } else {
        System.out.println("=== 客户不存在或无权限 ===");
        return ApiResponse.error("客户不存在或无权限");
      }
    } catch (Exception e) {
      System.err.println("=== 更新客户状态失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("状态更新失败: " + e.getMessage());
    }
  }
}