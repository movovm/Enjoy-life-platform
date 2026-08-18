package com.hmdp.consumer;

import com.hmdp.message.SeckillOrderMessage;
import com.hmdp.service.IVoucherOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillVoucherConsumer {

    private final IVoucherOrderService voucherOrderService;

    @KafkaListener(topics = "${hmdp.kafka.order-topic}", groupId = "youxiang-life-order")
    public void processMessage(SeckillOrderMessage message, Acknowledgment acknowledgment) {
        voucherOrderService.createVoucherOrder(message);
        acknowledgment.acknowledge();
    }

    @KafkaListener(topics = "${hmdp.kafka.order-topic}.dlt", groupId = "youxiang-life-order-compensation")
    public void compensateDeadLetter(SeckillOrderMessage message, Acknowledgment acknowledgment) {
        log.error("Order message exhausted retries; rolling back Redis qualification, orderId={}",
                message.getOrderId());
        voucherOrderService.compensateSeckillQualification(message);
        acknowledgment.acknowledge();
    }
}
