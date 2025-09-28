package com.example.mes.basic;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/basic/processes")
public class ProcessController {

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
      System.out.println("=== 开始查询工序真实数据 ===");
      
      // 先检查数据库中的总体情况
      try {
        String totalCountSql = "SELECT COUNT(*) FROM process";
        Integer allCount = jdbcTemplate.queryForObject(totalCountSql, Integer.class);
        System.out.println("=== 数据库中工序总数（所有租户）: " + allCount + " ===");
        
        String tenantCountSql = "SELECT tenant_id, COUNT(*) as count FROM process GROUP BY tenant_id";
        List<Map<String, Object>> tenantCounts = jdbcTemplate.queryForList(tenantCountSql);
        System.out.println("=== 各租户工序数量分布: " + tenantCounts + " ===");
      } catch (Exception e) {
        System.out.println("=== 查询数据库统计信息失败: " + e.getMessage() + " ===");
      }
      
      // 构建查询条件 - 显示所有租户的工序数据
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
      if (status != null && !status.trim().isEmpty()) {
        whereClause.append(" AND enabled = ?");
        params.add("enabled".equals(status) ? 1 : 0);
      }
      
      // 先查询总数
      String countSql = "SELECT COUNT(*) FROM process " + whereClause.toString();
      System.out.println("=== 执行工序总数 SQL: " + countSql + " ===");
      System.out.println("=== 总数查询参数: " + params + " ===");
      
      Integer total = jdbcTemplate.queryForObject(countSql, params.toArray(), Integer.class);
      if (total == null) total = 0;
      
      System.out.println("=== 查询到的总数: " + total + " ===");
      
      // 计算分页参数
      int offset = (page - 1) * size;
      
      // 查询分页数据
      String dataSql = "SELECT id, tenant_id, code, name, defects, enabled, status, operator, remark, created_at, updated_at FROM process " 
                     + whereClause.toString() + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
      
      List<Object> dataParams = new ArrayList<>(params);
      dataParams.add(size);
      dataParams.add(offset);
      
      System.out.println("=== 执行工序分页 SQL: " + dataSql + " ===");
      System.out.println("=== 分页查询参数: " + dataParams + " ===");
      
      List<Map<String, Object>> rawProcesses = jdbcTemplate.queryForList(dataSql, dataParams.toArray());
      System.out.println("=== 工序查询结果数量: " + rawProcesses.size() + " ===");
      
      // 转换字段名为驼峰格式
      List<Map<String, Object>> processes = new ArrayList<>();
      for (Map<String, Object> raw : rawProcesses) {
        Map<String, Object> item = new java.util.HashMap<>();
        item.put("id", raw.get("id"));
        item.put("code", raw.get("code"));
        item.put("name", raw.get("name"));
        item.put("defects", raw.get("defects"));
        item.put("enabled", Boolean.TRUE.equals(raw.get("enabled")));
        item.put("status", raw.get("status"));
        item.put("operator", raw.get("operator"));
        item.put("remark", raw.get("remark"));
        item.put("createdAt", raw.get("created_at"));
        item.put("updatedAt", raw.get("updated_at"));
        processes.add(item);
      }
      
      // 返回符合前端期望的分页格式
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", processes);
      result.put("total", total); // 使用实际的总数
      result.put("page", page);
      result.put("size", size);
      
