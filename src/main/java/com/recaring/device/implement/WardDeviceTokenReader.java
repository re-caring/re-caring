package com.recaring.device.implement;

import com.recaring.device.dataaccess.repository.WardDeviceTokenRepository;
import com.recaring.device.vo.DeviceTokenHash;
import com.recaring.support.exception.AppException;
import com.recaring.support.exception.ErrorType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class WardDeviceTokenReader {

    private static final String KEY_PREFIX = "deviceToken:";
    private static final Duration TTL = Duration.ofDays(30);

    private final WardDeviceTokenRepository wardDeviceTokenRepository;
    private final StringRedisTemplate stringRedisTemplate;

    public String getByToken(String rawToken) {
        DeviceTokenHash tokenHash = DeviceTokenHash.of(rawToken);
        String cacheKey = KEY_PREFIX + tokenHash.value();

        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return cached;
        }

        String wardKey = wardDeviceTokenRepository.findByTokenHash(tokenHash.value())
                .map(entity -> entity.getWardKey())
                .orElseThrow(() -> new AppException(ErrorType.INVALID_DEVICE_TOKEN));

        stringRedisTemplate.opsForValue().set(cacheKey, wardKey, TTL);
        return wardKey;
    }

    public void evict(DeviceTokenHash tokenHash) {
        stringRedisTemplate.delete(KEY_PREFIX + tokenHash.value());
    }
}
