package com.example.mes.notifications;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationsController {

  @Autowired
  private JdbcTemplate jdbc;

  @GetMapping
  public ApiResponse<List<Map<String, Object>>> list() {
    String sql = "select id, time, level, msg, `read`, link from notification order by time desc limit 100";
    List<Map<String, Object>> list = jdbc.query(sql, (rs, i) -> {
      java.sql.Timestamp ts = rs.getTimestamp("time");
      String timeStr = ts == null ? null : ts.toString();
      java.util.Map<String, Object> m = new java.util.HashMap<>();
      m.put("id", rs.getLong("id"));
      if (timeStr != null) m.put("time", timeStr);
      String level = rs.getString("level");
      if (level != null) m.put("level", level);
      String msg = rs.getString("msg");
      if (msg != null) m.put("msg", msg);
      m.put("read", rs.getBoolean("read"));
      String link = rs.getString("link");
      if (link != null) m.put("link", link);
      return m;
    });
    return ApiResponse.ok(list);
  }

  @PatchMapping("/{id}/read")
  public ApiResponse<Map<String, Object>> markRead(@PathVariable Long id) {
    int updated = jdbc.update("update notification set `read`=1 where id=?", id);
    return ApiResponse.ok(Map.of("ok", updated > 0));
  }
}