# MES 制造执行系统

## 项目简介

MES (Manufacturing Execution System) 制造执行系统是一个面向制造业的综合管理平台，旨在提供从原料管理到生产执行的全流程数字化解决方案。系统采用前后端分离架构，提供现代化的用户界面和强大的后端服务。

## 技术架构

### 前端技术栈
- **框架**: Vue.js 2.6.14
- **UI组件库**: Element UI 2.15.14
- **路由管理**: Vue Router 3.6.5
- **状态管理**: Vuex 3.6.2
- **HTTP客户端**: Axios 1.6.0
- **构建工具**: Webpack 5.89.0
- **开发服务器**: Webpack Dev Server 4.15.1

### 后端技术栈
- **框架**: Spring Boot 2.7.0
- **数据库**: MySQL (通过JDBC连接)
- **依赖注入**: Spring Framework
- **Web服务**: Spring Web MVC
- **数据访问**: Spring JDBC Template
- **构建工具**: Maven

## 系统功能模块

### 1. 基础数据管理
- **工序定义** (`ProcessDefinition`): 定义生产工序流程和参数
- **仓库定义** (`WarehouseDefinition`): 管理仓库信息和配置
- **原料工具定义** (`MaterialToolDefinition`): 定义生产所需的原料和工具

### 2. 主数据管理
- **供应商管理** (`SupplierManagement`): 供应商信息维护和管理
- **客户管理** (`CustomerManagement`): 客户资料和关系管理
- **员工管理** (`EmployeeManagement`): 员工信息和权限管理

### 3. 生产管理
- **工序管理** (`ProcessManagement`): 生产工序的执行和监控
- **使用记录** (`UsageRecord`): 设备和工具使用情况记录

### 4. 库存管理
- **库存查询** (`InventoryQuery`): 实时库存状态查询
- **库存入库** (`InventoryInbound`): 物料入库操作管理
- **库存出库** (`InventoryOutbound`): 物料出库操作管理
- **库存明细** (`InventoryDetail`): 详细的库存流水记录

### 5. 物流管理
- **物流商管理** (`LogisticsManagement`): 物流服务商信息管理

### 6. 销售管理
- **销售单** (`SalesOrder`): 销售订单的创建和管理

## 项目结构

```
JavaWeb/
├── mes-backend/                 # 后端服务
│   ├── src/main/java/com/example/mes/
│   │   ├── inventory/          # 库存管理模块
│   │   ├── logistics/          # 物流管理模块
│   │   ├── material/           # 物料管理模块
│   │   ├── process/            # 工序管理模块
│   │   ├── sales/              # 销售管理模块
│   │   ├── supplier/           # 供应商管理模块
│   │   ├── system/             # 系统管理模块
│   │   └── warehouse/          # 仓库管理模块
│   └── pom.xml                 # Maven配置文件
└── mes-frontend-cli/           # 前端应用
    ├── src/
    │   ├── assets/             # 静态资源
    │   ├── layout/             # 布局组件
    │   ├── router/             # 路由配置
    │   ├── services/           # API服务
    │   ├── store/              # 状态管理
    │   ├── utils/              # 工具函数
    │   └── views/              # 页面组件
    ├── public/                 # 公共资源
    └── package.json            # NPM配置文件
```

## 核心特性

### 1. 多租户架构
- 支持多租户数据隔离
- 每个数据记录都包含 `tenant_id` 字段
- 确保不同租户数据的安全性

### 2. 完整的CRUD操作
- **创建**: 支持单条和批量数据创建
- **查询**: 提供分页、筛选、排序功能
- **更新**: 支持字段级别的数据更新
- **删除**: 支持单条和批量删除，包含关联检查

### 3. 数据关联性检查
- 删除操作前检查数据关联关系
- 防止误删除导致的数据完整性问题
- 提供详细的错误提示信息

### 4. 用户友好的界面
- 基于Element UI的现代化界面设计
- 响应式布局，支持多种设备
- 直观的操作流程和反馈机制

### 5. 强大的筛选和搜索
- 支持多字段组合筛选
- 实时搜索功能
- 数据导出功能

## API接口规范

### 统一响应格式
```json
{
  "success": true,
  "message": "操作成功",
  "data": {},
  "timestamp": "2024-01-01T00:00:00"
}
```

### 主要接口端点
- `/api/process-definition` - 工序定义管理
- `/api/warehouse-definition` - 仓库定义管理
- `/api/material-tool-definition` - 原料工具定义管理
- `/api/supplier-management` - 供应商管理
- `/api/customer-management` - 客户管理
- `/api/employee-management` - 员工管理
- `/api/process-management` - 工序管理
- `/api/usage-record` - 使用记录管理
- `/api/inventory-query` - 库存查询
- `/api/logistics-management` - 物流商管理
- `/api/sales-order` - 销售单管理

## 数据库设计

### 核心表结构
- `process_definition` - 工序定义表
- `warehouse` - 仓库信息表
- `material_tool` - 原料工具表
- `supplier` - 供应商表
- `customer` - 客户表
- `employee` - 员工表
- `process_management` - 工序管理表
- `usage_record` - 使用记录表
- `inventory_stock` - 库存表
- `logistics` - 物流商表
- `sales_order` - 销售单表

### 通用字段
所有表都包含以下通用字段：
- `id` - 主键ID
- `tenant_id` - 租户ID
- `created_at` - 创建时间
- `updated_at` - 更新时间

## 安装和部署

### 前端部署
```bash
cd mes-frontend-cli
npm install
npm run serve    # 开发环境
npm run build    # 生产构建
```

### 后端部署
```bash
cd mes-backend
mvn clean install
mvn spring-boot:run
```

### 环境要求
- Node.js 14+
- Java 8+
- MySQL 5.7+
- Maven 3.6+

## 开发指南

### 前端开发
1. 所有页面组件放在 `src/views/` 目录下
2. API调用统一通过 `src/services/` 中的服务进行
3. 使用Element UI组件库保持界面一致性
4. 遵循Vue.js最佳实践

### 后端开发
1. 控制器按功能模块分包管理
2. 使用Spring JDBC Template进行数据访问
3. 统一的异常处理和响应格式
4. 完善的参数验证和错误处理

## 系统优势

1. **模块化设计**: 各功能模块独立，便于维护和扩展
2. **技术先进**: 采用主流技术栈，保证系统的先进性和可维护性
3. **用户体验**: 现代化的UI设计，操作简单直观
4. **数据安全**: 多租户架构确保数据安全隔离
5. **扩展性强**: 基于微服务思想设计，便于功能扩展
6. **性能优化**: 前后端分离，支持高并发访问

## 版本信息

- **当前版本**: v1.0.0
- **最后更新**: 2026年12月
- **维护状态**: 积极维护中

## 联系方式

如有问题或建议，请联系开发团队。

---

*本文档会随着项目的发展持续更新，请关注最新版本。*
