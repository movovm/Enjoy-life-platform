package com.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.domain.OrderStatus;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.mapper.VoucherOrderMapper;
import com.hmdp.message.SeckillOrderMessage;
import com.hmdp.service.ISeckillVoucherService;
import com.hmdp.service.IVoucherOrderService;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder>
        implements IVoucherOrderService {

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT = script("seckill.lua");
    private static final DefaultRedisScript<Long> COMPENSATE_SCRIPT = script("seckill_compensate.lua");
    private static final DefaultRedisScript<Long> RESTORE_STOCK_SCRIPT = script("seckill_restore_stock.lua");

    private final ISeckillVoucherService seckillVoucherService;
    private final RedisIdWorker redisIdWorker;
    private final RedissonClient redissonClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${hmdp.kafka.order-topic}")
    private String orderTopic;

    @Value("${hmdp.order.expire-minutes:15}")
    private long expireMinutes;

    private static DefaultRedisScript<Long> script(String location) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(location));
        script.setResultType(Long.class);
        return script;
    }

    @Override
    public Result seckillVoucher(Long voucherId) {
        if (voucherId == null || voucherId <= 0) {
            return Result.fail("优惠券编号不合法");
        }
        long userId = UserHolder.getUser().getId();
        long orderId = redisIdWorker.nextId("order");

        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                voucherId.toString(), Long.toString(userId), Long.toString(orderId)
        );
        if (result == null) {
            return Result.fail("秒杀服务暂时不可用");
        }
        if (result == 1L) {
            return Result.fail("库存不足");
        }
        if (result == 2L) {
            return Result.fail("请勿重复下单");
        }

        SeckillOrderMessage message = new SeckillOrderMessage(orderId, userId, voucherId);
        try {
            // Broker 确认后立即返回，数据库扣减和订单创建由消费者异步完成。
            kafkaTemplate.send(orderTopic, Long.toString(orderId), message)
                    .get(3, TimeUnit.SECONDS);
        } catch (Exception exception) {
            log.error("Failed to publish seckill order, compensating Redis, orderId={}", orderId, exception);
            compensateSeckillQualification(message);
            return Result.fail("下单请求未提交，请重试");
        }
        return Result.ok(orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createVoucherOrder(SeckillOrderMessage message) {
        RLock lock = redissonClient.getLock(
                "lock:order:" + message.getUserId() + ":" + message.getVoucherId());
        boolean locked = false;
        try {
            locked = lock.tryLock(0, 10, TimeUnit.SECONDS);
            if (!locked) {
                throw new IllegalStateException("订单正在处理，请稍后重试");
            }

            if (query().eq("id", message.getOrderId()).count() > 0
                    || query().eq("user_id", message.getUserId())
                    .eq("voucher_id", message.getVoucherId()).count() > 0) {
                log.info("Ignoring duplicated order message, orderId={}", message.getOrderId());
                return;
            }

            boolean stockUpdated = seckillVoucherService.update()
                    .setSql("stock = stock - 1")
                    .eq("voucher_id", message.getVoucherId())
                    .gt("stock", 0)
                    .update();
            if (!stockUpdated) {
                throw new IllegalStateException("数据库库存不足或库存尚未初始化");
            }

            VoucherOrder order = new VoucherOrder()
                    .setId(message.getOrderId())
                    .setUserId(message.getUserId())
                    .setVoucherId(message.getVoucherId())
                    .setStatus(OrderStatus.UNPAID)
                    .setCreateTime(LocalDateTime.now())
                    .setUpdateTime(LocalDateTime.now());
            if (!save(order)) {
                throw new IllegalStateException("订单写入失败");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("订单处理被中断", exception);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public void compensateSeckillQualification(SeckillOrderMessage message) {
        stringRedisTemplate.execute(
                COMPENSATE_SCRIPT,
                Collections.emptyList(),
                message.getVoucherId().toString(), message.getUserId().toString()
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result queryOrder(Long orderId) {
        VoucherOrder order = getById(orderId);
        if (order == null || !order.getUserId().equals(UserHolder.getUser().getId())) {
            return Result.fail("订单不存在");
        }
        if (order.getStatus() == OrderStatus.UNPAID
                && order.getCreateTime().isBefore(LocalDateTime.now().minusMinutes(expireMinutes))) {
            closeOrder(order);
            order = getById(orderId);
        }
        return Result.ok(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result payOrder(Long orderId) {
        long userId = UserHolder.getUser().getId();
        boolean paid = update()
                .set("status", OrderStatus.PAID)
                .set("pay_time", LocalDateTime.now())
                .eq("id", orderId)
                .eq("user_id", userId)
                .eq("status", OrderStatus.UNPAID)
                .update();
        if (paid) {
            return Result.ok();
        }

        VoucherOrder order = getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            return Result.fail("订单不存在");
        }
        if (order.getStatus() == OrderStatus.PAID) {
            return Result.ok();
        }
        return Result.fail("订单已关闭，无法支付");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int closeExpiredOrders(LocalDateTime expireBefore, int batchSize) {
        java.util.List<VoucherOrder> orders = query()
                .eq("status", OrderStatus.UNPAID)
                .lt("create_time", expireBefore)
                .last("LIMIT " + Math.max(1, batchSize))
                .list();
        int closed = 0;
        for (VoucherOrder order : orders) {
            if (closeOrder(order)) {
                closed++;
            }
        }
        return closed;
    }

    private boolean closeOrder(VoucherOrder order) {
        boolean closed = update()
                .set("status", OrderStatus.CANCELLED)
                .eq("id", order.getId())
                .eq("status", OrderStatus.UNPAID)
                .update();
        if (!closed) {
            return false;
        }

        boolean stockRestored = seckillVoucherService.update()
                .setSql("stock = stock + 1")
                .eq("voucher_id", order.getVoucherId())
                .update();
        if (!stockRestored) {
            throw new IllegalStateException("订单关闭后数据库库存回补失败");
        }
        stringRedisTemplate.execute(
                RESTORE_STOCK_SCRIPT,
                Collections.emptyList(),
                order.getVoucherId().toString()
        );
        return true;
    }
}
