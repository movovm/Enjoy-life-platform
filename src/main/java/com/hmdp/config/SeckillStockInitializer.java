package com.hmdp.config;

import com.hmdp.entity.SeckillVoucher;
import com.hmdp.service.ISeckillVoucherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

import static com.hmdp.utils.RedisConstants.SECKILL_STOCK_KEY;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "hmdp.seckill", name = "initialize-stock", havingValue = "true", matchIfMissing = true)
public class SeckillStockInitializer implements ApplicationRunner {

    private final ISeckillVoucherService voucherService;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void run(ApplicationArguments args) {
        LocalDateTime now = LocalDateTime.now();
        for (SeckillVoucher voucher : voucherService.list()) {
            if (voucher.getBeginTime() != null && voucher.getEndTime() != null
                    && !now.isBefore(voucher.getBeginTime()) && now.isBefore(voucher.getEndTime())) {
                stringRedisTemplate.opsForValue().setIfAbsent(
                        SECKILL_STOCK_KEY + voucher.getVoucherId(), voucher.getStock().toString());
            }
        }
        log.info("Initialized Redis stock for active seckill vouchers");
    }
}

