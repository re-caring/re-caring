package com.recaring.config.infra;

import com.recaring.location.implement.detection.AnomalyDetectionConsumer;
import com.recaring.location.implement.detection.AnomalyStreamErrorHandler;
import com.recaring.location.implement.detection.AnomalyStreamMetrics;
import com.recaring.location.implement.detection.AnomalyStreamProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamReadRequest;
import org.springframework.data.redis.stream.Subscription;

import java.time.Duration;

@Slf4j
@Configuration
public class RedisStreamConfig {

    private static final Duration POLL_TIMEOUT = Duration.ofSeconds(2);

    @Bean(destroyMethod = "stop")
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> anomalyStreamContainer(
            RedisConnectionFactory connectionFactory,
            StringRedisTemplate redisTemplate,
            AnomalyDetectionConsumer anomalyDetectionConsumer,
            AnomalyStreamErrorHandler anomalyStreamErrorHandler,
            AnomalyStreamMetrics anomalyStreamMetrics
    ) {
        createGroupIfAbsent(redisTemplate);

        StreamMessageListenerContainer<String, MapRecord<String, String, String>> container =
                StreamMessageListenerContainer.create(
                        connectionFactory,
                        StreamMessageListenerContainerOptions.builder()
                                .pollTimeout(POLL_TIMEOUT)
                                .build());

        Subscription subscription = container.register(anomalyReadRequest(anomalyStreamErrorHandler), anomalyDetectionConsumer);
        anomalyStreamMetrics.bind(subscription);

        container.start();
        return container;
    }

    private StreamReadRequest<String> anomalyReadRequest(AnomalyStreamErrorHandler anomalyStreamErrorHandler) {
        return StreamReadRequest
                .builder(StreamOffset.create(AnomalyStreamProperties.STREAM_KEY, ReadOffset.lastConsumed()))
                .consumer(Consumer.from(AnomalyStreamProperties.GROUP_NAME, AnomalyStreamProperties.CONSUMER_NAME))
                .autoAcknowledge(false)
                .cancelOnError(throwable -> false)
                .errorHandler(anomalyStreamErrorHandler)
                .build();
    }

    private void createGroupIfAbsent(StringRedisTemplate redisTemplate) {
        try {
            redisTemplate.opsForStream().createGroup(
                    AnomalyStreamProperties.STREAM_KEY, AnomalyStreamProperties.GROUP_NAME);
            log.info("[AnomalyStream : ConsumerGroupCreated]: group={}", AnomalyStreamProperties.GROUP_NAME);
        } catch (DataAccessException e) {
            if (isGroupAlreadyExists(e)) {
                log.info("[AnomalyStream : ConsumerGroupExists]: group={}", AnomalyStreamProperties.GROUP_NAME);
                return;
            }
            log.error("[AnomalyStream : ConsumerGroupCreateFailed]: group={}",
                    AnomalyStreamProperties.GROUP_NAME, e);
        }
    }

    private boolean isGroupAlreadyExists(DataAccessException e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null && cause.getMessage().contains("BUSYGROUP")) {
                return true;
            }
        }
        return false;
    }
}
