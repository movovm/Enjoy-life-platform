package com.hmdp.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

@Slf4j
@Configuration
public class KafkaConfig {

    @Value("${hmdp.kafka.retry-interval:1s}")
    @DurationUnit(ChronoUnit.MILLIS)
    private Duration retryInterval;

    @Value("${hmdp.kafka.max-retries:3}")
    private long maxRetries;

    @Bean
    public NewTopic seckillOrderTopic(@Value("${hmdp.kafka.order-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic cacheEvictionTopic(@Value("${hmdp.kafka.cache-eviction-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic seckillOrderDeadLetterTopic(@Value("${hmdp.kafka.order-topic}") String topic) {
        return TopicBuilder.name(topic + ".dlt").partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic cacheEvictionDeadLetterTopic(@Value("${hmdp.kafka.cache-eviction-topic}") String topic) {
        return TopicBuilder.name(topic + ".dlt").partitions(3).replicas(1).build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, exception) -> new TopicPartition(record.topic() + ".dlt", record.partition())
        );
        DefaultErrorHandler handler = new DefaultErrorHandler(
                recoverer,
                new FixedBackOff(retryInterval.toMillis(), maxRetries)
        );
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        handler.setRetryListeners((record, exception, deliveryAttempt) ->
                log.warn("Kafka consumption retry topic={}, offset={}, attempt={}",
                        record.topic(), record.offset(), deliveryAttempt, exception));
        return handler;
    }
}
