# 闲置物品分享平台

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.2 + MyBatis-Plus |
| 数据库 | MySQL 8.0 |
| 前端 | Vue 3 + Vite + Element Plus |

## 目录结构

```
闲置物品管理系统/
├── backend/IdleItemsSharing/   # Spring Boot 后端
├── frontend/                   # Vue3 前端
├── sql/                        # schema.sql、init_data.sql、chat_schema_patch.sql
├── docs/                       # 数据库设计说明（含私信 §8）
├── 系统设计部分_闲置物品分享平台.md
├── API.md
└── 流程.md
```

## 快速启动（阶段 0）

### 1. 后端

```bash
cd backend/IdleItemsSharing
mvn spring-boot:run
```

验证：浏览器访问 http://localhost:8080/api/health

### 2. 前端

```bash
cd frontend
npm install
npm run dev
```

访问 http://localhost:5173 ，点击「测试后端连通性」。

## 环境要求

- JDK 21（或 17+）
- Maven 3.9+
- Node.js 18+
- MySQL 8.0（阶段 1 建库时使用）
