# CS 饰品交易与行情分析平台

面向 CSGO 饰品第三方交易市场的库存与交易分析平台，提供饰品库存管理、交易记录、行情数据采集、盈亏分析、会员支付、开放 API 以及智能体接入能力，帮助用户快速了解库存状况、掌握市场趋势，并查看交易账单与累计盈亏。

> 项目当前以个人学习与实践为主，代码持续迭代中。欢迎提交 Issue 或 Pull Request，共同完善功能。

## 功能特性

### 交易与资产管理

- 饰品目录、类型及库存管理
- 饰品买入、卖出及批量交易
- 交易记录查询、筛选与分页
- 按平台手续费计算实际盈亏和收益率
- 库存估值、资产概览及账单统计
- 交易流水、收益分布和库存数据可视化

### 行情数据与采集

- 支持多来源第三方行情接口接入
- 基于策略模式封装不同数据源和接口类型
- 使用 Python、Playwright 编写数据爬取与解析脚本
- 支持饰品价格、行情及多周期 K 线数据采集
- 支持全量同步、增量更新和定时同步
- 通过任务队列、后台消费者和限流机制处理外部接口调用
- 提供第三方接口健康探测和调用状态管理

### 用户、权限与开放平台

- 基于 JWT 的用户身份认证
- 基于 RBAC 的用户、角色、权限管理
- 通过权限注解和 AOP 实现接口级访问控制
- 开放 API Token 管理
- IP 白名单和接口调用限流
- API 调用日志及执行结果追踪
- 智能体接入相关能力和接口支持

### 会员与支付

- 会员套餐和订阅管理
- 会员额度及兑换码管理
- 支付订单创建和支付回调处理
- 退款申请、退款结算及异常处理
- 支付订单定时对账
- 支付渠道敏感配置加密保护

### 后台运维

- 行情同步、价格刷新、统计快照等定时任务
- 后台任务配置和运行状态管理
- 基于 Spring AOP 的操作日志与认证日志
- 全局异常处理和统一接口响应
- Redis 缓存支持
- OpenAPI/Knife4j 接口文档
- Docker 及 Docker Compose 部署支持

## 技术栈

### 后端

- Java 17
- Spring Boot 3.2
- Spring Security、JWT
- MyBatis-Plus、MyBatis XML
- MySQL 8
- Redis
- Spring AOP
- Hutool、Lombok
- Knife4j / OpenAPI
- Maven

### 前端

- Vue 3
- TypeScript
- Vite
- Ant Design Vue
- Axios
- ECharts
- Vue Router
- KLineCharts

### 数据采集与部署

- Python
- Playwright
- Docker
- Docker Compose
- Nginx

## 系统架构

```text
┌──────────────────────────────────────────────┐
│                 Vue 3 前端应用                │
│  交易管理｜库存分析｜行情图表｜后台管理｜开放平台 │
└──────────────────────┬───────────────────────┘
                       │ RESTful API
┌──────────────────────▼───────────────────────┐
│              Spring Boot 后端服务             │
│ Controller → Service → Mapper → MySQL         │
│ JWT/RBAC｜会员支付｜任务调度｜操作审计         │
└───────────┬──────────────────┬───────────────┘
            │                  │
     ┌──────▼──────┐    ┌──────▼──────────────┐
     │ Redis 缓存   │    │ 第三方数据采集服务   │
     └─────────────┘    │ Python/Playwright    │
                        └─────────────────────┘
```

后端按照 Controller、Service、Mapper、Entity、DTO、VO 分层组织业务代码。第三方接口通过策略模式进行适配，数据采集任务通过队列和后台消费者异步处理，定时任务负责行情同步、统计刷新、接口探测和支付对账等周期性工作。

## 目录结构

