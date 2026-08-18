# AGENTS.md

## 项目概述

`youxiang-life-platform` 是本地生活服务后端，核心能力覆盖商铺、优惠券秒杀、Kafka 异步订单、多级缓存、订单状态和可选 AI 客服。

## 开发命令

- 基础设施：`docker compose up -d mysql redis kafka`
- 编译：`mvn clean compile`
- 单元测试：`mvn test`
- 本地启动：`mvn spring-boot:run`
- 完整容器：`docker compose --profile app up --build`

## 边界约束

- 秒杀链路改动必须同时验证 Redis 资格、Kafka 重试/DLT、MySQL 库存与订单幂等。
- 订单支付与关单只允许从未支付状态迁移，只有成功关单才能回补库存。
- AI 工具参数必须在 Java 侧复验，不信任模型生成的工具参数。
- 不提交 API key、token、数据库生产密码或 `.env`。

## 文档入口

- 对外说明：`README.md`、`docs/`
- AI 项目上下文：`.cursor/rules/ai-readme/`

