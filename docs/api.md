# API 摘要

应用启动后访问 `http://localhost:8081/swagger-ui/index.html` 查看完整 OpenAPI 页面。

| 方法 | 路径 | 登录/角色 | 说明 |
| --- | --- | --- | --- |
| POST | `/user/code` | 否 | 发送登录验证码（示例实现写入 Redis） |
| POST | `/user/login` | 否 | 手机号与验证码登录 |
| GET | `/shop/{id}` | 否 | 查询商铺详情，使用 Redis 缓存 |
| GET | `/voucher/list/{shopId}` | 否 | 查询优惠券，使用 Caffeine + Redis |
| POST | `/voucher-order/seckill/{id}` | USER | Redis Lua 资格判断并投递 Kafka |
| GET | `/voucher-order/{id}` | USER | 查询自己的订单，并被动关闭已超时订单 |
| POST | `/voucher-order/{id}/pay` | USER | 演示支付回调与关单的乐观锁竞争 |
| POST | `/shop`、`PUT /shop` | MERCHANT/ADMIN | 新增或更新商铺 |
| POST | `/voucher`、`POST /voucher/seckill` | MERCHANT/ADMIN | 新增优惠券 |
| POST | `/ai/chat` | USER | 智能客服；需启用百炼配置 |
| DELETE | `/ai/conversations/{id}` | USER | 删除 Redis 会话记忆 |

登录成功后将 token 放入请求头：`authorization: <token>`。

