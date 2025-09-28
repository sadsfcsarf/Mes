package com.example.mes.dashboard;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

  @Autowired
  private JdbcTemplate jdbc;

  @GetMapping("/overview")
  public ApiResponse<Map<String, Object>> overview() {
    Map<String, Object> data = new HashMap<>();

    // 用户要求：显示员工人数、客户数量、产品数、质检数量
    int employeeCount = queryInt("select count(*) from employee");
    int customerCount = queryInt("select count(*) from customer");
    int productCount = queryInt("select count(*) from product");
    int inspectionCount = queryInt("select count(*) from quality_inspection");

    List<Map<String, Object>> kpis = new ArrayList<>();
    kpis.add(Map.of("title", "员工人数", "value", employeeCount));
    kpis.add(Map.of("title", "客户数量", "value", customerCount));
    kpis.add(Map.of("title", "产品数", "value", productCount));
    kpis.add(Map.of("title", "质检记录", "value", inspectionCount));
    data.put("kpis", kpis);

    List<Map<String, Object>> todos = new ArrayList<>();
    todos.add(Map.of("title", "采购管理", "items", List.of(
      Map.of("name", "采购单待审核", "count", queryInt("select count(*) from purchasing_order where status='draft'"), "link", "/purchasing/orders"),
      Map.of("name", "到货待入库", "count", queryInt("select count(*) from inventory_inbound"), "link", "/inventory/inbound")
    )));
    todos.add(Map.of("title", "库存管理", "items", List.of(
      Map.of("name", "库存低于安全量", "count", queryInt("select count(*) from inventory_stock where qty < safe_qty"), "link", "/inventory/query")
    )));
    data.put("todos", todos);

    data.put("shortcuts", List.of(
      Map.of("title", "采购单", "icon", "el-icon-shopping-cart-full", "to", "/purchasing/orders"),
      Map.of("title", "库存查询", "icon", "el-icon-box", "to", "/inventory/query"),
      Map.of("title", "销售单", "icon", "el-icon-sell", "to", "/sales/orders")
    ));

    return ApiResponse.ok(data);
  }

  private int queryInt(String sql) {
    Integer v = jdbc.queryForObject(sql, Integer.class);
    return v == null ? 0 : v;
  }
}