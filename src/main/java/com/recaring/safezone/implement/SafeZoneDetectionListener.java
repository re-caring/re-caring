package com.recaring.safezone.implement;

import com.recaring.location.event.GpsSavedEvent;
import com.recaring.safezone.event.SafeZoneEnteredEvent;
import com.recaring.safezone.event.SafeZoneExitedEvent;
import com.recaring.location.vo.Gps;
import com.recaring.safezone.vo.SafeZoneObservation;
import com.recaring.safezone.vo.SafeZoneTransition;
import com.recaring.safezone.vo.SafeZoneInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static java.util.stream.Collectors.toMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class SafeZoneDetectionListener {

    private final SafeZoneReader safeZoneReader;
    private final SafeZoneStateManager safeZoneStateManager;
    private final ApplicationEventPublisher eventPublisher;

    @Async("broadcastExecutor")
    @EventListener
    public void onGpsSaved(GpsSavedEvent event) {
        String wardMemberKey = event.memberKey();
        Gps gps = event.gps();

        if (!gps.isAccurate()) {
            return;
        }

        List<SafeZoneInfo> zones = safeZoneReader.findAllByWardMemberKey(wardMemberKey);
        if (zones.isEmpty()) {
            safeZoneStateManager.delete(wardMemberKey);
            return;
        }

        Optional<SafeZoneTransition> transition =
                safeZoneStateManager.transition(wardMemberKey, SafeZoneObservation.of(zones, gps));

        if (transition.isEmpty()) {
            return;
        }
        publishTransitions(wardMemberKey, zones, transition.get(), gps);
    }

    private void publishTransitions(
            String wardMemberKey,
            List<SafeZoneInfo> zones,
            SafeZoneTransition transition,
            Gps gps
    ) {
        Map<String, SafeZoneInfo> zonesByKey = zones.stream()
                .collect(toMap(SafeZoneInfo::safeZoneKey, Function.identity()));

        for (String enteredKey : transition.enteredKeys()) {
            SafeZoneInfo zone = zonesByKey.get(enteredKey);
            log.info("[SafeZoneAlert : Entered]: wardMemberKey={} | safeZoneKey={} | zoneType={}", wardMemberKey, enteredKey, zone.type());
            eventPublisher.publishEvent(new SafeZoneEnteredEvent(
                    wardMemberKey, enteredKey, zone.name(), zone.type(), gps.latitude(), gps.longitude(), gps.occurredAt()));
        }

        for (String exitedKey : transition.exitedKeys()) {
            SafeZoneInfo zone = zonesByKey.get(exitedKey);
            if (zone == null) {
                continue;
            }
            log.info("[SafeZoneAlert : Exited]: wardMemberKey={} | safeZoneKey={} | zoneType={}", wardMemberKey, exitedKey, zone.type());
            eventPublisher.publishEvent(new SafeZoneExitedEvent(
                    wardMemberKey, exitedKey, zone.name(), zone.type(), gps.latitude(), gps.longitude(), gps.occurredAt()));
        }
    }
}
