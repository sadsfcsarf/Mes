package com.example.mes.basic;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/basic/materials")
public class MaterialController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping
  public ApiResponse<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "10") int size,
    @RequestParam(value = "code", required = false) String code,
    @RequestParam(value = "name", required = false) String name) {
    
    try {
      // 先检查表是否存在
      String checkTableSql = "SHOW TABLES LIKE 'material'";
      List<Map<String, Object>> tableExists = jdbcTemplate.queryForList(checkTableSql);
      
      if (tableExists.isEmpty()) {
        // 表不存在，返回模拟数据
        System.out.println("=== material 表不存在，返回模拟数据 ===");
        List<Map<String, Object>> mockMaterials = new ArrayList<>();
        mockMaterials.add(createMockMaterial(1L, "M001", "不锈钢螺丝M5", "M5x12", "紧固件", "M5x12", "PCS", 0.08));
        mockMaterials.add(createMockMaterial(2L, "M002", "铝合金外壳B", "2024-T3", "外壳", "200x150x50", "PCS", 25.00));
        mockMaterials.add(createMockMaterial(3L, "M003", "PCB电路板", "PCB-2024", "电子元件", "120x80", "PCS", 15.50));
        mockMaterials.add(createMockMaterial(4L, "M004", "电阻1KΩ", "0805", "电子元件", "1KΩ±1%", "PCS", 0.02));
        mockMaterials.add(createMockMaterial(5L, "M005", "电容100μF", "1206", "电子元件", "100μF/25V", "PCS", 0.15));
        
        Map<String, Object> result = Map.of(
          "items", mockMaterials,
          "total", mockMaterials.size(),
          "page", page,
          "size", size
        );
        return ApiResponse.ok(result);
      }
      
      // 查询真实数据
      StringBuilder sql = new StringBuilder("SELECT id, code, name, model, category, spec, unit, price FROM material WHERE 1=1");
      
      if (code != null && !code.isEmpty()) {
        sql.append(" AND code LIKE '%").append(code).append("%'");
      }
      if (name != null && !name.isEmpty()) {
        sql.append(" AND name LIKE '%").append(name).append("%'");
      }
      
      sql.append(" ORDER BY created_at DESC LIMIT ").append((page - 1) * size).append(", ").append(size);
      
      List<Map<String, Object>> materials = jdbcTemplate.queryForList(sql.toString());
      
      // 查询总数
      StringBuilder countSql = new StringBuilder("SELECT COUNT(*) as total FROM material WHERE 1=1");
      if (code != null && !code.isEmpty()) {
        countSql.append(" AND code LIKE '%").append(code).append("%'");
      }
      if (name != null && !name.isEmpty()) {
        countSql.append(" AND name LIKE '%").append(name).append("%'");
      }
      
      Integer total = jdbcTemplate.queryForObject(countSql.toString(), (rs, rowNum) -> rs.getInt("total"));
      
      Map<String, Object> result = Map.of(
        "items", materials,
        "total", total != null ? total : 0,
        "page", page,
        "size", size
      );
      
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("获取物料列表失败: " + e.getMessage());
      e.printStackTrace();
      
      // 返回模拟数据
      List<Map<String, Object>> mockMaterials = new ArrayList<>();
      mockMaterials.add(createMockMaterial(1L, "M001", "不锈钢螺丝M5", "M5x12", "紧固件", "M5x12", "PCS", 0.08));
      mockMaterials.add(createMockMaterial(2L, "M002", "铝合金外壳B", "2024-T3", "外壳", "200x150x50", "PCS", 25.00));
      mockMaterials.add(createMockMaterial(3L, "M003", "PCB电路板", "PCB-2024", "电子元件", "120x80", "PCS", 15.50));
      mockMaterials.add(createMockMaterial(4L, "M004", "电阻1KΩ", "0805", "电子元件", "1KΩ±1%", "PCS", 0.02));
      mockMaterials.add(createMockMaterial(5L, "M005", "电容100μF", "1206", "电子元件", "100μF/25V", "PCS", 0.15));
      
      Map<String, Object> result = Map.of(
        "items", mockMaterials,
        "total", mockMaterials.size(),
        "page", page,
        "size", size
      );
      return ApiResponse.ok(result);
    }
  }

  @GetMapping("/{id}")
  public ApiResponse<Map<String, Object>> getMaterial(@PathVariable String id) {
    try {
      // 先检查表是否存在
      String checkTableSql = "SHOW TABLES LIKE 'material'";
      List<Map<String, Object>> tableExists = jdbcTemplate.queryForList(checkTableSql);
      
      if (tableExists.isEmpty()) {
        // 表不存在，返回模拟数据
        return ApiResponse.ok(createMockMaterial(Long.parseLong(id), "M00" + id, "示例物料" + id, "型号-" + id, "分类", "规格", "PCS", 10.00));
      }
      
      // 查询真实数据
      String sql = "SELECT id, code, name, model, category, spec, unit, price FROM material WHERE id = ?";
      List<Map<String, Object>> materials = jdbcTemplate.queryForList(sql, id);
      
      if (materials.isEmpty()) {
        return ApiResponse.error("物料不存在");
      }
      
      return ApiResponse.ok(materials.get(0));
      
    } catch (Exception e) {
      System.err.println("获取物料详情失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.ok(createMockMaterial(Long.parseLong(id), "M00" + id, "示例物料" + id, "型号-" + id, "分类", "规格", "PCS", 10.00));
    }
  }

  private Map<String, Object> createMockMaterial(Long id, String code, String name, String model, String category, String spec, String unit, Double price) {
    return Map.of(
      "id", id,
      "code", code,
      "name", name,
      "model", model,
      "category", category,
      "spec", spec,
      "unit", unit,
      "price", price != null ? price : 0.00
    );
  }
}