```text
item-record/
├── backend/                         # Spring Boot 后端
│   ├── src/main/java/com/csgo/trading/
│   │   ├── controller/              # REST 接口
│   │   ├── service/                 # 业务接口与实现
│   │   ├── mapper/                  # 数据访问层
│   │   ├── entity/                  # 数据库实体
│   │   ├── dto/                     # 请求对象
│   │   ├── vo/                      # 响应对象
│   │   ├── client/                  # 第三方接口客户端与策略
│   │   ├── security/                # 认证与鉴权
│   │   ├── job/                     # 定时任务
│   │   ├── aspect/                  # AOP 日志与权限能力
│   │   └── config/                  # 系统配置
│   ├── src/main/resources/          # 配置、Mapper XML、数据库脚本
│   └── pom.xml
├── frontend/                        # Vue 3 前端
│   ├── src/api/                     # API 请求模块
│   ├── src/views/                   # 页面
│   ├── src/components/              # 通用组件
│   ├── src/router/                  # 路由配置
│   └── package.json
├── scripts/                         # 数据采集、校验与部署脚本
├── doc/                             # 项目设计和接口文档
└── README.md
```

## 环境要求

- JDK 17+
- Maven 3.6+
- Node.js 16+
- MySQL 8.0+
- Redis 6+
- Python 3.10+（仅在使用数据采集脚本时需要）
- Docker 与 Docker Compose（可选）

## 本地运行

### 1. 初始化数据库

创建数据库后，按照 `backend/src/main/resources/sql/00_README_执行顺序.txt` 中的顺序执行数据库脚本。也可以根据实际部署情况执行 `backend/src/main/resources/schema.sql` 及对应模块的迁移脚本。

### 2. 配置后端

复制或修改 `backend/src/main/resources/application.yml`，配置 MySQL、Redis、JWT、邮件、支付和第三方接口等参数。

请勿将真实密码、支付密钥、JWT 密钥或第三方 API Token 提交到公开仓库。建议通过环境变量、外部配置文件或部署平台的 Secret 管理功能注入敏感配置。

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端默认运行在 `http://localhost:8080`，实际端口以配置文件为准。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端开发服务器默认运行在 Vite 配置的端口，实际地址以终端输出为准。

构建生产版本：

```bash
npm run build
```

### 5. 启动数据采集服务（可选）

数据采集相关代码位于 `scripts/` 目录。不同采集服务的依赖和启动方式可能不同，请先阅读对应目录下的 `requirements`、`Dockerfile` 和部署脚本，再按目标环境启动。

## 核心业务规则

交易卖出后的实际盈亏计算规则为：

```text
实际盈亏 = 卖出价格 × (1 - 平台服务费率) - 买入价格
收益率 = 实际盈亏 ÷ 买入价格 × 100%
```

金额字段使用数据库精确数值类型保存，批量交易及关联库存状态更新使用事务保证数据一致性。

## API 文档

项目集成 Knife4j/OpenAPI。服务启动后，可根据配置访问：

```text
http://localhost:8080/doc.html
```

具体地址以 `application.yml` 中的上下文路径和文档配置为准。

## 安全说明

本项目涉及支付、第三方接口和用户认证功能，部署前请务必：

- 修改默认数据库、Redis 和管理账号配置
- 使用安全随机值设置 JWT 密钥
- 将支付密钥、API Token 等敏感信息放在环境变量或外部 Secret 中
- 检查 `data/`、日志和本地配置文件，避免提交敏感数据
- 为生产环境配置 HTTPS、数据库访问控制和 Redis 访问密码
- 根据第三方平台规则合理设置请求频率，遵守目标平台的服务条款

## 开源协议

本项目基于 [MIT License](./LICENSE) 开源。你可以在遵守协议条款的前提下自由使用、复制、修改、合并、发布、分发和再授权本项目代码。

第三方依赖、第三方平台接口、数据资源及相关服务可能适用其自身的许可或服务条款，使用时请分别遵守相应规定。

## 免责声明

本项目仅用于技术学习、个人资产记录和数据分析实践，不构成投资建议，也不保证第三方行情数据的完整性、准确性或实时性。使用第三方平台接口和数据采集功能时，请遵守相关平台的服务协议、访问规则及适用法律法规。

## 贡献

欢迎通过以下方式参与项目：

- 提交 Issue 反馈问题或提出功能建议
- 提交 Pull Request 改进代码和文档
- 补充测试、部署说明或数据采集适配能力

提交代码前请确认未包含账号密码、支付密钥、API Token、个人数据及其他敏感信息。
