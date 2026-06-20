# Gatekeeper — 统一 API 网关管理平台

[![Java](https://img.shields.io/badge/Java-21-blue.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.6-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud Gateway](https://img.shields.io/badge/Spring%20Cloud%20Gateway-2025.1.1-green.svg)](https://spring.io/projects/spring-cloud-gateway)
[![Vue](https://img.shields.io/badge/Vue-3.5-4FC08D.svg)](https://vuejs.org/)
[![License](https://img.shields.io/badge/License-GPL-yellow.svg)](LICENSE)

**Gatekeeper** 是一款开箱即用的 API 网关管理平台，基于 **Spring Cloud Gateway** 构建，提供可视化的管理面板，支持动态路由配置、负载均衡、认证转发、实时日志监控、系统监控等功能。

![运行概览](screenshots/dashboard-overview.png)

---

## 📋 目录

- [核心功能](#核心功能)
- [技术栈](#技术栈)
- [快速开始](#快速开始)
  - [前提条件](#前提条件)
  - [本地开发运行](#本地开发运行)
  - [Docker 部署](#docker-部署)
- [项目结构](#项目结构)
- [配置说明](#配置说明)
- [API 概览](#api-概览)
- [截图展示](#截图展示)
- [常见问题](#常见问题)
- [贡献指南](#贡献指南)
- [许可证](#许可证)

---

## ✨ 核心功能

### 🔀 路由管理
- **动态路由** — 运行时动态增删改查转发规则，无需重启网关
- **路径匹配** — 灵活的前缀匹配与路径重写
- **负载均衡** — 支持轮询（Round-Robin）与权重配置
- **后端节点管理** — 每个路由可配置多节点、权重、健康状态
- **超时与限流** — 连接超时、读写超时、请求体大小限制

### 🔐 认证与安全
- **路由级别认证** — 可为路由单独开启认证，支持 Token 鉴权
- **多 Token 位置** — Header、Query 参数、Cookie 均可携带 Token
- **上游认证** — 支持回调上游服务进行 Token 校验
- **黑白名单** — 认证排除路径、来源 IP 白名单
- **自定义 Header 转发** — 灵活控制转发请求头

### 🖥️ 管理面板
- **运行概览** — 网关运行时长、CPU、内存、磁盘、JVM 监控图表
- **路由管理** — 可视化路由 CRUD 与后端节点编辑
- **全局错误页配置** — 自定义 4xx / 5xx 错误页面
- **用户管理** — 后台账号创建、禁用、重置密码
- **实时日志** — 基于 SSE 的实时审计日志流（Web Terminal 风格）

### 📊 可观测性
- **系统监控** — CPU、内存、磁盘、网络 I/O 实时采集与历史趋势
- **访问日志** — 完整的请求/响应审计日志
- **SSE 实时推送** — 运行状态与日志实时推送至管理面板

### ⚙️ 其他特性
- **TLS/SSL 支持** — 内置 HTTPS 配置
- **响应压缩** — 按内容类型智能压缩响应体
- **SQLite 存储** — 零依赖数据库，开箱即用
- **Docker 多阶段构建** — 生产镜像仅 100MB+
- **Redis 二级缓存** — Token 认证缓存可选 Redis

---

## 🛠 技术栈

### 后端
| 框架 | 版本 | 用途 |
|---------|-------|---------|
| Java | 21 | 运行环境 |
| Spring Boot | 4.0.6 | 应用框架 |
| Spring Cloud Gateway | 2025.1.1 (WebFlux) | 网关核心 |
| MyBatis-Plus | 3.5.16 | ORM 框架 |
| SQLite (xerial) | 3.49.1.0 | 嵌入式数据库 |
| Caffeine | - | 本地缓存 |
| Log4j2 | - | 日志框架 |
| OSHI | 6.6.5 | 系统监控采集 |

### 前端
| 框架 | 版本 | 用途 |
|---------|-------|---------|
| Vue | 3.5 | 前端框架 |
| TypeScript | 6.0 | 类型系统 |
| Vite | 8.0 | 构建工具 |
| Element Plus | 2.14 | UI 组件库 |
| ECharts | 5.6 | 监控图表 |
| xterm.js | 6.0 | 实时日志终端 |
| Vue Router | 5.1 | 路由管理 |
| Axios | 1.18 | HTTP 客户端 |

---

## 🚀 快速开始

### 前提条件

- **Java 21+**
- **Node.js 20+** & **pnpm**（仅前端开发时需要）
- **Docker**（可选，推荐部署方式）

### 本地开发运行

#### 1. 构建前端

```bash
cd gatekeeper-web
pnpm install
pnpm run build
```

构建后的静态文件输出至 `gatekeeper-web/dist/`。

#### 2. （可选）将前端复制到后端静态资源目录

```bash
cp -r gatekeeper-web/dist/* gatekeeper-service/src/main/resources/static/
```

#### 3. 启动后端服务

```bash
cd gatekeeper-service
./mvnw clean package -DskipTests
java -jar target/gatekeeper-service-0.0.1-SNAPSHOT.jar
```

服务启动后访问 [https://localhost:8080](https://localhost:8080)。

> ⚠️ 默认启用 HTTPS，需要提供证书（`./data/cert/server.crt` 和 `./data/cert/server.key`）。
> 测试环境可通过配置 `server.ssl.enabled: false` 关闭。

#### 4. 首次初始化

首次访问会自动跳转至初始化页面，创建管理员账号后即可登录使用。

### Docker 部署

项目根目录已提供多阶段构建的 `Dockerfile`，可一键构建生产镜像：

```bash
# 构建镜像
docker build -t gatekeeper:latest .

# 运行容器
docker run -d \
  --name gatekeeper \
  -p 8080:8080 \
  -v /path/to/data:/app/data \
  gatekeeper:latest
```

**参数说明：**
- `-v /path/to/data:/app/data` — 持久化 SQLite 数据库与证书等数据
- HTTPS 证书请放置于 `data/cert/` 目录

Docker 构建流程：
1. `node:26-alpine` — 构建前端静态资源
2. `maven:3.9.16-amazoncorretto-25-alpine` — 编译打包后端 + 嵌入前端
3. `cimg/openjdk:25.0` — 最小化运行镜像

---

## 📁 项目结构

```
gateway-service/
├── gatekeeper-service/        # 后端服务 (Spring Boot + Cloud Gateway)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/voisen/gatekeeper/
│   │   │   │   ├── config/         # 全局配置 (CORS、Caffeine、Jackson、Gateway)
│   │   │   │   ├── constant/       # 常量定义
│   │   │   │   ├── controller/     # REST API 控制器
│   │   │   │   ├── dto/            # 数据传输对象
│   │   │   │   ├── entity/         # 数据库实体
│   │   │   │   ├── enums/          # 枚举类型
│   │   │   │   ├── exception/      # 异常定义
│   │   │   │   ├── filter/         # WebFlux 过滤器
│   │   │   │   ├── filters/        # Gateway 过滤器工厂
│   │   │   │   ├── handler/        # 错误处理器
│   │   │   │   ├── logging/        # 日志系统
│   │   │   │   ├── mapper/         # MyBatis-Plus Mapper
│   │   │   │   ├── model/          # 领域模型
│   │   │   │   ├── scheduler/      # 定时任务
│   │   │   │   ├── security/       # 安全管理
│   │   │   │   ├── service/        # 业务服务层
│   │   │   │   ├── support/        # 扩展支持
│   │   │   │   ├── util/           # 工具类
│   │   │   │   ├── validation/     # 校验器
│   │   │   │   └── MapGatekeeperApplication.java  # 启动类
│   │   │   └── resources/
│   │   │       ├── static/         # 前端静态资源 (构建后)
│   │   │       ├── templates/error/ # 错误页面模板
│   │   │       ├── application.yml  # 主配置
│   │   │       ├── log4j2.xml       # 日志配置
│   │   │       └── schema.sql       # 数据库初始化
│   │   └── test/
│   ├── pom.xml
│   └── mvnw
│
├── gatekeeper-web/             # 前端管理面板 (Vue 3 + TypeScript)
│   ├── src/
│   │   ├── api/                # API 接口封装
│   │   ├── components/         # 公共组件 (PageHeader, AuthShell, 图表等)
│   │   ├── layouts/            # 布局组件
│   │   ├── router/             # 路由配置
│   │   ├── types/              # TypeScript 类型定义
│   │   ├── utils/              # 工具函数
│   │   └── views/              # 页面视图
│   │       ├── DashboardView.vue          # 运行概览
│   │       ├── LoginView.vue              # 登录
│   │       ├── SetupView.vue              # 初始化
│   │       ├── routes/                    # 路由管理
│   │       ├── error-config/             # 全局错误页配置
│   │       ├── users/                    # 用户管理
│   │       └── logs/                     # 实时日志
│   ├── package.json
│   ├── vite.config.ts
│   └── tsconfig*.json
│
├── gatekeeper-test/            # 测试上游服务 (可选)
│   └── src/
│
├── screenshots/                # 项目截图
├── Dockerfile                  # 多阶段构建
├── .gitignore
└── README.md
```

---

## ⚙️ 配置说明

核心配置位于 `gatekeeper-service/src/main/resources/application.yml`：

### 基础参数

```yaml
server:
  port: 8080
  ssl:
    enabled: true
    certificate: ./data/cert/server.crt
    certificate-private-key: ./data/cert/server.key
```

### 管理员会话

```yaml
gateway:
  admin:
    token-expire-hours: 6          # Token 过期时间
    login-max-failures: 6          # 登录最大失败次数
    login-lock-duration: 10m       # 锁定持续时间
    session-cleanup-interval: 1h   # 会话清理间隔
```

### 系统监控

```yaml
gateway:
  monitor:
    history-window: 30m            # 监控历史窗口
    sample-interval: 2s            # 采集间隔
```

### Token 缓存

```yaml
gateway:
  auth:
    cache:
      local-max-size: 10000        # 本地缓存容量
      redis-enabled: false         # 是否启用 Redis 二级缓存
```

如需启用 Redis 缓存，添加 Redis 连接配置：

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379
gateway:
  auth:
    cache:
      redis-enabled: true
```

---

## 📖 API 概览

### 认证
| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/auth/setup-status` | 获取初始化状态 |
| `POST` | `/api/auth/setup` | 初始化管理员账号 |
| `POST` | `/api/auth/login` | 管理员登录 |
| `GET` | `/api/auth/me` | 获取当前登录用户 |
| `POST` | `/api/auth/logout` | 登出 |

### 路由管理
| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/routes` | 获取路由列表 |
| `POST` | `/api/routes` | 创建路由 |
| `GET` | `/api/routes/{id}` | 获取路由详情 |
| `PUT` | `/api/routes/{id}` | 更新路由 |
| `DELETE` | `/api/routes/{id}` | 删除路由 |
| `PUT` | `/api/routes/{id}/enabled` | 启禁路由 |

### 错误页面
| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/error-configs` | 获取错误页面配置 |
| `POST` | `/api/error-configs` | 创建/更新错误页面 |
| `DELETE` | `/api/error-configs/{id}` | 删除错误页面配置 |

### 用户管理
| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/admin-users` | 获取用户列表 |
| `POST` | `/api/admin-users` | 创建用户 |
| `PUT` | `/api/admin-users/{id}` | 更新用户 |
| `PUT` | `/api/admin-users/{id}/reset-password` | 重置密码 |
| `DELETE` | `/api/admin-users/{id}` | 删除用户 |

### 系统监控
| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/system/status` | 获取实时系统状态 |
| `GET` | `/api/system/status/history` | 获取历史监控数据 |
| `GET` | `/api/system/status/sse` | SSE 实时推送系统状态 |

### 日志
| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/logs/live` | SSE 实时日志流 |

---

## 🖼 截图展示

| 页面 | 预览 |
|------|------|
| **登录页面** | ![登录页面](screenshots/login-page.png) |
| **运行概览** | ![运行概览](screenshots/dashboard-overview.png) |
| **路由管理** | ![路由管理](screenshots/route-management.png) |
| **路由配置向导** | ![路由配置](screenshots/route-configuration.png) |
| **全局错误页配置** | ![全局错误页](screenshots/global-error-page.png) |
| **用户管理** | ![用户管理](screenshots/user-management.png) |
| **实时日志 (Web Terminal)** | ![实时日志](screenshots/live-logs.png) |

---

## ❓ 常见问题

### 如何禁用 HTTPS？
编辑 `application.yml`，将 `server.ssl.enabled` 设为 `false`。

### 数据存储在哪里？
默认存储在 `./data/gateway.db`（SQLite 文件），Docker 部署时建议挂载为卷。

### 前端开发如何对接后端？
前端开发时可使用 `vite.config.ts` 中配置的代理，将 API 请求转发至后端。默认代理到 `https://localhost:8080`。

### 是否支持灰度发布或金丝雀发布？
可通过配置同一路由下的多后端节点与权重实现流量分发，结合节点启禁用达到灰度效果。

---

## 🤝 贡献指南

欢迎贡献代码、提交 Issue 或改进文档！

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/amazing-feature`)
3. 提交改动 (`git commit -m 'Add some amazing feature'`)
4. 推送分支 (`git push origin feature/amazing-feature`)
5. 创建 Pull Request

---

## 📄 许可证

本项目基于 GPL3.0 许可证开源，详见 [LICENSE](LICENSE) 文件。

---

<p align="center">
  Made with ❤️
</p>
