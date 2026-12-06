package com.recaring.location.implement.detection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.RedisStreamCommands.XClaimOptions;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.data.redis.connection.stream.PendingMessages;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnomalyPendingReclaimer {

    private static final long SWEEP_INTERVAL_MILLIS = 60 * 60 * 1000L;

    private static final Duration STARTUP_MIN_IDLE = Duration.ofSeconds(10);

    private static final Duration SWEEP_MIN_IDLE = Duration.ofMinutes(1);

    private static final int BATCH_SIZE = 20;
    private static final int MAX_PASSES = 5;

    private static final long MAX_DELIVERY_COUNT = 1L;

    private final StringRedisTemplate redisTemplate;
    private final AnomalyDetectionConsumer anomalyDetectionConsumer;

    @Async("detectionRetryExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void reclaimOnStartup() {
        reclaim(STARTUP_MIN_IDLE);
    }

    @Scheduled(fixedDelay = SWEEP_INTERVAL_MILLIS, initialDelay = SWEEP_INTERVAL_MILLIS)
    public void sweep() {
        reclaim(SWEEP_MIN_IDLE);
    }

    private void reclaim(Duration minIdle) {
        for (int pass = 1; pass <= MAX_PASSES; pass++) {
            PendingMessages pendingMessages = findPending(minIdle);
            if (pendingMessages == null || pendingMessages.isEmpty()) {
                return;
            }

            List<RecordId> reclaimTargets = new ArrayList<>();
            for (PendingMessage pendingMessage : pendingMessages) {
                if (pendingMessage.getTotalDeliveryCount() > MAX_DELIVERY_COUNT) {
                    discard(pendingMessage);
                    continue;
                }
                reclaimTargets.add(pendingMessage.getId());
            }

            if (!reclaimTargets.isEmpty()) {
                consume(claim(reclaimTargets, minIdle));
            }
            if (pendingMessages.size() < BATCH_SIZE) {
                return;
            }
        }
        log.warn("[AnomalyStream : PelReclaimHalted]: passes={} | batchSize={}", MAX_PASSES, BATCH_SIZE);
    }

    private PendingMessages findPending(Duration minIdle) {
        try {
            return redisTemplate.opsForStream().pending(
                    AnomalyStreamProperties.STREAM_KEY,
                    AnomalyStreamProperties.GROUP_NAME,
                    Range.unbounded(),
                    BATCH_SIZE,
                    minIdle);
        } catch (DataAccessException e) {
            log.warn("[AnomalyStream : PelQueryFailed]", e);
            return null;
        }
    }

    private List<MapRecord<String, String, String>> claim(List<RecordId> recordIds, Duration minIdle) {
        try {
            List<MapRecord<String, String, String>> records = redisTemplate.<String, String>opsForStream().claim(
                    AnomalyStreamProperties.STREAM_KEY,
                    AnomalyStreamProperties.GROUP_NAME,
                    AnomalyStreamProperties.CONSUMER_NAME,
                    XClaimOptions.minIdle(minIdle).ids(recordIds));
            log.info("[AnomalyStream : PelReclaimed]: requested={} | claimed={}", recordIds.size(), records.size());
            return records;
        } catch (DataAccessException e) {
            log.warn("[AnomalyStream : PelReclaimFailed]: requested={}", recordIds.size(), e);
            return List.of();
        }
    }

    private void consume(List<MapRecord<String, String, String>> records) {
        for (MapRecord<String, String, String> record : records) {
            if (record.getValue().isEmpty()) {
                acknowledge(record.getId());
                continue;
            }
            anomalyDetectionConsumer.onMessage(record);
        }
    }

    private void discard(PendingMessage pendingMessage) {
        log.error("[AnomalyStream : DeliveryLimitDiscarded]: recordId={} | deliveryCount={}",
                pendingMessage.getIdAsString(), pendingMessage.getTotalDeliveryCount());
        acknowledge(pendingMessage.getId());
    }

    private void acknowledge(RecordId recordId) {
        redisTemplate.opsForStream().acknowledge(
                AnomalyStreamProperties.STREAM_KEY, AnomalyStreamProperties.GROUP_NAME, recordId);
    }
}
