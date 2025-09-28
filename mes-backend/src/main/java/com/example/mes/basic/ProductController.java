package com.example.mes.basic;

import com.example.mes.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/basic/products")
public class ProductController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  // 产品详情查询接口
  @GetMapping("/{id}")
  public ApiResponse<Map<String, Object>> getProduct(@PathVariable String id) {
    try {
      // 先检查表是否存在
      String checkTableSql = "SHOW TABLES LIKE 'product'";
      List<Map<String, Object>> tableExists = jdbcTemplate.queryForList(checkTableSql);
      
      // 查询真实数据
      String sql = "SELECT id, tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at, updated_at FROM product WHERE (id = ? OR code = ?)";
      List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, id, id);
      
      if (results.isEmpty()) {
        return ApiResponse.error("产品不存在，ID: " + id);
      }
      
      // 转换字段名为驼峰格式
      Map<String, Object> raw = results.get(0);
      Map<String, Object> product = new java.util.HashMap<>();
      product.put("id", raw.get("id"));
      product.put("code", raw.get("code"));
      product.put("name", raw.get("name"));
      product.put("model", raw.get("model"));
      product.put("type", raw.get("type"));
      product.put("category", raw.get("category"));
      product.put("spec", raw.get("spec"));
      product.put("unit", raw.get("unit"));
      product.put("billingUnit", raw.get("billing_unit"));
      product.put("brand", raw.get("brand"));
      product.put("customerPartNo", raw.get("customer_part_no"));
      product.put("remark", raw.get("remark"));
      product.put("status", raw.get("status"));
      product.put("enabled", !"disabled".equals(raw.get("status")));
      product.put("createdAt", raw.get("created_at"));
      product.put("updatedAt", raw.get("updated_at"));
      
      return ApiResponse.ok(product);
    } catch (Exception e) {
      System.err.println("=== 产品详情查询异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("查询产品详情失败: " + e.getMessage());
    }
  }

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "10") int size,
    @RequestParam(value = "code", required = false) String code,
    @RequestParam(value = "name", required = false) String name,
    @RequestParam(value = "customerCode", required = false) String customerCode,
    @RequestParam(value = "status", required = false) String status,
    @RequestParam(value = "type", required = false) String type,
    @RequestParam(value = "category", required = false) String category) {
    
    try {
      System.out.println("=== 开始查询产品真实数据 ===");
      
      // 先检查数据库中的总体情况
      try {
        String totalCountSql = "SELECT COUNT(*) FROM product";
        Integer allCount = jdbcTemplate.queryForObject(totalCountSql, Integer.class);
        System.out.println("=== 数据库中产品总数（所有租户）: " + allCount + " ===");
        
        String tenantCountSql = "SELECT tenant_id, COUNT(*) as count FROM product GROUP BY tenant_id";
        List<Map<String, Object>> tenantCounts = jdbcTemplate.queryForList(tenantCountSql);
        System.out.println("=== 各租户产品数量分布: " + tenantCounts + " ===");
      } catch (Exception e) {
        System.out.println("=== 查询数据库统计信息失败: " + e.getMessage() + " ===");
      }
      
      // 构建查询条件 - 显示所有租户的产品数据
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
      if (customerCode != null && !customerCode.trim().isEmpty()) {
        whereClause.append(" AND customer_part_no LIKE ?");
        params.add("%" + customerCode + "%");
      }
      if (status != null && !status.trim().isEmpty()) {
        whereClause.append(" AND status = ?");
        params.add(status);
      }
      if (type != null && !type.trim().isEmpty()) {
        whereClause.append(" AND type = ?");
        params.add(type);
      }
      if (category != null && !category.trim().isEmpty()) {
        whereClause.append(" AND category = ?");
        params.add(category);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM product " + whereClause.toString();
      System.out.println("=== 执行产品总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      if (total == null) total = 0;
      
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT id, tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at, updated_at FROM product " 
                     + whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
      
      List<Object> dataParams = new ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行产品分页 SQL: " + dataSql + " ===");
      System.out.println("=== 参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawProducts = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== 产品查询结果数量: " + rawProducts.size() + " ===");
      
      // 转换字段名为驼峰格式
      List<Map<String, Object>> products = new ArrayList<>();
      for (Map<String, Object> raw : rawProducts) {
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
        products.add(item);
      }
      
      // 返回符合前端期望的分页格式
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", products);
      result.put("total", total); // 使用实际的总数
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== 产品查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + products.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("=== 产品查询异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      
      // 返回空结果，不使用模拟数据
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", new ArrayList<>());
      result.put("total", 0);
      result.put("page", page);
      result.put("size", size);
      
      return ApiResponse.error("查询产品数据失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody ProductCreate req) {
    try {
      // 生成产品编码（如果未提供）
      String productCode = req.getCode();
      if (productCode == null || productCode.trim().isEmpty()) {
        // 查询当前最大编号
        try {
          String maxCodeSql = "SELECT MAX(CAST(SUBSTRING(code, 2) AS UNSIGNED)) as max_num FROM product WHERE code REGEXP '^P[0-9]+$'";
          List<Map<String, Object>> maxResults = jdbcTemplate.queryForList(maxCodeSql);
          int maxNum = 0;
          if (!maxResults.isEmpty() && maxResults.get(0).get("max_num") != null) {
            maxNum = ((Number) maxResults.get(0).get("max_num")).intValue();
          }
          productCode = String.format("P%03d", maxNum + 1);
        } catch (Exception e) {
          // 如果查询失败，使用时间戳生成
          productCode = "P" + System.currentTimeMillis() % 10000;
        }
      }
      
      // 插入产品数据 - 使用默认租户ID
      String sql = "INSERT INTO product (tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'active', NOW(), NOW())";
      
      int inserted = jdbcTemplate.update(sql,
        1L, // 默认使用 tenant_id = 1
        productCode,
        req.getName(),
        req.getModel(),
        req.getType(),
        req.getCategory(),
        req.getSpec(),
        req.getUnit(),
        req.getBillingUnit(),
        req.getBrand(),
        req.getCustomerPartNo(),
        req.getRemark()
      );
      
      if (inserted > 0) {
        System.out.println("=== 产品创建成功，编码: " + productCode + " ===");
        return ApiResponse.ok(Map.of("success", true, "message", "产品创建成功", "code", productCode, "inserted", inserted));
      } else {
        return ApiResponse.error("产品创建失败：插入数据失败");
      }
    } catch (Exception e) {
      System.err.println("=== 创建产品异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("创建产品失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable("id") String id, @RequestBody Map<String, Object> product) {
    try {
      // 更新真实数据
      String sql = "UPDATE product SET name=?, model=?, type=?, category=?, spec=?, unit=?, billing_unit=?, brand=?, customer_part_no=?, remark=?, status=?, updated_at=NOW() WHERE (id=? OR code=?)";
      
      String status = Boolean.TRUE.equals(product.get("enabled")) ? "active" : "disabled";
      
      int updated = jdbcTemplate.update(sql,
        product.get("name"),
        product.get("model"),
        product.get("type"),
        product.get("category"),
        product.get("spec"),
        product.get("unit"),
        product.get("billingUnit"),
        product.get("brand"),
        product.get("customerPartNo"),
        product.get("remark"),
        status,
        id, id
      );
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "更新成功", "updated", updated));
      } else {
        return ApiResponse.error("产品不存在或更新失败，ID: " + id);
      }
    } catch (Exception e) {
      System.err.println("=== 产品更新异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("更新产品失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable("id") String id) {
    try {
      // 支持通过ID或编码删除
      String sql = "DELETE FROM product WHERE (id=? OR code=?)";
      int deleted = jdbcTemplate.update(sql, id, id);

      if (deleted > 0) {
        System.out.println("=== 产品删除成功，ID: " + id + " ===");
        return ApiResponse.ok(Map.of("success", true, "message", "产品删除成功", "deleted", deleted));
      } else {
        System.out.println("=== 产品不存在或删除失败，ID: " + id + " ===");
        return ApiResponse.error("产品不存在或删除失败，ID: " + id);
      }
    } catch (Exception e) {
      System.err.println("=== 删除产品异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("删除产品失败: " + e.getMessage());
    }
  }

  @PostMapping("/batch-delete")
  public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> request) {
    try {
      @SuppressWarnings("unchecked")
      List<Object> ids = (List<Object>) request.get("ids");
      if (ids == null || ids.isEmpty()) {
        return ApiResponse.error("请选择要删除的产品");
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
            // 如果不是数字，当作产品代码处理
            codes.add(strId);
          }
        }
      }

      int totalDeleted = 0;
      
      // 删除数字ID匹配的产品
      if (!numericIds.isEmpty()) {
        String idPlaceholders = String.join(",", numericIds.stream().map(id -> "?").toArray(String[]::new));
        String idSql = "DELETE FROM product WHERE id IN (" + idPlaceholders + ")";
        totalDeleted += jdbcTemplate.update(idSql, numericIds.toArray());
      }
      
      // 删除代码匹配的产品
      if (!codes.isEmpty()) {
        String codePlaceholders = String.join(",", codes.stream().map(code -> "?").toArray(String[]::new));
        String codeSql = "DELETE FROM product WHERE code IN (" + codePlaceholders + ")";
        totalDeleted += jdbcTemplate.update(codeSql, codes.toArray());
      }
      
      System.out.println("=== 批量删除产品成功，删除了 " + totalDeleted + " 条记录 ===");
      return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了" + totalDeleted + "条记录"));
    } catch (Exception e) {
      System.err.println("=== 批量删除产品异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("批量删除产品失败: " + e.getMessage());
    }
  }

  @PatchMapping("/{id}/enable")
  public ApiResponse<Map<String, Object>> updateEnabled(@PathVariable("id") Long id, @RequestBody Map<String, Object> request) {
    try {
      Object enabledObj = request.get("enabled");
      boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
      String status = enabled ? "active" : "disabled";
      
      String sql = "UPDATE product SET status=?, updated_at=NOW() WHERE id=?";
      int updated = jdbcTemplate.update(sql, status, id);

      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
      } else {
        return ApiResponse.error("产品不存在或更新失败");
      }
    } catch (Exception e) {
      System.err.println("更新产品状态失败: " + e.getMessage());
      return ApiResponse.error("更新产品状态失败: " + e.getMessage());
    }
  }

  public static class ProductCreate {
    private String code;
    @NotBlank private String name;
    private String model;
    private String type;
    private String category;
    private String spec;
    private String unit;
    private String billingUnit;
    private String brand;         // 新增：品牌
    private String customerPartNo;// 新增：客户料号
    private String remark;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSpec() { return spec; }
    public void setSpec(String spec) { this.spec = spec; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getBillingUnit() { return billingUnit; }
    public void setBillingUnit(String billingUnit) { this.billingUnit = billingUnit; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getCustomerPartNo() { return customerPartNo; }
    public void setCustomerPartNo(String customerPartNo) { this.customerPartNo = customerPartNo; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
  }


}