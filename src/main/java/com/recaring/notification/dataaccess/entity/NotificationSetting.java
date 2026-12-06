package com.recaring.notification.dataaccess.entity;

import com.recaring.common.entity.BaseEntity;
import com.recaring.notification.vo.BatteryThresholds;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "notification_settings",
        uniqueConstraints = @UniqueConstraint(columnNames = {"ward_member_key", "caregiver_member_key"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationSetting extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_setting_id")
    private Long id;

    @Column(name = "ward_member_key", nullable = false)
    private String wardMemberKey;

    @Column(name = "caregiver_member_key", nullable = false)
    private String caregiverMemberKey;

    @Column(name = "safe_zone_entry_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean safeZoneEntryEnabled;

    @Column(name = "safe_zone_exit_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean safeZoneExitEnabled;

    @Column(name = "danger_zone_entry_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean dangerZoneEntryEnabled;

    @Column(name = "danger_zone_exit_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean dangerZoneExitEnabled;

    @Column(name = "route_deviation_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean routeDeviationEnabled;

    @Column(name = "speed_anomaly_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean speedAnomalyEnabled;

    @Column(name = "wandering_anomaly_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean wanderingAnomalyEnabled;

    @Column(name = "abnormal_dwelling_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean abnormalDwellingEnabled;

    @Column(name = "time_anomaly_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean timeAnomalyEnabled;

    @Column(name = "emergency_call_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean emergencyCallEnabled;

    @Column(name = "low_battery_enabled", nullable = false, columnDefinition = "boolean not null default true")
    private boolean lowBatteryEnabled;

    @Column(name = "battery_threshold_percents", nullable = false, length = 64,
            columnDefinition = "varchar(64) not null default ''")
    private String batteryThresholdPercents;

    @Builder
    public NotificationSetting(
            String wardMemberKey,
            String caregiverMemberKey,
            boolean safeZoneEntryEnabled,
            boolean safeZoneExitEnabled,
            boolean dangerZoneEntryEnabled,
            boolean dangerZoneExitEnabled,
            boolean routeDeviationEnabled,
            boolean speedAnomalyEnabled,
            boolean wanderingAnomalyEnabled,
            boolean abnormalDwellingEnabled,
            boolean timeAnomalyEnabled,
            boolean emergencyCallEnabled,
            boolean lowBatteryEnabled,
            String batteryThresholdPercents
    ) {
        this.wardMemberKey = wardMemberKey;
        this.caregiverMemberKey = caregiverMemberKey;
        this.safeZoneEntryEnabled = safeZoneEntryEnabled;
        this.safeZoneExitEnabled = safeZoneExitEnabled;
        this.dangerZoneEntryEnabled = dangerZoneEntryEnabled;
        this.dangerZoneExitEnabled = dangerZoneExitEnabled;
        this.routeDeviationEnabled = routeDeviationEnabled;
        this.speedAnomalyEnabled = speedAnomalyEnabled;
        this.wanderingAnomalyEnabled = wanderingAnomalyEnabled;
        this.abnormalDwellingEnabled = abnormalDwellingEnabled;
        this.timeAnomalyEnabled = timeAnomalyEnabled;
        this.emergencyCallEnabled = emergencyCallEnabled;
        this.lowBatteryEnabled = lowBatteryEnabled;
        this.batteryThresholdPercents = batteryThresholdPercents;
    }

    public static NotificationSetting defaultFor(String wardMemberKey, String caregiverMemberKey) {
        return NotificationSetting.builder()
                .wardMemberKey(wardMemberKey)
                .caregiverMemberKey(caregiverMemberKey)
                .safeZoneEntryEnabled(true)
                .safeZoneExitEnabled(true)
                .dangerZoneEntryEnabled(true)
                .dangerZoneExitEnabled(true)
                .routeDeviationEnabled(true)
                .speedAnomalyEnabled(true)
                .wanderingAnomalyEnabled(true)
                .abnormalDwellingEnabled(true)
                .timeAnomalyEnabled(true)
                .emergencyCallEnabled(true)
                .lowBatteryEnabled(true)
                .batteryThresholdPercents(BatteryThresholds.NONE.format())
                .build();
    }

    public void updateSafeZone(boolean entryEnabled, boolean exitEnabled) {
        this.safeZoneEntryEnabled = entryEnabled;
        this.safeZoneExitEnabled = exitEnabled;
        update();
    }

    public void updateDangerZone(boolean entryEnabled, boolean exitEnabled) {
        this.dangerZoneEntryEnabled = entryEnabled;
        this.dangerZoneExitEnabled = exitEnabled;
        update();
    }

    public void updateAnomaly(
            boolean routeDeviationEnabled,
            boolean speedAnomalyEnabled,
            boolean wanderingAnomalyEnabled,
            boolean abnormalDwellingEnabled,
            boolean timeAnomalyEnabled
    ) {
        this.routeDeviationEnabled = routeDeviationEnabled;
        this.speedAnomalyEnabled = speedAnomalyEnabled;
        this.wanderingAnomalyEnabled = wanderingAnomalyEnabled;
        this.abnormalDwellingEnabled = abnormalDwellingEnabled;
        this.timeAnomalyEnabled = timeAnomalyEnabled;
        update();
    }

    public void updateEmergencyCall(boolean enabled) {
        this.emergencyCallEnabled = enabled;
        update();
    }

    public void updateBattery(boolean lowBatteryEnabled, BatteryThresholds thresholds) {
        this.lowBatteryEnabled = lowBatteryEnabled;
        this.batteryThresholdPercents = thresholds.format();
        update();
    }
}
