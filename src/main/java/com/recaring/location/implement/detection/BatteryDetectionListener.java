package com.recaring.location.implement.detection;

import com.recaring.location.event.BatteryThresholdAlertEvent;
import com.recaring.location.event.GpsSavedEvent;
import com.recaring.location.vo.BatteryAlertState;
import com.recaring.location.vo.BatteryEvaluation;
import com.recaring.notification.implement.setting.NotificationSettingReader;
import com.recaring.notification.vo.BatteryNotificationSetting;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class BatteryDetectionListener {

    private final NotificationSettingReader notificationSettingReader;
    private final BatteryAlertStateManager batteryAlertStateManager;
    private final BatteryThresholdEvaluator batteryThresholdEvaluator;
    private final ApplicationEventPublisher eventPublisher;

    @Async("broadcastExecutor")
    @EventListener
    public void onGpsSaved(GpsSavedEvent event) {
        Integer batteryPercent = event.gps().battery();
        if (batteryPercent == null) {
            return;
        }

        String wardKey = event.memberKey();
        Map<String, BatteryNotificationSetting> settings = notificationSettingReader.findBatterySettings(wardKey);
        if (settings.isEmpty()) {
            return;
        }

        Map<String, BatteryAlertState> states = batteryAlertStateManager.findAll(wardKey);
        Map<Integer, List<String>> recipientsByThreshold = new TreeMap<>();

        settings.forEach((caregiverKey, setting) -> {
            if (!setting.enabled()) {
                return;
            }
            if (setting.hasNoThreshold()) {
                batteryAlertStateManager.delete(wardKey, caregiverKey);
                return;
            }

            BatteryEvaluation evaluation = batteryThresholdEvaluator.evaluate(
                    batteryPercent,
                    setting.thresholds().percents(),
                    states.getOrDefault(caregiverKey, BatteryAlertState.empty()).lastNotifiedThreshold());
            batteryAlertStateManager.save(wardKey, caregiverKey, evaluation.newState());

            if (evaluation.shouldNotify()) {
                recipientsByThreshold
                        .computeIfAbsent(evaluation.reachedThreshold(), threshold -> new ArrayList<>())
                        .add(caregiverKey);
            }
        });

        recipientsByThreshold.forEach((threshold, recipientKeys) -> {
            log.info("[BatteryAlert : ThresholdReached]: wardKey={} | battery={} | threshold={} | recipients={}",
                    wardKey, batteryPercent, threshold, recipientKeys.size());
            eventPublisher.publishEvent(new BatteryThresholdAlertEvent(
                    wardKey, threshold, event.gps().occurredAt(), List.copyOf(recipientKeys)));
        });
    }
}
