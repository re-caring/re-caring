package com.recaring.location.vo;

public record BatteryEvaluation(Integer reachedThreshold, BatteryAlertState newState) {

    public static BatteryEvaluation silent(BatteryAlertState newState) {
        return new BatteryEvaluation(null, newState);
    }

    public static BatteryEvaluation alert(int reachedThreshold) {
        return new BatteryEvaluation(reachedThreshold, new BatteryAlertState(reachedThreshold));
    }

    public boolean shouldNotify() {
        return reachedThreshold != null;
    }
}
