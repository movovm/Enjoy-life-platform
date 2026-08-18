package com.hmdp.job;

import com.hmdp.service.IVoucherOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class VoucherOrderAutoCloseJob {

    private final IVoucherOrderService voucherOrderService;

    @Value("${hmdp.order.expire-minutes:15}")
    private int expireMinutes;

    @Value("${hmdp.order.close-batch-size:100}")
    private int batchSize;

    @Scheduled(fixedDelayString = "${hmdp.order.close-delay:60000}")
    public void closeExpiredOrders() {
        int closed = voucherOrderService.closeExpiredOrders(
                LocalDateTime.now().minusMinutes(expireMinutes), batchSize);
        if (closed > 0) {
            log.info("Closed {} expired voucher orders", closed);
        }
    }
}
