# simple-admin-template

> **一个零基础也能看懂的后台管理系统模板** —— Vue 3 前端 + Java 后端，带完整权限管理。
> 适合用来学「一个真实的后台项目是怎么从 0 搭起来的」，也适合直接当新项目的脚手架。

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.5-42b883?logo=vuedotjs&logoColor=white)](https://vuejs.org/)
[![Element Plus](https://img.shields.io/badge/Element%20Plus-2.9-409EFF)](https://element-plus.org/)
[![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.7-3B7BDB)](https://baomidou.com/)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

---

## 🎯 这个项目解决什么问题

学 Vue、学 Spring Boot，最难的不是写一个 Hello World，而是**写出一个完整的后台管理系统**：

- 登录怎么实现？Token 从哪来、存哪、怎么过期？
- 权限怎么管？为什么有的按钮别人看不见？
- 一个"列表 + 新增 + 编辑 + 删除"的页面要写几个文件、各写什么？
- 前后端怎么约定接口格式？分页怎么传？

**本项目把这些问题全部摊开给你看**，每一行代码都带中文注释，告诉你「它做什么」和「**为什么这么做**」。

---

## ✨ 核心特性

| 特性 | 说明 |
|------|------|
| 🔐 **完整 RBAC 权限** | 用户 → 角色 → 菜单/权限点，三张关系表串起整套权限体系 |
| 🛡️ **双端权限校验** | 前端隐藏按钮（体验）+ 后端 `@RequiresPermission` 拦截（安全） |
| 🎫 **JWT 无状态登录** | 手写拦截器 + 切面，不依赖 Spring Security 复杂配置 |
| 📄 **一个功能模板** | 「商品管理」模块覆盖列表/搜索/分页/新增/编辑/删除/批量删，照抄即新模块 |
| 🧩 **零依赖启动** | 默认 H2 嵌入式数据库，**不用装数据库、不用装 Redis、不用装 Docker** |
| 📝 **教学级注释** | 每个类、每个方法都说明「做什么 + 为什么」 |
| 📚 **六份中文文档** | 入门指南、架构、数据库、接口、功能模板、FAQ |

---

## 🚀 三分钟跑起来

### 环境要求

| 工具 | 版本 | 必须？ |
|------|------|--------|
| JDK | **21+** | ✅ |
| Node.js | 18+ | ✅ |
| Maven | 3.9+ | ❌ 项目自带 `mvnw.cmd`，无需安装 |
| 数据库 | — | ❌ 默认用 H2，零安装 |

### 步骤

```bash
# 1. 克隆
git clone https://github.com/ZhSMM/simple-admin-template.git
cd simple-admin-template

# 2. 启动后端（首次会自动下载 Maven 和依赖，约 3~5 分钟）
cd backend
mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run           # macOS / Linux
# 后端地址 http://localhost:8080

# 3. 另开一个终端，启动前端
cd frontend
npm install
npm run dev
# 前端地址 http://localhost:5173
```

**Windows 用户也可以直接双击**：`backend\run-backend.cmd` 和 `frontend\run-frontend.cmd`。

### 登录

浏览器打开 <http://localhost:5173>，用下面任一账号登录（密码都是 `123456`）：

| 账号 | 角色 | 体验建议 |
|------|------|----------|
| `admin` | 超级管理员 | 所有菜单、所有按钮都可见 |
| `editor` | 编辑 | 「删除商品」按钮**不见了** ← 重点体验这个 |
| `guest` | 访客 | 「新增」「编辑」「删除」全都不见了 |

> 🔎 想验证后端也拦得住？用 `editor` 的 Token 直接调
> `DELETE /api/demo/products/1`，会返回 `code: 403`——**前端隐藏只是体验，后端才是防线**。

---

## 📂 项目结构

```
simple-admin-template/
├── backend/                     Java 后端（Spring Boot 3 + MyBatis-Plus）
│   ├── pom.xml
│   ├── mvnw.cmd                 Maven Wrapper（免安装 Maven）
│   ├── run-backend.cmd          双击启动
│   └── src/main/
│       ├── java/com/example/admin/
│       │   ├── common/          统一响应 R、分页 PageResult、异常处理
│       │   ├── config/          拦截器注册、MyBatis-Plus 配置、初始化数据
│       │   ├── security/        JWT、AuthInterceptor、@RequiresPermission
│       │   ├── entity/          6 张表对应的实体
│       │   ├── mapper/          数据访问
│       │   ├── dto/ vo/         入参 / 出参
│       │   ├── service/         业务逻辑
│       │   └── controller/      接口入口
│       └── resources/
│           ├── application.yml  端口 / 数据库 / JWT 配置
│           └── db/schema.sql    建表语句
│
├── frontend/                    Vue3 前端（Vite + Element Plus + Pinia）
│   ├── package.json
│   ├── vite.config.ts           含 /api 代理配置
│   ├── run-frontend.cmd         双击启动
│   └── src/
│       ├── api/                 每个接口一个文件 + axios 封装
│       ├── stores/              Pinia 全局状态
│       ├── router/              路由表 + 登录/权限守卫
│       ├── directives/          v-perm 权限指令
│       ├── layouts/             主框架
│       └── views/               页面
│
├── docs/                        📚 六份中文文档
│   ├── 00-零基础入门指南.md      ← 从这里开始
│   ├── 01-架构与请求流程.md
│   ├── 02-数据库设计.md
│   ├── API接口文档.md
│   ├── 04-功能模板.md
│   └── 05-常见问题.md
│
└── scripts/check-env.cmd        环境自检脚本
```

---

## 📚 文档导航（按顺序读效果最好）

| # | 文档 | 什么时候读 |
|---|------|-----------|
| 1 | [**00-零基础入门指南**](docs/00-零基础入门指南.md) | **先读这个**。装工具 → 跑起来 → 改第一个东西 → 读懂代码 → 写新模块 → 自测题 |
| 2 | [01-架构与请求流程](docs/01-架构与请求流程.md) | 想知道「一次请求是怎么走完全程的」「为什么要分层」 |
| 3 | [02-数据库设计](docs/02-数据库设计.md) | 想搞懂 RBAC 的三张关联表、字段含义、常用 SQL |
| 4 | [API 接口文档](docs/API接口文档.md) | 想知道每个接口的完整参数和返回结构 |
| 5 | [04-功能模板](docs/04-功能模板.md) | 想自己写一个新业务模块，照着商品管理抄 |
| 6 | [05-常见问题](docs/05-常见问题.md) | 卡住了、报错了、端口被占、权限不生效 |

---

## 🧩 功能模板：怎么加一个新模块

本项目把**「商品管理」**做成了完整模板：后端 6 个类 + 前端 1 个页面，覆盖
列表分页、条件搜索、新增、编辑、删除、批量删除、权限控制。

加一个新模块（比如「文章管理」）需要改的地方：

```
后端                                         前端
├── entity/Article.java                    ├── api/article.ts
├── mapper/ArticleMapper.java               ├── views/demo/article/index.vue
├── service/ArticleService.java             ├── router/index.ts（加路由）
├── controller/ArticleController.java       └── layouts/BasicLayout.vue（加菜单）
├── dto/ArticleSaveRequest.java
├── vo/ArticleVO.java
├── resources/db/schema.sql（加建表语句）
└── config/DataInitializer.java（加菜单权限码）
```

逐步说明见 [docs/04-功能模板.md](docs/04-功能模板.md)。

---

## 🧰 技术选型说明

| 选型 | 为什么选它 | 为什么不选常见的那个 |
|------|-----------|--------------------|
| Spring Boot 3.3.5 | 生态最全，教程最多 | — |
| MyBatis-Plus | 单表 CRUD 不用写 SQL，SQL 仍然可见可控 | JPA 的"魔法"多，初学者不容易理解实际执行的 SQL |
| **不用 Lombok** | 每个 getter/setter 都看得见 | 注解生成代码是"魔法"，还要装 IDE 插件 |
| **手写 JWT 鉴权** | 4 个类讲清楚认证授权全貌 | Spring Security 配置多、概念多，劝退初学者 |
| **不用 Spring Security** | 链路短、代码直白 | 同上 |
| Element Plus | Vue 生态最主流的组件库，中文文档全 | — |
| **H2 默认** | 免装数据库，clone 即跑 | MySQL 要装服务、建库、改配置，劝退第一步 |
| **静态路由 + 权限码** | 逻辑直白、好调试 | 全动态路由需要运行时注册路由，概念更绕 |

> 这些取舍都是为"教学友好"服务的。等你吃透本项目，再去接触更重的方案也不迟。

---

## 🔐 权限体系速览

```
用户 sys_user ──< sys_user_role >── 角色 sys_role ──< sys_role_menu >── 权限点 sys_menu
                                                                   perms="demo:product:add"
```

一次权限校验会经过四道关：

| 关卡 | 位置 | 作用 |
|------|------|------|
| ① 登录时汇总 | `AuthService` | 查出用户的角色和所有权限码，随登录响应返回 |
| ② 菜单级 | `router/index.ts` 的 `meta.perm` | 没权限 → 侧边栏不显示、直接访问跳 403 |
| ③ 按钮级 | `v-perm` 指令 | 没权限 → 按钮从 DOM 移除 |
| ④ **接口级** | `@RequiresPermission` | **没权限 → 后端返回 403**（真正的安全边界） |

---

## 🧪 想自己动手试试？

- [ ] 用 `editor` 登录，找出哪个按钮不见了
- [ ] 改一行前端文字，看热更新
- [ ] 在 H2 控制台（<http://localhost:8080/h2-console>）查 `sys_user` 表
- [ ] 给 `guest` 角色加上"删除商品"权限，重新登录验证
- [ ] 照着模板写一个"文章管理"模块
- [ ] 做完 [入门指南第 10 章的自测题](docs/00-零基础入门指南.md#第-10-章自测题做完再看答案)

---

## 📄 License

MIT —— 可自由用于学习、二次开发和商业项目。

## 🙏 致谢

- [Spring Boot](https://spring.io/projects/spring-boot) / [MyBatis-Plus](https://baomidou.com/) / [Element Plus](https://element-plus.org/) / [Vite](https://vite.dev/) 等开源项目
- [H2 Database](https://www.h2database.com/) —— 让"零依赖启动"成为可能
