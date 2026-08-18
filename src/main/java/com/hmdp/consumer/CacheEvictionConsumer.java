package com.hmdp.consumer;

import com.hmdp.message.CacheEvictionMessage;
import com.hmdp.service.CacheEvictionService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CacheEvictionConsumer {

    private final CacheEvictionService cacheEvictionService;

    @KafkaListener(topics = "${hmdp.kafka.cache-eviction-topic}", groupId = "youxiang-life-cache-eviction")
    public void evict(CacheEvictionMessage message, Acknowledgment acknowledgment) {
        cacheEvictionService.evictNow(message.getCacheKey());
        acknowledgment.acknowledge();
    }
}

