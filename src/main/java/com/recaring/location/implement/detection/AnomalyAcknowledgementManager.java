package com.recaring.location.implement.detection;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AnomalyAcknowledgementManager {

    private static final String KEY_PREFIX = "anomaly:ack:";
    private static final String EVENT_ID = "eventId";
    private static final String ACKNOWLEDGED = "acknowledged";
    private static final Duration STATE_TTL = Duration.ofDays(1);

    private final StringRedisTemplate redisTemplate;

    public void reset(String wardKey, String eventId) {
        String key = KEY_PREFIX + wardKey;
        redisTemplate.opsForHash().putAll(key, Map.of(EVENT_ID, eventId, ACKNOWLEDGED, Boolean.FALSE.toString()));
        redisTemplate.expire(key, STATE_TTL);
    }

    public boolean acknowledge(String wardKey, String eventId) {
        String key = KEY_PREFIX + wardKey;
        Object currentEventId = redisTemplate.opsForHash().get(key, EVENT_ID);
        if (!eventId.equals(currentEventId)) {
            return false;
        }
        redisTemplate.opsForHash().put(key, ACKNOWLEDGED, Boolean.TRUE.toString());
        return true;
    }

    public boolean isAcknowledged(String wardKey) {
        Object value = redisTemplate.opsForHash().get(KEY_PREFIX + wardKey, ACKNOWLEDGED);
        return Boolean.TRUE.toString().equals(value);
    }

    public void delete(String wardKey) {
        redisTemplate.delete(KEY_PREFIX + wardKey);
    }
}
