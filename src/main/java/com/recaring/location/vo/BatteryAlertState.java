package com.recaring.location.vo;

public record BatteryAlertState(Integer lastNotifiedThreshold) {

    public static BatteryAlertState empty() {
        return new BatteryAlertState(null);
    }
}
