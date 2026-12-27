package com.recaring.device.implement;

import com.recaring.device.event.DeviceTokenRevokedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceTokenCacheEvictListener {

    private final WardDeviceTokenReader wardDeviceTokenReader;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onDeviceTokenRevoked(DeviceTokenRevokedEvent event) {
        try {
            wardDeviceTokenReader.evict(event.tokenHash());
        } catch (DataAccessException e) {
            log.error("[DeviceTokenCache : EvictFailed]: wardKey={}", event.wardKey(), e);
        }
    }
}
