package com.recaring.location.implement.detection;

import com.recaring.location.vo.BatteryAlertState;
import com.recaring.location.vo.BatteryEvaluation;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BatteryThresholdEvaluator {

    private static final int REARM_MARGIN_PERCENT = 5;

    public BatteryEvaluation evaluate(int batteryPercent, List<Integer> thresholdPercents, Integer lastNotifiedThreshold) {
        Integer reached = findLowestReached(batteryPercent, thresholdPercents);

        if (lastNotifiedThreshold == null) {
            return reached == null
                    ? BatteryEvaluation.silent(BatteryAlertState.empty())
                    : BatteryEvaluation.alert(reached);
        }

        if (batteryPercent >= lastNotifiedThreshold + REARM_MARGIN_PERCENT) {
            return BatteryEvaluation.silent(new BatteryAlertState(reached));
        }

        if (reached == null || reached >= lastNotifiedThreshold) {
            return BatteryEvaluation.silent(new BatteryAlertState(lastNotifiedThreshold));
        }

        return BatteryEvaluation.alert(reached);
    }

    private Integer findLowestReached(int batteryPercent, List<Integer> thresholdPercents) {
        return thresholdPercents.stream()
                .filter(threshold -> batteryPercent <= threshold)
                .min(Integer::compareTo)
                .orElse(null);
    }
}
