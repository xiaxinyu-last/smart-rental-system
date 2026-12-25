# 基于 SpringBoot 和 Vue 的智慧租车系统

> 软件工程专业毕业设计 · 夏鑫宇（学号 CIE23055）· 指导教师：许舒隆

一个前后端分离的智慧租车信息管理系统，融合 **意图识别 + 检索增强生成（RAG）+ DeepSeek 大模型流式对话** 技术，支持车辆管理、在线下单、电子合同、实时流式智能客服问答与数据库备份。

## 技术栈

- **前端**：Vue 3 · Vite · Element Plus · Pinia · Vue Router · ECharts · Axios
- **后端**：Spring Boot 3 · Spring Security · JWT · MyBatis-Plus · WebSocket
- **数据库**：MySQL 8.4（10 张表，含 3 张 AI 表）
- **缓存**：Redis（热点车辆列表 / 详情缓存，TTL 300s）
- **AI**：规则意图识别 + 关键词评分 RAG + DeepSeek 大模型流式输出（WebSocket；可配置，无密钥/调用失败自动降级）

## 运行环境

- JDK 22、Maven 3.9+、Node.js 18+
- MySQL 8.4（本机 `localhost:3306`，数据库 `rental_system`）
- Redis 5+（本机 `localhost:6379`）
- 可选：DeepSeek API Key（配置在 `backend/src/main/resources/application.yml` 的 `ai.api-key`）

> 本机已验证环境：MySQL 8.4.13.1 LTS（`E:\devtools\mysql-8.4.13.1-winx64`）、Redis 5.0.14.1（`E:\devtools\redis`）。
> 首次部署请依次执行 `database/schema.sql`、`database/seed.sql`、`database/cars_more_models.sql`；`database/sqlserver_backup/` 保留了旧版 SQL Server 脚本。

## 快速启动

```bash
# 后端（默认端口 8081）
cd backend
mvn clean package -DskipTests
java -jar target/rental-backend-1.0.0.jar

# 前端（默认端口 5173，已代理 /api → 8081，含 WebSocket）
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`（需先启动本机 MySQL 与 Redis；`start.bat` 会自动检查并拉起）。

> 也可直接双击项目根目录的 `start.bat` 一键启动（检查 MySQL / Redis → 启动后端 8081 → 启动前端 5173 → 就绪后打开浏览器）；双击 `stop.bat` 一键停止后端与前端。

## 从 GitHub 克隆后的配置

仓库不提交 `backend/src/main/resources/application.yml`（其中包含本机数据库密码、JWT 密钥和 DeepSeek API Key），只提交脱敏模板 `application.example.yml`。克隆后请先：

```bash
copy backend\src\main\resources\application.example.yml backend\src\main\resources\application.yml
```

然后按本机情况修改 `application.yml` 中的数据库密码、`jwt.secret`、`ai.api-key`（留空则自动降级为本地规则/RAG 应答）以及 `rental.mysqldump-path`、`rental.backup-dir`。

## 演示账号

| 账号 | 密码 | 角色 |
|------|------|------|
| admin | 123456 | 系统管理员 |
| service | 123456 | 客服 |
| user | 123456 | 普通用户 |

角色边界：**用户**下单/取消/生成自己的合同/评价/智能客服；**客服**订单状态流转（确认/开始用车/完成/取消）、查看全部合同并可重新生成、知识库维护；**管理员**用户管理、车辆/分类/门店管理、订单删除、合同删除、知识库管理、数据备份。下单/生成合同仅限普通用户，管理员与客服在智能客服中不会创建订单或合同。

## 核心功能

- 🔐 三种角色权限（管理员/客服/用户），JWT 认证 + 数据归属校验
- 🚗 车辆 / 分类 / 门店管理（完整 CRUD）
- 📋 租车订单全流程（待确认→已确认→进行中→已完成/取消）
- 📄 电子租车合同：规范十条条款 + 金额大写，乙方为下单用户，可按最新模板重新生成
- ⭐ 用户评价
- 🤖 AI 智能客服：意图识别 + RAG 知识问答 + DeepSeek 流式多轮对话（WebSocket）+ 对话下单 + 对话生成合同
- ⚡ Redis 热点车辆缓存（可租车辆列表、车辆详情，TTL 300s，写操作自动失效）
- 💾 数据库一键备份（mysqldump 导出 .sql）
- 📊 数据统计看板

## 文档

- [需求说明书](docs/需求说明书.md)
- [设计说明书](docs/设计说明书.md)
- [测试报告](docs/测试报告.md)
- [部署与使用文档](docs/部署与使用文档.md)

## 目录结构

```
backend/    Spring Boot 后端（Java 22）
frontend/   Vue3 前端
database/   数据库脚本（schema/seed/外键；sqlserver_backup/ 为旧版备份）
docs/       需求/设计/测试/部署文档
backup/     数据库备份目录（.sql）
tools/      辅助脚本
```
