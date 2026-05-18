# 个人收支管理系统（Servlet + Vue3 SPA）

一个基于 Java Servlet 和 Vue3 开发的个人收支管理系统，支持收支记录管理、凭证上传下载、数据可视化等功能。

## ✨ 功能特性

- 🔐 **用户认证**：基于 Session 的单用户登录系统
- 📝 **收支管理**：支持新增、查询、删除收支记录，支持多条件筛选和分页（默认每页 10 条）
- 📁 **凭证管理**：支持图片上传、预览、下载
- 📊 **数据可视化**：
  - 分类占比饼图（支持收入/支出切换）
  - 收支趋势折线图（支持按日/按月切换）
- 🎨 **现代化 UI**：基于 Element Plus 的响应式界面，适配桌面端和移动端
- 🐳 **容器化部署**：支持 Docker 一键启动

## 🛠 技术栈

### Frontend
- **框架**：Vue 3 (Composition API) + Vite
- **UI 组件库**：Element Plus
- **HTTP 客户端**：Axios
- **图表库**：ECharts
- **路由**：Vue Router (Hash Mode)
- **构建工具**：Vite
- **部署**：Nginx (Alpine)

### Backend
- **框架**：Jakarta Servlet 6.0
- **构建工具**：Maven 3.9
- **Java 版本**：JDK 17
- **会话管理**：HttpSession
- **过滤器**：EncodingFilter (UTF-8)、AuthFilter (认证拦截)
- **文件上传**：Apache Commons FileUpload
- **JSON 处理**：Jackson
- **数据存储**：In-Memory Store (内存集合，无数据库)
- **部署**：Tomcat 10.1 (Alpine)

## 📁 项目结构

```
expense-manager/
├── backend/                    # 后端服务
│   ├── src/main/java/com/expense/
│   │   ├── app/               # 应用常量
│   │   ├── controller/        # Servlet 控制器
│   │   ├── service/           # 业务逻辑层
│   │   ├── repo/              # 数据访问层（内存存储）
│   │   ├── entity/             # 实体类
│   │   ├── filter/             # 过滤器
│   │   └── util/               # 工具类
│   ├── src/main/webapp/
│   │   └── WEB-INF/
│   │       └── web.xml        # Servlet 配置
│   ├── Dockerfile             # 后端 Docker 镜像
│   └── pom.xml                # Maven 配置
├── frontend/                   # 前端应用
│   ├── src/
│   │   ├── api/               # API 客户端
│   │   ├── router/             # 路由配置
│   │   ├── utils/              # 工具函数
│   │   ├── views/              # 页面组件
│   │   ├── styles/             # 全局样式
│   │   ├── App.vue             # 根组件
│   │   └── main.js             # 入口文件
│   ├── Dockerfile             # 前端 Docker 镜像
│   ├── nginx.conf             # Nginx 配置
│   ├── vite.config.js         # Vite 配置
│   └── package.json           # 依赖配置
├── docker-compose.yml          # Docker Compose 配置
└── README.md                  # 项目说明文档
```

## 🧪 测试账号

- **用户名**：`admin`
- **密码**：`123456`

> 测试账号可通过环境变量 `DEMO_USERNAME` 和 `DEMO_PASSWORD` 配置（Docker 环境）

## 🚀 本地调试（推荐：Jetty + Vite Dev Server）

### 前置要求

- **Java**：JDK 17+
- **Maven**：3.6+
- **Node.js**：18+ (推荐 20+)
- **npm**：9+

### 1) 启动后端（Jetty，本地 8080）

在 `expense-manager/backend` 目录执行：

```bash
mvn jetty:run
```

后端服务地址：
- API 基础路径：`http://localhost:8080/api`
- 健康检查：`http://localhost:8080/api/auth/status`

### 2) 启动前端（Vite Dev Server，本地 5173）

在 `expense-manager/frontend` 目录执行：

```bash
npm install
npm run dev
```

前端开发服务器：
- 访问地址：`http://localhost:5173`
- 热更新：支持代码修改后自动刷新

> **代理配置**：Vite 已在 `vite.config.js` 中配置 `server.proxy`，将 `/api` 代理到 `http://localhost:8080`，因此前端直接请求 `/api/...` 即可。

### 3) 联调检查点

