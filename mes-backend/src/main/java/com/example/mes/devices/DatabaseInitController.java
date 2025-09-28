package com.example.mes.devices;

import com.example.mes.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/database")
public class DatabaseInitController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/check")
    public ApiResponse<Map<String, Object>> checkDatabase() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            System.out.println("=== 开始数据库检查 ===");
            
            // 1. 测试数据库连接
            String testSql = "SELECT 1";
            Integer testResult = jdbcTemplate.queryForObject(testSql, Integer.class);
            result.put("connection", testResult == 1 ? "成功" : "失败");
            System.out.println("数据库连接: " + (testResult == 1 ? "成功" : "失败"));
            
            // 2. 检查当前数据库名
            String dbNameSql = "SELECT DATABASE()";
            String dbName = jdbcTemplate.queryForObject(dbNameSql, String.class);
            result.put("database", dbName);
            System.out.println("当前数据库: " + dbName);
            
            // 3. 检查表是否存在
            Map<String, Boolean> tables = new HashMap<>();
            String[] tableNames = {"equipment", "material_tool"};
            
            for (String tableName : tableNames) {
                String checkTableSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?";
                Integer tableExists = jdbcTemplate.queryForObject(checkTableSql, Integer.class, tableName);
                tables.put(tableName, tableExists > 0);
                System.out.println("表 " + tableName + ": " + (tableExists > 0 ? "存在" : "不存在"));
            }
            result.put("tables", tables);
            
            // 4. 检查表中的数据量
            Map<String, Integer> dataCounts = new HashMap<>();
            for (String tableName : tableNames) {
                if (tables.get(tableName)) {
                    try {
                        String countSql = "SELECT COUNT(*) FROM " + tableName + " WHERE tenant_id = 1";
                        Integer count = jdbcTemplate.queryForObject(countSql, Integer.class);
                        dataCounts.put(tableName, count);
                        System.out.println("表 " + tableName + " 数据量: " + count);
                    } catch (Exception e) {
                        dataCounts.put(tableName, -1);
                        System.err.println("查询表 " + tableName + " 数据量失败: " + e.getMessage());
                    }
                }
            }
            result.put("dataCounts", dataCounts);
            
            // 5. 检查表结构
            Map<String, List<String>> tableStructures = new HashMap<>();
            for (String tableName : tableNames) {
                if (tables.get(tableName)) {
                    try {
                        String structureSql = "SELECT COLUMN_NAME FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? ORDER BY ORDINAL_POSITION";
                        List<String> columns = jdbcTemplate.queryForList(structureSql, String.class, tableName);
                        tableStructures.put(tableName, columns);
                        System.out.println("表 " + tableName + " 字段: " + columns);
                    } catch (Exception e) {
                        System.err.println("查询表 " + tableName + " 结构失败: " + e.getMessage());
                    }
                }
            }
            result.put("tableStructures", tableStructures);
            
            // 6. 测试实际查询工具数据
            if (tables.get("material_tool")) {
                try {
                    String testToolSql = "SELECT id, code, name, status FROM material_tool WHERE tenant_id = 1 LIMIT 3";
                    List<Map<String, Object>> sampleTools = jdbcTemplate.queryForList(testToolSql);
                    result.put("sampleTools", sampleTools);
                    System.out.println("工具表样本数据: " + sampleTools);
                } catch (Exception e) {
                    result.put("sampleToolsError", e.getMessage());
                    System.err.println("查询工具样本数据失败: " + e.getMessage());
                }
            }
            
            // 7. 测试实际查询设备数据
            if (tables.get("equipment")) {
                try {
                    String testEquipmentSql = "SELECT id, code, name, status FROM equipment WHERE tenant_id = 1 LIMIT 3";
                    List<Map<String, Object>> sampleEquipment = jdbcTemplate.queryForList(testEquipmentSql);
                    result.put("sampleEquipment", sampleEquipment);
                    System.out.println("设备表样本数据: " + sampleEquipment);
                } catch (Exception e) {
                    result.put("sampleEquipmentError", e.getMessage());
                    System.err.println("查询设备样本数据失败: " + e.getMessage());
                }
            }
            
            result.put("status", "检查完成");
            System.out.println("=== 数据库检查完成 ===");
            
            return ApiResponse.ok(result);
            
        } catch (Exception e) {
            System.err.println("数据库检查失败: " + e.getMessage());
            e.printStackTrace();
            result.put("error", e.getMessage());
            result.put("status", "检查失败");
            return ApiResponse.error("数据库检查失败: " + e.getMessage());
        }
    }

    @PostMapping("/init")
    public ApiResponse<String> initDatabase() {
        try {
            System.out.println("=== 开始初始化数据库 ===");
            
            // 创建设备表
            String createEquipmentTable = """
                CREATE TABLE IF NOT EXISTS equipment (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    tenant_id BIGINT NOT NULL DEFAULT 1,
                    code VARCHAR(50) NOT NULL COMMENT '设备编码',
                    name VARCHAR(100) NOT NULL COMMENT '设备名称',
                    model VARCHAR(100) COMMENT '设备型号',
                    brand VARCHAR(100) COMMENT '品牌',
                    category VARCHAR(50) COMMENT '设备分类',
                    location VARCHAR(100) COMMENT '设备位置',
                    purchase_date DATE COMMENT '采购日期',
                    warranty_date DATE COMMENT '保修到期日',
                    maintenance_cycle INT DEFAULT 30 COMMENT '保养周期(天)',
                    last_maintenance DATE COMMENT '上次保养日期',
                    next_maintenance DATE COMMENT '下次保养日期',
                    status VARCHAR(20) DEFAULT 'normal' COMMENT '状态',
                    operator VARCHAR(50) COMMENT '操作员',
                    remark TEXT COMMENT '备注',
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    INDEX idx_tenant_code (tenant_id, code),
                    INDEX idx_tenant_category (tenant_id, category),
                    INDEX idx_tenant_status (tenant_id, status)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表'
                """;
            
            jdbcTemplate.execute(createEquipmentTable);
            System.out.println("设备表创建成功");
            
            // 创建工具表
            String createToolTable = """
                CREATE TABLE IF NOT EXISTS material_tool (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    tenant_id BIGINT NOT NULL DEFAULT 1,
                    code VARCHAR(50) NOT NULL COMMENT '工具编码',
                    name VARCHAR(100) NOT NULL COMMENT '工具名称',
                    model VARCHAR(100) COMMENT '工具型号',
                    type VARCHAR(50) DEFAULT 'tool' COMMENT '工具类型',
                    category VARCHAR(50) COMMENT '工具分类',
                    spec VARCHAR(100) COMMENT '规格/尺寸',
                    unit VARCHAR(20) COMMENT '单位',
                    billing_unit VARCHAR(20) COMMENT '对账单位',
                    brand VARCHAR(100) COMMENT '品牌',
                    customer_part_no VARCHAR(100) COMMENT '客户料号',
                    remark TEXT COMMENT '备注',
                    status VARCHAR(20) DEFAULT 'active' COMMENT '状态',
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    INDEX idx_tenant_code (tenant_id, code),
                    INDEX idx_tenant_category (tenant_id, category),
                    INDEX idx_tenant_status (tenant_id, status)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工具表'
                """;
            
            jdbcTemplate.execute(createToolTable);
            System.out.println("工具表创建成功");
            
            // 插入测试数据
            insertTestData();
            
            System.out.println("=== 数据库初始化完成 ===");
            return ApiResponse.ok("数据库初始化成功");
            
        } catch (Exception e) {
            System.err.println("数据库初始化失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error("数据库初始化失败: " + e.getMessage());
        }
    }
    
    private void insertTestData() {
        try {
            // 检查是否已有数据
            String checkEquipmentSql = "SELECT COUNT(*) FROM equipment WHERE tenant_id = 1";
            Integer equipmentCount = jdbcTemplate.queryForObject(checkEquipmentSql, Integer.class);
            
            if (equipmentCount == 0) {
                // 插入设备测试数据
                String insertEquipmentSql = """
                    INSERT INTO equipment (tenant_id, code, name, model, brand, category, location, purchase_date, warranty_date, maintenance_cycle, last_maintenance, next_maintenance, status, operator, remark) VALUES
                    (1, 'EQ001', 'CNC加工中心', 'VMC850', '海天精工', '加工设备', '车间A-01', '2023-01-15', '2025-01-15', 30, '2024-08-15', '2024-09-15', 'normal', '操作员张三', '设备运行正常'),
                    (1, 'EQ002', '注塑机', 'HTF160X1', '海天国际', '成型设备', '车间B-02', '2023-02-20', '2025-02-20', 30, '2024-08-20', '2024-09-20', 'normal', '操作员李四', '设备运行正常'),
                    (1, 'EQ003', '激光切割机', 'LF3015GA', '大族激光', '切割设备', '车间C-03', '2023-03-10', '2025-03-10', 30, '2024-08-10', '2024-09-10', 'maintenance', '操作员王五', '正在进行定期保养')
                    """;
                jdbcTemplate.update(insertEquipmentSql);
                System.out.println("设备测试数据插入成功");
            }
            
            String checkToolSql = "SELECT COUNT(*) FROM material_tool WHERE tenant_id = 1";
            Integer toolCount = jdbcTemplate.queryForObject(checkToolSql, Integer.class);
            
            if (toolCount == 0) {
                // 插入工具测试数据
                String insertToolSql = """
                    INSERT INTO material_tool (tenant_id, code, name, model, type, category, spec, unit, billing_unit, brand, customer_part_no, remark, status) VALUES
                    (1, 'TL001', '高强度螺丝', 'M6x20', 'tool', '紧固件', 'M6x20', '个', '个', '标准品牌', 'CP001', '高强度不锈钢螺丝', 'active'),
                    (1, 'TL002', '精密钻头', 'HSS-6.0', 'tool', '切削工具', 'φ6.0mm', '支', '支', '精工品牌', 'CP002', '高速钢钻头', 'active'),
                    (1, 'TL003', '润滑油', 'GL-5-5L', 'tool', '润滑剂', '5L装', '桶', '桶', '美孚', 'CP003', '齿轮润滑油', 'active')
                    """;
                jdbcTemplate.update(insertToolSql);
                System.out.println("工具测试数据插入成功");
            }
            
        } catch (Exception e) {
            System.err.println("插入测试数据失败: " + e.getMessage());
            throw e;
        }
    }
}