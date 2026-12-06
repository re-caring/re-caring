package com.recaring.location.vo;

import java.util.Arrays;
import java.util.Optional;

public enum DetectionType {

    SPEED_ANOMALY("빠른 이동 알림"),
    WANDERING("배회 알림"),
    ABNORMAL_DWELLING("장시간 정지 알림"),
    ROUTE_DEVIATION("낯선 장소 알림"),
    TIME_ANOMALY("시간대 이상 알림");

    private final String notificationTitle;

    DetectionType(String notificationTitle) {
        this.notificationTitle = notificationTitle;
    }

    public String notificationTitle() {
        return notificationTitle;
    }

    public static Optional<DetectionType> find(String value) {
        return Arrays.stream(values())
                .filter(type -> type.name().equals(value))
                .findFirst();
    }
}
