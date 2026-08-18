package com.hmdp.service;

import com.hmdp.message.CacheEvictionMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheEvictionService {

    private final StringRedisTemplate stringRedisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${hmdp.kafka.cache-eviction-topic}")
    private String cacheEvictionTopic;

    public void evictWithCompensation(String cacheKey) {
        try {
            evictNow(cacheKey);
        } catch (RuntimeException exception) {
            log.warn("Immediate cache eviction failed, scheduling Kafka compensation, key={}",
                    cacheKey, exception);
            kafkaTemplate.send(cacheEvictionTopic, cacheKey, new CacheEvictionMessage(cacheKey))
                    .addCallback(
                            ignored -> log.info("Cache eviction compensation queued, key={}", cacheKey),
                            error -> log.error("Cache eviction compensation could not be queued, key={}",
                                    cacheKey, error)
                    );
        }
    }

    public void evictNow(String cacheKey) {
        stringRedisTemplate.delete(cacheKey);
    }
}

