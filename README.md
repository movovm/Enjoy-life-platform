# 优享生活

一个面向本地生活服务场景的 Spring Boot 后端项目，覆盖商铺查询、优惠券秒杀、订单流转、多级缓存、权限控制和可选的 AI 客服。项目从公开的黑马点评教学项目出发，重点补充了可运行的工程化改造，而不是只保留教程中的演示代码。

> 项目来源与改造边界见 [NOTICE.md](NOTICE.md)。压测数字来自原简历记录，复现限制见 [docs/benchmark.md](docs/benchmark.md)。

## 核心能力

| 模块 | 实现 |
| --- | --- |
| 高并发秒杀 | Redis Lua 原子资格校验、Kafka 异步落库、`acks=all`、手动 ACK、固定退避重试、DLT 补偿 |
| 一人一单与防超卖 | Redis Set + 库存预扣、数据库唯一索引、条件更新、消费者幂等 |
| 多级缓存 | Caffeine L1 + Redis L2 + MySQL 回源，空值缓存、逻辑过期、TTL 兜底 |
| 缓存一致性 | 更新数据库后失效缓存；失败时由 Kafka 重试补偿 |
| 订单流转 | Spring Task 超时关单，查询时被动关单，支付/关单通过状态条件做乐观锁竞争 |
| 稳定性 | AOP + Redis Lua 滑动窗口限流、参数校验、分层全局异常、结构化审计日志 |
| 权限 | USER / MERCHANT / ADMIN 角色注解校验，Redis token 会话 |
| AI 客服 | LangChain4j 接入阿里云百炼兼容接口，Redis 会话记忆，Function Calling 查询和预约 |

## 架构

```mermaid
flowchart LR
    Client[客户端] --> API[Spring Boot]
    API --> Cache[Caffeine + Redis]
    Cache --> DB[(MySQL)]
    API --> Lua[Redis Lua]
    Lua --> MQ[Kafka]
    MQ --> Worker[幂等订单消费者]
    Worker --> DB
    API --> LLM[LangChain4j / 百炼]
    LLM --> Tools[商家・优惠券・预约工具]
```

更完整的调用链和一致性说明见 [docs/architecture.md](docs/architecture.md)。

## 快速启动

要求：JDK 17、Docker Desktop。项目使用项目级 Maven 配置，不依赖本机损坏或过期的镜像设置。

```bash
# 1. 启动 MySQL、Redis、Kafka
docker compose up -d mysql redis kafka

# 2. 编译并运行
mvn test
mvn spring-boot:run
```

也可以一次构建并运行完整容器栈：

```bash
docker compose --profile app up --build
```

启动后访问：

- Swagger UI: `http://localhost:8081/swagger-ui/index.html`
- 健康检查: `http://localhost:8081/actuator/health`
- 示例秒杀券: `voucherId=2`，初始库存 200

完整容器模式会返回本地验证码，方便演示。直接运行应用时默认不返回验证码；如需本地调试，可设置 `RETURN_VERIFICATION_CODE=true`。不要在公网环境开启该选项。

## AI 客服

AI 默认关闭，关闭时项目仍可完整启动。启用阿里云百炼兼容模型：

```bash
set AI_ENABLED=true
set DASHSCOPE_API_KEY=your-key
mvn spring-boot:run
```

Linux/macOS 使用对应的 `export`。会话记忆按用户与会话编号隔离，保存在 Redis 中 1 天；模型只能调用四个受控工具，预约写入前仍由 Java 做业务校验。

## 验证

```bash
mvn test                       # 默认单元测试，不要求外部服务
mvn clean package             # 完整构建
mvn -Pintegration-tests -Dgroups=integration test # 手工基础设施实验，需要本地依赖
```

默认 CI 会执行单元测试和打包。API 摘要见 [docs/api.md](docs/api.md)，环境变量模板见 [.env.example](.env.example)。

## 目录

```text
src/main/java/com/hmdp/
├── ai/          # LangChain4j assistant、Redis memory、tools
├── audit/       # 关键操作审计切面
├── consumer/    # Kafka 订单与缓存补偿消费者
├── limiter/     # 滑动窗口限流注解、切面
├── security/    # 角色注解与鉴权切面
├── service/     # 业务服务、缓存和一致性处理
└── job/         # 超时订单关闭任务
```

## 说明

支付接口用于展示“支付回调与超时关单竞争”的状态机处理，并未接入真实第三方支付渠道。生产化还需要补充支付签名校验、可观测性平台、密钥管理、容量评估和完整集成测试。
