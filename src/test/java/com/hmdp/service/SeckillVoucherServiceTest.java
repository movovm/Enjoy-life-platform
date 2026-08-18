package com.hmdp.service;

import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.message.SeckillOrderMessage;
import com.hmdp.service.impl.VoucherOrderServiceImpl;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.concurrent.SettableListenableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeckillVoucherServiceTest {

    private final ISeckillVoucherService stockService = mock(ISeckillVoucherService.class);
    private final RedisIdWorker idWorker = mock(RedisIdWorker.class);
    private final RedissonClient redissonClient = mock(RedissonClient.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private VoucherOrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new VoucherOrderServiceImpl(stockService, idWorker, redissonClient, redis, kafka);
        ReflectionTestUtils.setField(service, "orderTopic", "seckill-voucher-order");
        UserDTO user = new UserDTO();
        user.setId(7L);
        user.setRole("USER");
        UserHolder.saveUser(user);
        when(idWorker.nextId("order")).thenReturn(99L);
    }

    @AfterEach
    void tearDown() {
        UserHolder.removeUser();
    }

    @Test
    void publishesQualifiedOrder() throws Exception {
        when(redis.execute(any(), anyList(), any(), any(), any())).thenReturn(0L);
        SettableListenableFuture<SendResult<String, Object>> future = new SettableListenableFuture<>();
        future.set(null);
        when(kafka.send(eq("seckill-voucher-order"), eq("99"), any(SeckillOrderMessage.class)))
                .thenReturn(future);

        Result result = service.seckillVoucher(3L);

        assertTrue(result.getSuccess());
        assertEquals(99L, result.getData());
        verify(kafka).send(eq("seckill-voucher-order"), eq("99"), any(SeckillOrderMessage.class));
    }

    @Test
    void compensatesRedisWhenKafkaPublishFails() {
        when(redis.execute(any(), anyList(), any(), any(), any()))
                .thenReturn(0L)
                .thenReturn(1L);
        SettableListenableFuture<SendResult<String, Object>> future = new SettableListenableFuture<>();
        future.setException(new IllegalStateException("broker unavailable"));
        when(kafka.send(eq("seckill-voucher-order"), eq("99"), any(SeckillOrderMessage.class)))
                .thenReturn(future);

        Result result = service.seckillVoucher(3L);

        assertFalse(result.getSuccess());
        assertEquals("下单请求未提交，请重试", result.getErrorMsg());
    }
}
