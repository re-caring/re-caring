package com.recaring.notification.vo;

import com.recaring.support.exception.AppException;
import com.recaring.support.exception.ErrorType;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public record BatteryThresholds(List<BatteryThreshold> values) {

    public static final BatteryThresholds NONE = new BatteryThresholds(List.of());

    private static final String DELIMITER = ",";

    public BatteryThresholds {
        if (values == null) {
            values = List.of();
        }
        values = values.stream()
                .distinct()
                .sorted(Comparator.comparingInt(BatteryThreshold::percent))
                .toList();
    }

    public static BatteryThresholds ofPercents(List<Integer> percents) {
        if (percents == null || percents.isEmpty()) {
            return NONE;
        }
        return new BatteryThresholds(percents.stream().map(BatteryThreshold::new).toList());
    }

    public static BatteryThresholds parse(String storedValue) {
        if (storedValue == null || storedValue.isBlank()) {
            return NONE;
        }
        return ofPercents(Arrays.stream(storedValue.split(DELIMITER))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(BatteryThresholds::toPercent)
                .toList());
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public String format() {
        return String.join(DELIMITER, percents().stream().map(String::valueOf).toList());
    }

    public List<Integer> percents() {
        return values.stream().map(BatteryThreshold::percent).toList();
    }

    private static int toPercent(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new AppException(ErrorType.INVALID_BATTERY_THRESHOLD);
        }
    }
}
