# 多链互联中继系统可视化控制台

一个面向团队协作的跨链 Relayer 可视化项目，提供 **全局概览、单条消息追踪、跨链热力分析** 三类核心视图，帮助成员快速理解当前多链接入状态、消息生命周期和跨链流量分布。

## 这是什么项目

这个仓库是一个前后端分离的演示/分析平台：

- **前端**：基于 `Vue 3 + Vite + Element Plus + ECharts`，负责可视化展示
- **后端**：基于 `Spring Boot + MyBatis + MySQL`，负责聚合 Relayer 相关数据并提供 API
- **数据来源**：优先读取整理后的生命周期分析表；若分析表为空，会自动回退到归档表、消息池和 ACL 数据

适合以下场景：

- 项目组内部快速了解系统结构与当前进度
- 演示 Relayer 的跨链消息处理流程
- 对接真实数据库后观察链路、消息、组件状态

## 核心能力

| 页面 | 路由 | 作用 |
| --- | --- | --- |
| 全局概览 | `/overview` | 展示链接入情况、组件状态、拓扑关系、核心 KPI、实时消息流 |
| 消息追踪 | `/trace/:messageId?` | 按 `messageId / ucpId / messageKey` 查看单条消息的生命周期 |
| 统计热力图 | `/analytics` | 按链级 / 域名级 / 应用级统计跨链路径、成功率、时延和 Sankey 流向 |

## 系统架构

```mermaid
flowchart LR
    A["Relayer MySQL 数据库"] --> B["Spring Boot 后端 API"]
    B --> C["Vue 3 可视化前端"]

    A --> D["生命周期宽表"]
    A --> E["归档消息表 / 消息池 / ACL"]

    D --> B
    E --> B
```

后端当前暴露的核心接口：

- `GET /api/overview/summary`
- `GET /api/overview/topology`
- `GET /api/overview/live-feed`
- `GET /api/trace/{messageId}`
- `GET /api/analytics/heatmap`
- `GET /api/system/status`

## 仓库结构

```text
.
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/...       # Controller / Service / Mapper
│   └── src/main/resources/     # application.yml 与 MyBatis XML
├── frontend/                   # Vue 3 前端
│   ├── src/api/                # 接口请求封装
│   ├── src/pages/              # 三个主页面
│   ├── src/components/         # 图表与业务组件
│   └── .env.mock/.env.live     # 前端运行模式
├── sql/                        # 分析宽表与统计表初始化 SQL
├── scripts/                    # 数据库结构探索脚本
└── out/                        # 数据结构分析产物
```

## 技术栈

### 前端

- `Vue 3`
- `Vite`
- `TypeScript`
- `Element Plus`
- `ECharts / vue-echarts`
- `Vue Router`

### 后端

- `Java 17`
- `Spring Boot 3.3.3`
- `MyBatis`
- `MySQL`
- `Maven`

## 数据读取逻辑

为了尽量在“真实数据不完整”的情况下也能展示页面，后端实现了分层回退：

1. **优先**读取整理后的分析表  
   - `relayer_message_lifecycle`
   - `relayer_message_stage_event`
   - `relayer_analytics_hourly`
2. 如果分析表为空，则回退到归档与原始业务表  
   - `sdp_msg_archive`
   - `auth_msg_archive`
   - `ucp_pool`
   - `sdp_msg_pool`
3. 如果仍然不足，则进一步回退到关系类数据  
   - `cross_chain_msg_acl`
   - `domain_cert`
   - `tpbta`
   - `plugin_server_objects`
   - `ptc_service`

这意味着：**即使生命周期宽表还未完全灌数，页面依然可以展示基础拓扑、部分消息追踪和热力分析。**

## 快速开始

### 方式一：只跑前端演示模式

适合给组内同学快速看 UI，不依赖后端和数据库。

```bash
cd frontend
npm install
npm run dev:mock
```

访问：`http://127.0.0.1:5173`

### 方式二：连接真实后端与数据库

适合联调或展示真实 Relayer 数据。

#### 1）准备环境

- `Java 17`
- `Maven 3.9+`
- `Node.js 18+`
- `npm`
- `MySQL 8.x`
- 已存在的 `relayer` 数据库

#### 2）初始化分析表

如果你希望使用生命周期追踪和热力分析的增强能力，先执行：

