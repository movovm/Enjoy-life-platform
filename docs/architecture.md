# 架构与一致性设计

```mermaid
flowchart LR
    Client[客户端] --> API[Spring Boot API]
    API --> Lua[Redis Lua 资格校验]
    Lua --> Kafka[Kafka 订单消息]
    Kafka --> Consumer[幂等消费者]
    Consumer --> MySQL[(MySQL)]
    API --> L1[Caffeine L1]
    L1 --> Redis[(Redis L2)]
    Redis --> MySQL
    API --> AI[LangChain4j]
    AI --> Bailian[阿里云百炼]
    AI --> Tools[商家/优惠券/预约工具]
```

## 秒杀链路

1. Lua 原子校验 Redis 库存与一人一单资格，并预扣库存。
2. 生产者等待 Kafka `acks=all`；发送失败时执行补偿 Lua。
3. 消费者通过订单编号和用户-优惠券唯一约束实现幂等，事务内扣减数据库库存并落单。
4. 消费失败固定退避重试，耗尽后进入 DLT；DLT 消费者回补 Redis 资格。
5. 超时关单用 `WHERE status = 1` 乐观锁更新，只有成功更新的一方回补库存，避免与支付并发时重复释放。

## 缓存链路

优惠券热点查询依次读取 Caffeine、Redis、MySQL。本地缓存设置短刷新/过期时间；Redis 设置 TTL。数据库写入后主动失效缓存，Redis 删除异常时通过 Kafka 重试补偿，TTL 作为最终兜底。

## AI 边界

AI 模块默认关闭。启用后，LangChain4j 只向模型暴露查询商家、查询优惠券、创建预约、查询预约四个工具；写入前由 Java 再次验证登录态、手机号、商家全称和预约时间。会话按 `userId:conversationId` 隔离并存入 Redis，TTL 为 1 天。

