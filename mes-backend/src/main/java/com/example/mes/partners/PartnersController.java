package com.example.mes.partners;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/partners")
public class PartnersController {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @GetMapping
  public ApiResponse<Map<String, Object>> getPartners(
    @RequestParam(defaultValue = "supplier") String type,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String code,
    @RequestParam(required = false) String name,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String level) {
    
    try {
      System.out.println("=== 开始查询往来单位真实数据，类型: " + type + " ===");
      
      // 根据类型确定表名
      String tableName = "supplier".equals(type) ? "supplier" : "customer";
      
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
      if (level != null && !level.isEmpty()) {
        whereClause.append(" AND level = ?");
        params.add(level);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM " + tableName + " " + whereClause.toString();
      System.out.println("=== 执行" + tableName + "总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT id, code, name, contact, phone, email, address, level, status, created_at, updated_at FROM " + 
                      tableName + " " + whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
      List<Object> dataParams = new ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行" + tableName + "分页 SQL: " + dataSql + " ===");
      System.out.println("=== 参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawData = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== " + tableName + "查询结果数量: " + rawData.size() + " ===");
      
      List<Map<String, Object>> items = new ArrayList<>();
      for (Map<String, Object> raw : rawData) {
        Map<String, Object> item = new java.util.HashMap<>();
        item.put("id", raw.get("id"));
        item.put("code", raw.get("code"));
        item.put("name", raw.get("name"));
        item.put("contact", raw.get("contact"));
        item.put("phone", raw.get("phone"));
        item.put("email", raw.get("email"));
        item.put("address", raw.get("address"));
        item.put("level", raw.get("level"));
        item.put("levelText", getLevelText(raw.get("level")));
        item.put("status", raw.get("status") != null ? raw.get("status") : "active");
        item.put("enabled", !"disabled".equals(raw.get("status")));
        item.put("createdAt", raw.get("created_at"));
        item.put("updatedAt", raw.get("updated_at"));
        items.add(item);
      }
      
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", items);
      result.put("total", total);
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== " + tableName + "查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + items.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("查询往来单位失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("查询往来单位失败: " + e.getMessage());
    }
  }
  
  private String getLevelText(Object level) {
    if (level == null) return "未分级";
    String levelStr = level.toString();
    switch (levelStr) {
      case "A": return "A级";
      case "B": return "B级";
      case "C": return "C级";
      default: return levelStr;
    }
  }

  @PutMapping("/{id}/enable")
  public ApiResponse<Map<String, Object>> enablePartner(@PathVariable String id, @RequestParam(defaultValue = "supplier") String type) {
    try {
      String tableName = "supplier".equals(type) ? "supplier" : "customer";
      String sql = "UPDATE " + tableName + " SET status = 'active', updated_at = NOW() WHERE id = ?";
      int updated = jdbcTemplate.update(sql, id);
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "启用成功"));
      } else {
        return ApiResponse.error("记录不存在或启用失败");
      }
    } catch (Exception e) {
      System.err.println("启用往来单位失败: " + e.getMessage());
      return ApiResponse.error("启用失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}/disable")
  public ApiResponse<Map<String, Object>> disablePartner(@PathVariable String id, @RequestParam(defaultValue = "supplier") String type) {
    try {
      String tableName = "supplier".equals(type) ? "supplier" : "customer";
      String sql = "UPDATE " + tableName + " SET status = 'disabled', updated_at = NOW() WHERE id = ?";
      int updated = jdbcTemplate.update(sql, id);
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "停用成功"));
      } else {
        return ApiResponse.error("记录不存在或停用失败");
      }
    } catch (Exception e) {
      System.err.println("停用往来单位失败: " + e.getMessage());
      return ApiResponse.error("停用失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> createPartner(@RequestBody Map<String, Object> req, @RequestParam(defaultValue = "supplier") String type) {
    try {
      String tableName = "supplier".equals(type) ? "supplier" : "customer";
      String sql = "INSERT INTO " + tableName + " (code, name, contact, phone, email, address, level, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
      
      jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("contact"),
        req.get("phone"),
        req.get("email"),
        req.get("address"),
        req.getOrDefault("level", "C"),
        req.getOrDefault("status", "active")
      );
      
      return ApiResponse.ok(Map.of("success", true, "message", "创建成功"));
    } catch (Exception e) {
      System.err.println("创建往来单位失败: " + e.getMessage());
      return ApiResponse.error("创建失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> updatePartner(@PathVariable String id, @RequestBody Map<String, Object> req, @RequestParam(defaultValue = "supplier") String type) {
    try {
      String tableName = "supplier".equals(type) ? "supplier" : "customer";
      String sql = "UPDATE " + tableName + " SET code = ?, name = ?, contact = ?, phone = ?, email = ?, address = ?, level = ?, status = ?, updated_at = NOW() WHERE id = ?";
      
      int updated = jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("contact"),
        req.get("phone"),
        req.get("email"),
        req.get("address"),
        req.getOrDefault("level", "C"),
        req.getOrDefault("status", "active"),
        id
      );
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "更新成功"));
      } else {
        return ApiResponse.error("记录不存在或更新失败");
      }
    } catch (Exception e) {
      System.err.println("更新往来单位失败: " + e.getMessage());
      return ApiResponse.error("更新失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> deletePartner(@PathVariable String id, @RequestParam(defaultValue = "supplier") String type) {
    try {
      String tableName = "supplier".equals(type) ? "supplier" : "customer";
      String sql = "DELETE FROM " + tableName + " WHERE id = ?";
      int deleted = jdbcTemplate.update(sql, id);
      
      if (deleted > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "删除成功"));
      } else {
        return ApiResponse.error("记录不存在或删除失败");
      }
    } catch (Exception e) {
      System.err.println("删除往来单位失败: " + e.getMessage());
      return ApiResponse.error("删除失败: " + e.getMessage());
    }
  }

  @GetMapping("/export")
  public void exportPartners(
    @RequestParam(defaultValue = "supplier") String type,
    @RequestParam(required = false) String code,
    @RequestParam(required = false) String name,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String level,
    jakarta.servlet.http.HttpServletResponse response) {
    response.setContentType("application/vnd.ms-excel");
    response.setHeader("Content-Disposition", "attachment; filename=" + type + "_partners.xlsx");
    // 这里应该生成Excel文件内容
  }
}