```bash
mysql -h127.0.0.1 -P3306 -uroot -p relayer < sql/relayer_demo_analytics.sql
```

#### 3）启动后端

```bash
cd backend
export RELAYER_DB_HOST=127.0.0.1
export RELAYER_DB_PORT=3306
export RELAYER_DB_NAME=relayer
export RELAYER_DB_USER=root
export RELAYER_DB_PASSWORD=你的数据库密码
mvn spring-boot:run
```

默认后端地址：`http://127.0.0.1:18081`

#### 4）启动前端

```bash
cd frontend
npm install
npm run dev:live
```

前端会通过 Vite 代理把 `/api` 请求转发到 `VITE_BACKEND_TARGET`，默认目标是 `http://127.0.0.1:18081`。

## 配置说明

### 后端环境变量

后端配置文件位于 `backend/src/main/resources/application.yml`。

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `18081` | 后端服务端口 |
| `RELAYER_DB_HOST` | `127.0.0.1` | MySQL 地址 |
| `RELAYER_DB_PORT` | `3306` | MySQL 端口 |
| `RELAYER_DB_NAME` | `relayer` | 数据库名 |
| `RELAYER_DB_USER` | `root` | 数据库用户名 |
| `RELAYER_DB_PASSWORD` | `change_me` | 数据库密码 |
| `RELAYER_ADMIN_HOST` | `127.0.0.1` | Relayer Admin 地址 |
| `RELAYER_ADMIN_PORT` | `8088` | Relayer Admin 端口 |
| `ETHEREUM_RPC` | `127.0.0.1:32002` | 默认链 RPC |

### 前端模式

前端有两种模式：

- `frontend/.env.mock`：演示模式，页面使用本地 mock 数据
- `frontend/.env.live`：真实模式，页面请求真实后端 API

常用命令：

```bash
cd frontend
npm run dev:mock
npm run dev:live
npm run build
```

## 页面说明

### 1. 全局概览

用于回答“系统现在是什么状态”：

- 已接入多少条物理链、多少个逻辑域名
- 插件服务、PTC、Relayer 是否在线
- 域名与物理链的拓扑关系
- 当前消息量、成功率、处理中数量、平均时延
- 最近消息流转记录

### 2. 消息追踪

用于回答“某一条消息现在走到哪一步了”：

- 支持按 `messageId`、`ucpId`、`messageKey` 查询
- 展示源链发起、Relayer 捕获、统一证明构建、PTC 验证、目标链执行等阶段
- 在生命周期宽表为空时，会自动回退到归档表和 ACL 信息拼装追踪结果

### 3. 统计热力图

用于回答“跨链流量主要发生在哪些路径上”：

- 支持链级 / 域名级 / 应用级视图
- 支持时间范围筛选
- 支持排除自环
- 展示成功率、平均时延、最近消息时间和 Sankey 流向图

## 辅助脚本与资料

- `sql/relayer_demo_analytics.sql`：创建生命周期宽表、阶段表、小时统计表、原始链事件表
- `scripts/explore_relayer_schema.py`：扫描本地 `relayer` 库，输出表结构与前端字段映射建议
- `out/schema_report.md`：当前数据库结构探索报告

## 当前已知边界

根据现有数据结构分析，以下能力可能受真实库数据完整度影响：

- `crosschain_channel` 为空时，通道“已建成”状态无法完整展示
- `bta / tpbta` 数据不足时，锚点和 lane 绑定信息会缺失
- `ucp_pool / sdp_msg_pool / auth_msg_pool` 数据不足时，实时链路细节会减少
- 生命周期宽表为空时，系统会回退展示，但精细时延与阶段信息会变少

## 适合组内成员的阅读顺序

如果是第一次接触这个项目，建议按下面顺序理解：

1. 先看本 `README`
2. 再启动前端 `mock` 模式，理解页面布局
3. 然后看 `frontend/src/pages/` 三个页面
4. 接着看 `backend/src/main/java/com/demo/relayer/controller/`
5. 最后结合 `backend/src/main/resources/mapper/xml/` 理解真实数据来源

---

如果你准备把这个仓库提交到 GitHub 项目组，建议把本 README 作为首页说明；团队成员只看这一页，就能知道：

- 项目是干什么的
- 前后端怎么启动
- 数据从哪里来
- 三个页面分别解决什么问题
- 当前真实数据接入到什么程度
