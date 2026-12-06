package com.recaring.notification.vo;

public record BatteryNotificationSetting(boolean enabled, BatteryThresholds thresholds) {

    public static final BatteryNotificationSetting DEFAULT =
            new BatteryNotificationSetting(true, BatteryThresholds.NONE);

    public BatteryNotificationSetting {
        if (thresholds == null) {
            thresholds = BatteryThresholds.NONE;
        }
    }

    public boolean hasNoThreshold() {
        return thresholds.isEmpty();
    }
}