      System.out.println("=== 工序查询结果 - 总数: " + total + ", 当前页: " + page + ", 页大小: " + size + ", 返回条数: " + processes.size() + " ===");
      return ApiResponse.ok(result);
      
    } catch (Exception e) {
      System.err.println("=== 工序查询异常: " + e.getMessage() + " ===");
      e.printStackTrace();
      
      // 返回空结果，不使用模拟数据
      Map<String, Object> result = new java.util.HashMap<>();
      result.put("items", new ArrayList<>());
      result.put("total", 0);
      result.put("page", page);
      result.put("size", size);
      
      return ApiResponse.error("查询工序数据失败: " + e.getMessage());
    }
  }

  @PostMapping
  public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
    try {
      // 插入 process 表
      String sql = "INSERT INTO process (code, name, defects, enabled, status, operator, remark, tenant_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";
      
      jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("defects"),
        req.getOrDefault("enabled", true),
        Boolean.TRUE.equals(req.getOrDefault("enabled", true)) ? "enabled" : "disabled",
        "系统管理员",
        req.get("remark"),
        1L  // 默认租户ID
      );
      
      return ApiResponse.ok(Map.of("success", true, "message", "工序创建成功"));
    } catch (Exception e) {
      System.err.println("创建工序失败: " + e.getMessage());
      return ApiResponse.error("创建工序失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}")
  public ApiResponse<Map<String, Object>> update(@PathVariable("id") Long id, @RequestBody Map<String, Object> req) {
    try {
      String sql = "UPDATE process SET code = ?, name = ?, defects = ?, enabled = ?, status = ?, operator = ?, remark = ?, updated_at = NOW() WHERE id = ?";
      
      Object enabledObj = req.get("enabled");
      boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
      int updated = jdbcTemplate.update(sql,
        req.get("code"),
        req.get("name"),
        req.get("defects"),
        enabled,
        enabled ? "enabled" : "disabled",
        "系统管理员",
        req.get("remark"),
        id
      );
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "工序更新成功"));
      } else {
        return ApiResponse.error("工序不存在或更新失败，ID: " + id);
      }
    } catch (Exception e) {
      System.err.println("更新工序失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("更新工序失败: " + e.getMessage());
    }
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Map<String, Object>> delete(@PathVariable("id") Long id) {
    try {
      // 检查是否有关联的生产工艺路线（通过工序序列检查）
      String checkRoutingSql = "SELECT COUNT(*) FROM production_routing WHERE process_sequence LIKE ?";
      String processPattern = "%工序" + id + "%";
      Integer routingCount = jdbcTemplate.queryForObject(checkRoutingSql, Integer.class, processPattern);
      
      // 检查是否有关联的工序管理记录
      Integer processMgmtCount = 0;
      try {
        String checkProcessMgmtSql = "SELECT COUNT(*) FROM process_management WHERE process_definition_id = ?";
        processMgmtCount = jdbcTemplate.queryForObject(checkProcessMgmtSql, Integer.class, id);
      } catch (Exception e) {
        // 如果process_management表不存在或字段不匹配，忽略此检查
        System.out.println("工序管理表检查跳过: " + e.getMessage());
      }
      
      if (routingCount > 0 || processMgmtCount > 0) {
        return ApiResponse.error("无法删除该工序，存在关联的生产工艺路线或工序管理记录。请先处理相关数据。");
      }
      
      String sql = "DELETE FROM process WHERE id = ?";
      int deleted = jdbcTemplate.update(sql, id);
      
      if (deleted > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "工序删除成功"));
      } else {
        return ApiResponse.error("工序不存在或删除失败，ID: " + id);
      }
    } catch (Exception e) {
      System.err.println("删除工序失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("删除工序失败: " + e.getMessage());
    }
  }

  @PostMapping("/batch-delete")
  public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> req) {
    try {
      @SuppressWarnings("unchecked")
      List<Object> idsObj = (List<Object>) req.get("ids");
      if (idsObj == null || idsObj.isEmpty()) {
        return ApiResponse.error("请选择要删除的工序");
      }
      
      // 将ID转换为Long类型，支持String和Number类型的输入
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
      
      // 检查每个工序是否有关联记录
      List<Long> cannotDeleteIds = new ArrayList<>();
      for (Long id : ids) {
        try {
          // 检查是否有关联的生产工艺路线（通过工序序列检查）
          String checkRoutingSql = "SELECT COUNT(*) FROM production_routing WHERE process_sequence LIKE ?";
          String processPattern = "%工序" + id + "%";
          Integer routingCount = jdbcTemplate.queryForObject(checkRoutingSql, Integer.class, processPattern);
          
          // 检查是否有关联的工序管理记录
          String checkProcessMgmtSql = "SELECT COUNT(*) FROM process_management WHERE process_definition_id = ?";
          Integer processMgmtCount = 0;
          try {
            processMgmtCount = jdbcTemplate.queryForObject(checkProcessMgmtSql, Integer.class, id);
          } catch (Exception e) {
            // 如果process_management表不存在或字段不匹配，忽略此检查
            System.out.println("工序管理表检查跳过: " + e.getMessage());
          }
          
          if (routingCount > 0 || processMgmtCount > 0) {
            cannotDeleteIds.add(id);
          }
        } catch (Exception e) {
          System.err.println("检查工序关联记录时出错: " + e.getMessage());
          // 出现错误时为安全起见，不允许删除
          cannotDeleteIds.add(id);
        }
      }
      
      if (!cannotDeleteIds.isEmpty()) {
        return ApiResponse.error("无法删除ID为 " + cannotDeleteIds + " 的工序，存在关联的生产工艺路线或工序管理记录。请先处理相关数据。");
      }
      
      String sql = "DELETE FROM process WHERE id IN (" + String.join(",", ids.stream().map(String::valueOf).toArray(String[]::new)) + ")";
      int deleted = jdbcTemplate.update(sql);
      
      return ApiResponse.ok(Map.of("success", true, "message", "批量删除成功，删除了" + deleted + "条记录"));
    } catch (Exception e) {
      System.err.println("批量删除工序失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("批量删除工序失败: " + e.getMessage());
    }
  }

  @PutMapping("/{id}/enabled")
  public ApiResponse<Map<String, Object>> updateEnabled(@PathVariable("id") Long id, @RequestBody Map<String, Object> req) {
    try {
      Object enabledObj = req.get("enabled");
      boolean enabled = enabledObj != null && (Boolean.TRUE.equals(enabledObj) || "true".equals(String.valueOf(enabledObj)));
      String status = enabled ? "enabled" : "disabled";
      
      System.out.println("=== 更新工序状态: ID=" + id + ", enabled=" + enabled + ", status=" + status + " ===");
      
      String sql = "UPDATE process SET enabled = ?, status = ?, updated_at = NOW() WHERE id = ?";
      int updated = jdbcTemplate.update(sql, enabled, status, id);
      
      System.out.println("=== 状态更新影响行数: " + updated + " ===");
      
      if (updated > 0) {
        return ApiResponse.ok(Map.of("success", true, "message", "状态更新成功"));
      } else {
        return ApiResponse.error("未找到要更新的工序记录");
      }
    } catch (Exception e) {
      System.err.println("更新工序状态失败: " + e.getMessage());
      e.printStackTrace();
      return ApiResponse.error("状态更新失败: " + e.getMessage());
    }
  }
}