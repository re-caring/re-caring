package com.recaring.device.implement;

import com.recaring.device.dataaccess.entity.WardDeviceToken;
import com.recaring.device.dataaccess.repository.WardDeviceTokenRepository;
import com.recaring.device.event.DeviceTokenRevokedEvent;
import com.recaring.device.vo.DeviceTokenHash;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WardDeviceTokenManager {

    private final WardDeviceTokenRepository wardDeviceTokenRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public String issueToken(String wardKey) {
        String rawToken = UUID.randomUUID().toString();
        DeviceTokenHash tokenHash = DeviceTokenHash.of(rawToken);

        wardDeviceTokenRepository.findByWardKey(wardKey)
                .ifPresentOrElse(
                        existing -> {
                            DeviceTokenHash oldTokenHash = new DeviceTokenHash(existing.getTokenHash());
                            existing.reissue(tokenHash.value());
                            eventPublisher.publishEvent(new DeviceTokenRevokedEvent(wardKey, oldTokenHash));
                        },
                        () -> wardDeviceTokenRepository.save(WardDeviceToken.builder()
                                .wardKey(wardKey)
                                .tokenHash(tokenHash.value())
                                .build())
                );

        return rawToken;
    }

    @Transactional
    public void deleteByWardKey(String wardKey) {
        wardDeviceTokenRepository.findByWardKey(wardKey)
                .map(existing -> new DeviceTokenHash(existing.getTokenHash()))
                .ifPresent(tokenHash -> {
                    wardDeviceTokenRepository.deleteByWardKey(wardKey);
                    eventPublisher.publishEvent(new DeviceTokenRevokedEvent(wardKey, tokenHash));
                });
    }
}
