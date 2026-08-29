# Pet Rescue 流浪动物救助平台

一个面向流浪动物救助场景的全栈平台，采用「一个后端服务 + 三个前端」的组织形式，统一放在本仓库（monorepo）中管理。平台连接**领养人 / 志愿者**、**救助机构**与**平台运营方**三类角色，覆盖动物档案、领养流程、领养回访、捐赠、活动、实时咨询、组织入驻审核、智能推荐等完整业务闭环。

> 后端为模块化单体（modular monolith），前端为三套独立的 Vue 3 单页应用。

---

## 目录

- [Pet Rescue 流浪动物救助平台](#pet-rescue-流浪动物救助平台)
  - [目录](#目录)
  - [系统架构](#系统架构)
  - [子项目一览](#子项目一览)
  - [技术栈](#技术栈)
    - [后端（pet-rescue）](#后端pet-rescue)
    - [前端（三端通用底座）](#前端三端通用底座)
  - [业务模块](#业务模块)
  - [角色与端的对应关系](#角色与端的对应关系)
  - [目录结构](#目录结构)
  - [快速开始](#快速开始)
    - [1. 环境要求](#1-环境要求)
    - [2. 准备基础设施（MySQL / Redis / MinIO）](#2-准备基础设施mysql--redis--minio)
    - [3. 配置后端](#3-配置后端)
    - [4. 运行后端](#4-运行后端)
    - [5. 运行三个前端](#5-运行三个前端)
  - [端口一览](#端口一览)
  - [配置与密钥管理](#配置与密钥管理)
  - [数据库](#数据库)
  - [对象存储 MinIO](#对象存储-minio)
  - [测试](#测试)
  - [构建与打包](#构建与打包)
  - [开发约定](#开发约定)
  - [常见问题](#常见问题)

---

## 系统架构

```
                    ┌─────────────────────────────────────────────┐
                    │            浏览器 / 移动端 H5                 │
                    └─────────────────────────────────────────────┘
                              │            │            │
                    ┌─────────┴──┐  ┌──────┴──────┐  ┌──┴──────────┐
                    │ pet-rescue │  │ pet-rescue  │  │ pet-rescue  │
                    │    -mb     │  │   -admin    │  │  -platform  │
                    │  用户端    │  │  机构管理端 │  │  平台运营端 │
                    │ (Vue3 +    │  │ (Vue3 +     │  │ (Vue3 +     │
                    │  Tailwind) │  │  ElementPlus)│  │  ElementPlus)│
                    └─────────┬──┘  └──────┬──────┘  └──┬──────────┘
                              │            │            │
                              │  HTTP / REST (axios)     │
                              │  WebSocket / STOMP       │
                              └────────────┼─────────────┘
                                           │
                    ┌──────────────────────┴──────────────────────┐
                    │              pet-rescue (后端)                │
                    │   Spring Boot 3.5 · Java 17 · 模块化单体      │
                    │                                               │
                    │  controller 按角色分层：                      │
                    │   app/ (用户)  orgadmin/ (机构)  platformadmin/│
                    │                                               │
                    │  Sa-Token 鉴权 · MyBatis-Plus · WebSocket     │
                    └──────┬───────────────┬───────────────┬───────┘
                           │               │               │
                     ┌─────┴─────┐   ┌─────┴─────┐   ┌─────┴─────┐
                     │  MySQL 8  │   │  Redis 7  │   │   MinIO   │
                     │  业务数据 │   │ 缓存/会话 │   │ 对象存储  │
                     └───────────┘   └───────────┘   └───────────┘
```

后端是一个进程内的模块化单体：按业务领域（domain）划分包，每个领域内部再按调用方角色把 `controller` 拆成 `app`（面向 C 端用户）、`orgadmin`（面向救助机构管理员）、`platformadmin`（面向平台运营）三层，分别服务三个前端。

---

## 子项目一览

| 目录 | 名称 | 作用 | 技术栈 |
|------|------|------|--------|
| [`pet-rescue/`](./pet-rescue) | 后端服务 | 提供全部业务 REST API 与 WebSocket 实时通信 | Spring Boot 3.5.11 / Java 17 |
| [`pet-rescue-mb/`](./pet-rescue-mb) | 移动端用户端 | 领养人 / 志愿者使用的 H5 应用：浏览动物、领养申请、捐赠、活动、社区回访、在线咨询 | Vue 3 + Vite + Tailwind CSS |
| [`pet-rescue-admin/`](./pet-rescue-admin) | 机构管理端 | 救助机构后台：动物管理、领养审核、回访、捐赠活动、组织活动、员工、在线咨询 | Vue 3 + Vite + Element Plus |
| [`pet-rescue-platform/`](./pet-rescue-platform) | 平台运营端 | 平台方后台：组织入驻申请审核、组织管理、用户管理、平台数据看板 | Vue 3 + Vite + Element Plus |

---

## 技术栈

### 后端（pet-rescue）

- **框架**：Spring Boot 3.5.11，Java 17
- **持久层**：MyBatis-Plus 3.5.7（逻辑删除、自动填充审计字段），MySQL 8.0
- **鉴权**：[Sa-Token](https://sa-token.cc) 1.45.0（Token 名 `Authorization`，前缀 `Bearer`，整合 Redis）
- **缓存 / 会话**：Redis 7（Spring Data Redis + Lettuce 连接池）
- **对象存储**：MinIO 9.0.0（S3 兼容，宠物图片 / 视频 / 回访素材 / 合同等）
- **实时通信**：Spring WebSocket + STOMP（在线咨询、消息已读、会话事件）
- **API 文档**：springdoc-openapi 2.8.8（Swagger UI）
- **图形验证码**：阿里云 captcha20230305
- **工具库**：Hutool 5.8.42、Apache Commons Lang3、spring-security-crypto（密码哈希）
- **监控**：Spring Boot Actuator（health / info / metrics / prometheus）

### 前端（三端通用底座）

- **框架**：Vue 3.5（`<script setup>`）、Vue Router 5、Pinia 3（+ 持久化插件）
- **构建**：Vite 8、TypeScript ~6、`vue-tsc` 类型检查
- **HTTP**：axios

各端差异（并非所有依赖三端通用）：

| 端 | UI 库 | 实时通信 | 登录 RSA 加密 | 特有依赖 |
|----|-------|----------|----------------|----------|
| pet-rescue-mb | Tailwind CSS 4 | `@stomp/stompjs` + `sockjs-client` | `jsencrypt` | `motion`（动画）、`lucide-vue-next`（图标） |
| pet-rescue-admin | Element Plus | `@stomp/stompjs` + `sockjs-client` | `jsencrypt` | `@wangeditor/editor`（富文本）、`lucide-vue-next` |
| pet-rescue-platform | Element Plus | — | — | — |

> 平台运营端（pet-rescue-platform）不涉及在线咨询与登录 RSA 加密，因此未引入 `@stomp/stompjs` / `sockjs-client` / `jsencrypt`。

---

## 业务模块

后端领域包（`src/main/java/com/yu/petrescue/`）：

| 模块 | 说明 |
|------|------|
| `user` | 用户、RBAC 权限（角色 / 权限 / 用户-角色映射）、认证（登录 / 验证码 / 刷新 Token） |
| `animal` | 动物档案、健康记录、媒体资源、性格标签 |
| `adoption` | 领养申请、试养、领养协议、领养历史、领养回访打卡（社区） |
| `donation` | 捐赠活动、捐赠记录 |
| `organization` | 救助组织、组织入驻申请、组织活动与报名、组织员工 |
| `chat` | 在线咨询会话、消息、已读回执、通知，WebSocket 实时推送 |
| `recommendation` | 智能推荐：基于规则的评分器 + 协同过滤评分器，记录用户-动物交互 |
| `volunteer` | 志愿者、志愿者申请 |
| `common` | 跨模块共享：统一响应 `ApiResponse`、分页、异常体系、基础实体、文件上传、平台看板、校验注解、工具类 |
| `config` | 全局配置：Sa-Token、MyBatis-Plus、Redis、WebSocket、MinIO、异步、验证码、日志等 |

---

## 角色与端的对应关系

后端每个领域的 `controller` 目录按角色分层，路径前缀区分调用方：

| controller 分层 | 对应前端 | 典型能力 |
|-----------------|----------|----------|
| `controller/app/` | pet-rescue-mb | C 端用户：浏览、申请、捐赠、报名、咨询、社区打卡 |
| `controller/orgadmin/` | pet-rescue-admin | 机构管理员：动物 / 领养 / 回访 / 捐赠 / 活动 / 员工 / 咨询管理 |
| `controller/platformadmin/` | pet-rescue-platform | 平台运营：组织入驻审核、组织 / 用户管理、平台看板 |
| `controller/ws/` | 三端通用 | WebSocket / STOMP 实时消息 |
| `controller/file/` | 三端通用 | 文件上传 / 下载（MinIO 预签名） |

---

## 目录结构

```
poj/
├── .gitignore                 # 统一忽略：生成物、本地数据、密钥、毕设资料
├── AGENTS.md                  # 仓库协作规范
├── pet-rescue/                # 后端 Spring Boot 服务
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd         # Maven Wrapper
│   └── src/
│       ├── main/java/com/yu/petrescue/
│       │   ├── adoption/ animal/ chat/ donation/ organization/
│       │   ├── recommendation/ user/ volunteer/
│       │   ├── common/         # 共享能力
│       │   └── config/         # 全局配置
│       ├── main/resources/
│       │   ├── application.yaml.example   # 配置模板（提交）
│       │   ├── application.yaml            # 真实配置（不提交，本地创建）
│       │   ├── db/init/                    # 建库脚本（手动执行）
│       │   └── mapper/                      # MyBatis XML
│       └── test/java/...                    # JUnit 5 测试
├── pet-rescue-mb/             # 移动端用户端（Vue3 + Tailwind）
├── pet-rescue-admin/         # 机构管理端（Vue3 + Element Plus）
├── pet-rescue-platform/      # 平台运营端（Vue3 + Element Plus）
└── res/                       # 演示素材（cat / dog 示例图片、视频）
```

各前端内部结构一致：`src/api`（接口封装）、`src/views`（页面）、`src/stores`（Pinia）、`src/types`（TS 类型）、`src/utils`（请求 / WebSocket）、`src/router`（路由）。

---

## 快速开始

### 1. 环境要求

- **JDK 17**
- **Node.js** ≥ 20.19（推荐 22.12+）与 npm
- **MySQL 8.0**、**Redis 7**、**MinIO**（自行安装并运行，供后端连接）
- 访问 GitHub 若受网络限制，需自备代理

### 2. 准备基础设施（MySQL / Redis / MinIO）

后端依赖以下三项服务，请自行安装并启动：

- **MySQL 8.0**（默认 `3306`）：创建业务库后，导入建库脚本初始化表结构：

  ```bash
  mysql -u root -p <数据库名> < pet-rescue/src/main/resources/db/init/pr_init_schema.sql
  ```

- **Redis 7**（默认 `6379`）：后端默认使用 database `1`。
- **MinIO**（S3 API `9000`、控制台 `9001`）：用于对象存储，需创建桶（默认桶名 `app-files`）。

### 3. 配置后端

后端真实配置文件 `application.yaml` **不纳入版本库**（含数据库、阿里云、MinIO 等敏感信息）。请基于模板创建：

```bash
cd pet-rescue/src/main/resources
cp application.yaml.example application.yaml
```

然后按本地环境填写数据库账号密码、MinIO 密钥、（如启用）阿里云验证码密钥。模板中的密钥项支持环境变量注入，例如：

```
DB_PASSWORD=...
ALIYUN_ACCESS_KEY_ID=...
ALIYUN_ACCESS_KEY_SECRET=...
MINIO_SECRET_KEY=...
```

> ⚠️ 请确保 `application.yaml` 中的数据库名、账号、密码与你实际创建的 MySQL 库一致（后端配置默认库名为 `pet-rescue`），并与[准备基础设施](#2-准备基础设施-mysql--redis--minio)中导入脚本时使用的库对齐。

### 4. 运行后端

```bash
cd pet-rescue
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

启动后：

- API 基地址：`http://localhost:8080/api`
- Swagger UI：`http://localhost:8080/api/swagger-ui.html`
- Actuator 健康检查：`http://localhost:8080/api/actuator/health`

### 5. 运行三个前端

每个前端独立安装依赖并启动（首次用 `npm ci` 按 lockfile 安装）：

```bash
# 用户端
cd pet-rescue-mb && npm ci && npm run dev

# 机构管理端
cd pet-rescue-admin && npm ci && npm run dev

# 平台运营端
cd pet-rescue-platform && npm ci && npm run dev
```

用户端与机构管理端通过各自 `.env` 中的 `VITE_API_BASE_URL`（默认 `http://localhost:8080/api`）访问后端；平台运营端当前在 `src/utils/request.ts` 中直接写死了后端基地址 `http://localhost:8080/api`（无 `.env`），如后端地址不同需在该文件中修改。

---

## 端口一览

| 服务 | 端口 | 说明 |
|------|------|------|
| 后端 API | `8080` | context-path `/api` |
| MySQL | `3306` | |
| Redis | `6379` | database 1 |
| MinIO API | `9000` | S3 兼容接口 |
| MinIO 控制台 | `9001` | Web 管理界面 |
| pet-rescue-mb | `5173` | Vite 默认端口（未固定，被占用时自动顺延） |
| pet-rescue-admin | `5175` | `strictPort: true`（固定） |
| pet-rescue-platform | `5176` | |

> 后端 WebSocket 允许来源默认为 `http://localhost:5173`、`5174`、`5175`。若前端实际端口不同（如 platform 的 `5176`，或 mb 被顺延），需要在 `application.yaml` 的 `pet-rescue.websocket.allowed-origins` 中补充对应来源，否则 WebSocket 握手会被拒绝。

---

## 配置与密钥管理

- **后端敏感配置**：`application.yaml` 已在根 `.gitignore` 中忽略，仓库仅保留脱敏模板 `application.yaml.example`。切勿把真实密钥提交到版本库。
- **前端配置**：用户端 / 机构管理端各有 `.env`，仅包含 API 基地址与阿里云验证码 `scene-id` / `prefix`（前端公开配置），随仓库提交；平台运营端未使用 `.env`，后端基地址写死在 `src/utils/request.ts` 中。
- **涉及的密钥类别**：MySQL 密码、阿里云验证码 AccessKey、MinIO AccessKey/SecretKey、Sa-Token（运行时生成）。
- 生产环境务必替换 MinIO 默认账号 `minioadmin`、数据库弱口令，并避免使用通配 CORS / WebSocket 来源。

---

## 数据库

- 表统一以 `pr_` 前缀命名；时间戳字段统一为 `created_at` / `updated_at`。
- 不使用物理外键，通过唯一约束 + 索引 + 业务代码维护一致性。
- 建库脚本：`pet-rescue/src/main/resources/db/init/pr_init_schema.sql`（幂等，需手动导入 MySQL）。
- MyBatis 映射 XML：`pet-rescue/src/main/resources/mapper/`。

---

## 对象存储 MinIO

- 单桶模式，默认桶名 `app-files`，通过预签名 URL 上传 / 访问（默认有效期 3600 秒）。
- 按业务模块限制文件类型与大小（头像、动物图片 / 视频、聊天附件、组织证明、合同、发票等），详见 `application.yaml.example` 的 `minio.allowed-types` 与 `minio.size-limit-mb`。
- 本地 MinIO 数据目录不纳入版本库。

---

## 测试

后端使用 Spring Boot Test / JUnit 5，测试类以 `Test` 结尾，覆盖服务逻辑、算法（推荐评分器）、契约与异常约定等：

```bash
cd pet-rescue
./mvnw test                   # Windows: .\mvnw.cmd test
```

前端没有单元测试运行器，最低验证手段为类型检查 + 构建（见下）。

---

## 构建与打包

```bash
# 后端：打成可执行 JAR
cd pet-rescue
./mvnw clean package          # 产物在 target/

# 前端：类型检查 + 生产构建（产物在 dist/）
cd pet-rescue-mb && npm run build
cd pet-rescue-admin && npm run build
cd pet-rescue-platform && npm run build
```

---

## 开发约定

摘自 [`AGENTS.md`](./AGENTS.md)：

- **缩进**：Java 四空格；Vue / TypeScript 两空格。
- **Java 命名**：包名小写；类名 PascalCase，按职责加后缀 `Controller` / `Service` / `Entity` / `Req` / `Resp`；代码归属所在领域模块，`common` 仅放共享能力。
- **前端命名**：组件 PascalCase；组合式函数 `useXxx`；API 函数 camelCase 且以 `Api` 结尾；沿用现有的带分号 TS 风格。
- **提交信息**：偏好 Conventional Commits 前缀（尤以 `feat:` 为主），中英文简洁摘要，例如 `fix: prevent duplicate adoption review`。
- **架构底线**：后端保持模块化单体；保留 RBAC 用户-角色映射；表前缀 `pr_`；时间戳 `created_at` / `updated_at`；不提交任何凭据与密钥；生产环境不使用通配 CORS / WebSocket 来源。

---

## 常见问题

**Q：前端页面能打开但接口全部 401 / 报错？**
确认后端已启动且 `application.yaml` 数据库连接正确，前端 `.env` 的 `VITE_API_BASE_URL` 指向 `http://localhost:8080/api`。

**Q：在线咨询（WebSocket）连不上？**
检查前端实际运行端口是否在后端 `pet-rescue.websocket.allowed-origins` 白名单内，需要时补充来源后重启后端。

**Q：后端连不上数据库？**
多半是库名 / 账号 / 密码不一致（见[配置后端](#3-配置后端)的注意事项），让 `application.yaml` 与你实际创建的 MySQL 库、账号对齐即可。

**Q：文件上传失败？**
确认 MinIO 已启动、`application.yaml` 中的 endpoint 与密钥正确，且上传的文件类型 / 大小在对应模块的限制范围内。

---

> 三个前端与后端历史此前分散在独立仓库，现已合并到本 monorepo 统一管理。如需分别部署，各子目录可独立构建、独立发布。
