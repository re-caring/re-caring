package com.recaring.safezone.implement;

import com.recaring.safezone.dataaccess.entity.SafeZoneState;
import com.recaring.safezone.dataaccess.repository.SafeZoneStateRepository;
import com.recaring.safezone.vo.SafeZoneObservation;
import com.recaring.safezone.vo.SafeZoneTransition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SafeZoneStateManager {

    private static final String DELIMITER = ",";
    private static final String VERSION_DELIMITER = "@";

    private final SafeZoneStateRepository safeZoneStateRepository;

    @Transactional
    public Optional<SafeZoneTransition> transition(String wardMemberKey, SafeZoneObservation observation) {
        Optional<SafeZoneState> found = safeZoneStateRepository.findByWardMemberKey(wardMemberKey);
        if (found.isEmpty()) {
            safeZoneStateRepository.save(SafeZoneState.builder()
                    .wardMemberKey(wardMemberKey)
                    .safeZoneKeys(join(observation.insideKeys()))
                    .zoneVersions(joinVersions(observation.zoneVersions()))
                    .build());
            return Optional.empty();
        }

        SafeZoneState state = found.get();
        Set<String> comparableKeys = observation.keysWithSameVersion(parseVersions(state.getZoneVersions()));
        Set<String> previousKeys = retain(parse(state.getSafeZoneKeys()), comparableKeys);
        Set<String> currentKeys = observation.resolve(previousKeys, comparableKeys);
        state.replace(join(currentKeys), joinVersions(observation.zoneVersions()));
        return Optional.of(new SafeZoneTransition(previousKeys, retain(currentKeys, comparableKeys)));
    }

    @Transactional
    public void delete(String wardMemberKey) {
        safeZoneStateRepository.deleteByWardMemberKey(wardMemberKey);
    }

    private String join(Set<String> safeZoneKeys) {
        return String.join(DELIMITER, safeZoneKeys);
    }

    private String joinVersions(Map<String, String> zoneVersions) {
        return zoneVersions.entrySet().stream()
                .map(entry -> entry.getKey() + VERSION_DELIMITER + entry.getValue())
                .collect(Collectors.joining(DELIMITER));
    }

    private Map<String, String> parseVersions(String value) {
        Map<String, String> versions = new LinkedHashMap<>();
        if (value == null || value.isBlank()) {
            return versions;
        }
        for (String entry : value.split(DELIMITER)) {
            String[] keyAndVersion = entry.split(VERSION_DELIMITER, 2);
            versions.put(keyAndVersion[0], keyAndVersion[1]);
        }
        return versions;
    }

    private Set<String> retain(Set<String> keys, Set<String> comparableKeys) {
        Set<String> retained = new LinkedHashSet<>(keys);
        retained.retainAll(comparableKeys);
        return retained;
    }

    private Set<String> parse(String value) {
        if (value.isBlank()) {
            return Set.of();
        }
        return new LinkedHashSet<>(Arrays.asList(value.split(DELIMITER)));
    }
}