- ✅ 未登录访问业务接口：应返回 401 Unauthorized
- ✅ 登录成功后进入 Dashboard
- ✅ 新增/查询/删除收支记录正常
- ✅ 删除记录后弹框自动关闭，列表自动刷新（删除后当前页变空时自动回退一页）
- ✅ 收支列表分页显示（默认每页 10 条）
- ✅ 上传图片返回 `fileId`，可下载导出
- ✅ 图表（分类占比 / 趋势）可按筛选条件、收入/支出、按日/按月切换刷新
- ✅ 列表查询成功后，图表同步更新
- ✅ 凭证图片支持预览功能

## 🐳 Docker 一键启动

### 前置要求

- **Docker**：20.10+
- **Docker Compose**：2.0+

### 启动步骤

在 `expense-manager` 目录执行：

```bash
docker compose up --build
```

首次构建可能需要几分钟时间，后续启动会更快。

### 服务地址

- **Frontend**：`http://localhost:3000`
- **Backend API**：通过前端 `/api/...` 访问（容器内 Nginx 反代到 `backend:8080`）

### 环境变量配置

可通过 `docker-compose.yml` 中的 `environment` 配置：

```yaml
environment:
  - DEMO_USERNAME=admin      # 登录用户名
  - DEMO_PASSWORD=123456    # 登录密码
  - UPLOAD_DIR=/data/uploads # 文件上传目录
```

### 数据持久化

- **上传文件**：存储在 Docker Volume `uploads` 中，容器重启后数据保留
- **收支记录**：存储在内存中，容器重启后数据会丢失（符合"内存集合"需求）

## 📡 API 接口

### 认证接口

```
POST   /api/auth/login          # 用户登录
POST   /api/auth/logout         # 用户登出
GET    /api/auth/status         # 获取登录状态
```

### 收支记录接口

```
POST   /api/expenses            # 新增收支记录
GET    /api/expenses            # 查询收支记录列表（支持筛选、分页）
DELETE /api/expenses/{id}       # 删除收支记录
```

**查询参数**：
- `from` / `to`：时间范围（格式：YYYY-MM-DDTHH:mm:ss[Z]）
- `type`：类型（`income` / `expense`）
- `category`：分类
- `keyword`：备注关键字
- `page` / `pageSize`：分页参数（默认 `pageSize=10`）

### 文件接口

```
POST   /api/upload              # 上传凭证文件
GET    /api/files/{id}/download # 下载凭证文件
```

### 图表接口

```
GET    /api/charts/categories   # 获取分类占比数据
GET    /api/charts/trend        # 获取收支趋势数据
```

**查询参数**：
- `type`：类型（`income` / `expense`，仅 categories 接口）
- `granularity`：粒度（`day` / `month`，仅 trend 接口）
- `from` / `to`：时间范围
- `category`：分类筛选

## 🎨 UI 特性

- **响应式设计**：适配桌面端、平板端、移动端，自适应浏览器尺寸变化
- **现代化界面**：渐变背景、卡片阴影、圆角设计
- **交互优化**：
  - 加载状态、错误提示、数据同步更新
  - 删除操作：删除成功后自动关闭弹框并刷新列表
  - 分页优化：删除后当前页变空时自动回退一页
- **中文界面**：所有文案均为中文

## 📝 开发说明

### 后端开发

- **代码结构**：遵循 MVC 架构（Controller、Service、Repository）
- **数据存储**：使用 `InMemoryStore` 实现内存存储，支持线程安全操作
- **演示数据**：启动时通过 `DemoSeed` 自动注入演示数据
- **会话管理**：基于 `HttpSession`，Session 超时时间 30 分钟

### 前端开发

- **组件化**：使用 Vue 3 SFC (Single File Component)
- **状态管理**：使用 Composition API 的 `reactive` 和 `ref`
- **路由守卫**：未登录自动跳转到登录页
- **API 拦截**：统一处理 401 错误，自动跳转登录

## 🔧 常见问题

### Q: 本地调试时前端无法连接后端？

A: 检查后端是否在 `http://localhost:8080` 运行，确认 Vite 代理配置正确。

### Q: Docker 启动失败？

A: 
1. 检查端口 3000 和 8080 是否被占用
2. 确认 Docker 和 Docker Compose 版本符合要求
3. 查看容器日志：`docker compose logs`

### Q: 上传的文件在哪里？

A: 
- **本地调试**：后端 `UPLOAD_DIR` 环境变量指定的目录（默认 `/data/uploads`）
- **Docker 环境**：存储在 Docker Volume `uploads` 中

### Q: 数据重启后丢失？

A: 这是正常行为。系统使用内存存储，符合"内存集合"需求。如需持久化，可修改为数据库存储。

## 📄 许可证

本项目仅供学习和演示使用。
