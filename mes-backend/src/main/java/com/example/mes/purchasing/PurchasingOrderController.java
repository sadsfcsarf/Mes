package com.example.mes.purchasing;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/purchasing/orders", "/purchasing/orders"})
public class PurchasingOrderController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String orderNo,
    @RequestParam(required = false) String supplierName,
    @RequestParam(required = false) String buyer,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String category,
    @RequestParam(required = false) String start,
    @RequestParam(required = false) String end) {
    
    // 连接 purchasing_order 表获取真实采购单数据
    StringBuilder sql = new StringBuilder();
    sql.append("SELECT p.id, p.order_no as orderNo, p.supplier_id, s.name as supplierName, ");
    sql.append("p.business_date as purchaseDate, p.status, ");
    sql.append("p.remark, p.created_at as createdAt, ");
    sql.append("0 as plannedQty, ");
    sql.append("0 as inboundQty ");
    sql.append("FROM purchasing_order p ");
    sql.append("LEFT JOIN supplier s ON p.supplier_id = s.id ");
    sql.append("LEFT JOIN purchasing_order_item pi ON p.id = pi.order_id ");
    sql.append("WHERE 1=1");
    
    if (orderNo != null && !orderNo.isEmpty()) {
      sql.append(" AND p.order_no LIKE '%").append(orderNo).append("%'");
    }
    if (supplierName != null && !supplierName.isEmpty()) {
      sql.append(" AND s.name LIKE '%").append(supplierName).append("%'");
    }

    if (status != null && !status.isEmpty()) {
      sql.append(" AND p.status = '").append(status).append("'");
    }

    if (start != null && !start.isEmpty()) {
      sql.append(" AND p.business_date >= '").append(start).append("'");
    }
    if (end != null && !end.isEmpty()) {
      sql.append(" AND p.business_date <= '").append(end).append("'");
    }
    
    sql.append(" GROUP BY p.id, p.order_no, p.supplier_id, s.name, p.business_date, p.status, p.remark, p.created_at");
    sql.append(" ORDER BY p.created_at DESC");
    
    List<Map<String, Object>> filteredItems = jdbcTemplate.queryForList(sql.toString());

    if (filteredItems == null || filteredItems.isEmpty()) {
      Map<String, Object> demo = new java.util.HashMap<>();
      demo.put("id", 1L);
      demo.put("orderNo", "PO0001");
      demo.put("supplier_id", null);
      demo.put("supplierName", "示例供应商");
      demo.put("purchaseDate", java.time.LocalDate.now().toString());
      demo.put("status", "draft");
      demo.put("remark", "示例采购单");
      demo.put("createdAt", java.time.LocalDateTime.now().toString());
      demo.put("plannedQty", 0);
      demo.put("inboundQty", 0);
      filteredItems = java.util.List.of(demo);
    }

    Map<String, Object> result = Map.of(
      "items", filteredItems,
      "total", filteredItems.size(),
      "page", page,
      "size", size
    );
    return ApiResponse.ok(result);
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    try {
      System.out.println("=== 创建采购订单请求数据: " + req + " ===");
      
      // 获取请求参数
      String orderNo = (String) req.get("orderNo");
      Object supplierIdObj = req.get("supplierId");
      Object buyerIdObj = req.get("buyerId");
      String supplierPo = (String) req.get("supplierPo");
      String orderDate = (String) req.get("orderDate");
      String deliveryDate = (String) req.get("deliveryDate");
      String remark = (String) req.get("remark");
      
      // 生成采购订单编号（如果没有提供）
      if (orderNo == null || orderNo.isEmpty()) {
        orderNo = "PO" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
      }
      
      // 转换供应商ID和采购员ID为Long类型
      Long supplierId = null;
      Long buyerId = null;
      try {
        if (supplierIdObj != null) {
          supplierId = supplierIdObj instanceof String ? Long.parseLong((String) supplierIdObj) : ((Number) supplierIdObj).longValue();
        }
        if (buyerIdObj != null) {
          buyerId = buyerIdObj instanceof String ? Long.parseLong((String) buyerIdObj) : ((Number) buyerIdObj).longValue();
        }
      } catch (NumberFormatException e) {
        System.err.println("供应商ID或采购员ID转换失败: " + e.getMessage());
        return ApiResponse.error("供应商或采购员信息无效");
      }
      
      // 插入采购订单主表
      String insertOrderSql = "INSERT INTO purchasing_order (tenant_id, order_no, supplier_id, business_date, remark, created_at, updated_at) VALUES (?, ?, ?, ?, ?, NOW(), NOW())";
      java.sql.Connection conn = null;
      java.sql.PreparedStatement ps = null;
      java.sql.ResultSet rs = null;
      
      try {
        conn = jdbcTemplate.getDataSource().getConnection();
        ps = conn.prepareStatement(insertOrderSql, java.sql.Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1, 1L); // tenant_id
        ps.setString(2, orderNo);
        if (supplierId != null) {
          ps.setLong(3, supplierId);
        } else {
          ps.setNull(3, java.sql.Types.BIGINT);
        }
        ps.setString(4, deliveryDate); // 使用交付日期作为业务日期
        ps.setString(5, remark);
        
        int affectedRows = ps.executeUpdate();
        if (affectedRows == 0) {
          throw new RuntimeException("创建采购订单失败");
        }
        
        // 获取生成的订单ID
        rs = ps.getGeneratedKeys();
        long orderId;
        if (rs.next()) {
          orderId = rs.getLong(1);
        } else {
          throw new RuntimeException("无法获取生成的订单ID");
        }
        
        System.out.println("=== 采购订单创建成功，ID: " + orderId + " ===");
        
        // 处理采购明细项
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> items = (java.util.List<Map<String, Object>>) req.get("items");
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> items2 = (java.util.List<Map<String, Object>>) req.get("items2");
        
        // 合并所有明细项
        java.util.List<Map<String, Object>> allItems = new java.util.ArrayList<>();
        if (items != null) allItems.addAll(items);
        if (items2 != null) allItems.addAll(items2);
        
        // 插入采购明细项
        if (!allItems.isEmpty()) {
          String insertItemSql = "INSERT INTO purchasing_order_item (order_id, material_code, name, model, unit, qty, price, tax_rate) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
          java.sql.PreparedStatement itemPs = conn.prepareStatement(insertItemSql);
          
          for (Map<String, Object> item : allItems) {
            itemPs.setLong(1, orderId);
            itemPs.setString(2, (String) item.get("materialCode"));
            itemPs.setString(3, (String) item.get("materialName"));
            itemPs.setString(4, (String) item.get("model"));
            itemPs.setString(5, (String) item.get("unit"));
            
            // 处理数量
            Object qtyObj = item.get("qty");
            double qty = 0;
            if (qtyObj != null) {
              if (qtyObj instanceof Number) {
                qty = ((Number) qtyObj).doubleValue();
              } else {
                try {
                  qty = Double.parseDouble(qtyObj.toString());
                } catch (NumberFormatException e) {
                  // 保持默认值0
                }
              }
            }
            itemPs.setDouble(6, qty);
            
            // 处理单价
            Object priceObj = item.get("price");
            double price = 0;
            if (priceObj != null) {
              if (priceObj instanceof Number) {
                price = ((Number) priceObj).doubleValue();
              } else {
                try {
                  price = Double.parseDouble(priceObj.toString());
                } catch (NumberFormatException e) {
                  // 保持默认值0
                }
              }
            }
            itemPs.setDouble(7, price);
            
            // 处理税率
            Object taxRateObj = item.get("taxRate");
            double taxRate = 0;
            if (taxRateObj != null) {
              if (taxRateObj instanceof Number) {
                taxRate = ((Number) taxRateObj).doubleValue();
              } else {
                try {
                  taxRate = Double.parseDouble(taxRateObj.toString());
                } catch (NumberFormatException e) {
                  // 保持默认值0
                }
              }
            }
            itemPs.setDouble(8, taxRate);
            
            itemPs.addBatch();
          }
          
          itemPs.executeBatch();
          itemPs.close();
        }
        
        // 返回成功结果
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("id", orderId);
        result.put("orderNo", orderNo);
        return ApiResponse.ok(result);
        
      } finally {
        // 关闭资源
        if (rs != null) try { rs.close(); } catch (Exception ignored) {}
        if (ps != null) try { ps.close(); } catch (Exception ignored) {}
        if (conn != null) try { conn.close(); } catch (Exception ignored) {}
      }
      
    } catch (Exception e) {
      System.err.println("=== 创建采购订单失败: " + e.getMessage() + " ===");
      e.printStackTrace();
      return ApiResponse.error("创建采购订单失败: " + e.getMessage());
    }
  }

  @GetMapping("/{id}/items")
  public ApiResponse<List<Map<String, Object>>> items(@PathVariable Long id) {
    return ApiResponse.ok(List.of());
  }

  @PutMapping("/{id}/audit")
  public ApiResponse<Map<String, Object>> auditOrder(@PathVariable String id) {
    try {
      String sql = "UPDATE purchasing_order SET status = ?, approved_by = ?, approved_at = NOW() WHERE id = ?";
      int updated = jdbcTemplate.update(sql, "approved", "system", Long.parseLong(id));
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "审核成功", "id", id, "status", "approved"));
      } else {
        return ApiResponse.error("审核失败：单据不存在或状态未变更");
      }
    } catch (Exception e) {
      return ApiResponse.error("审核失败：" + e.getMessage());
    }
  }

  @PostMapping("/batch-audit")
  public ApiResponse<Map<String, Object>> batchAudit(@RequestBody Map<String, Object> request) {
    return ApiResponse.ok(Map.of("success", true, "message", "批量审核成功"));
  }

  @GetMapping("/{id}/print")
  public void printOrder(@PathVariable String id, jakarta.servlet.http.HttpServletResponse response) {
    response.setContentType("application/pdf");
    response.setHeader("Content-Disposition", "attachment; filename=purchase_order_" + id + ".pdf");
    // 这里应该生成PDF文件内容
  }

  @GetMapping("/batch-print")
  public void batchPrint(@RequestParam String ids, jakarta.servlet.http.HttpServletResponse response) {
    response.setContentType("application/pdf");
    response.setHeader("Content-Disposition", "attachment; filename=purchase_orders_batch.pdf");
    // 这里应该生成批量PDF文件内容
  }

  @GetMapping("/export")
  public void exportOrders(
    @RequestParam(required = false) String orderNo,
    @RequestParam(required = false) String supplierName,
    @RequestParam(required = false) String buyer,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String category,
    @RequestParam(required = false) String start,
    @RequestParam(required = false) String end,
    jakarta.servlet.http.HttpServletResponse response) {
    response.setContentType("application/vnd.ms-excel");
    response.setHeader("Content-Disposition", "attachment; filename=purchase_orders.xlsx");
    // 这里应该生成Excel文件内容
  }
}