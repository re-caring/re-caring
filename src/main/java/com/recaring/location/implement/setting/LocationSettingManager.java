package com.recaring.location.implement.setting;

import com.recaring.care.implement.CareRelationshipReader;
import com.recaring.care.vo.CaregiverInfo;
import com.recaring.location.dataaccess.entity.LocationSetting;
import com.recaring.location.dataaccess.repository.LocationSettingRepository;
import com.recaring.location.vo.LocationCollectionInterval;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LocationSettingManager {

    private final LocationSettingRepository locationSettingRepository;
    private final CareRelationshipReader careRelationshipReader;

    public LocationCollectionInterval findCollectionInterval(String wardMemberKey, String caregiverMemberKey) {
        return locationSettingRepository.findByWardMemberKeyAndCaregiverMemberKey(wardMemberKey, caregiverMemberKey)
                .map(setting -> LocationCollectionInterval.fromSeconds(setting.getCollectionIntervalSeconds()))
                .orElse(LocationCollectionInterval.DEFAULT);
    }

    public LocationCollectionInterval findDeviceCollectionInterval(String wardMemberKey) {
        Map<String, LocationCollectionInterval> intervals = locationSettingRepository
                .findAllByWardMemberKey(wardMemberKey).stream()
                .collect(Collectors.toMap(
                        LocationSetting::getCaregiverMemberKey,
                        setting -> LocationCollectionInterval.fromSeconds(setting.getCollectionIntervalSeconds())));

        return careRelationshipReader.findCaregiverInfos(wardMemberKey).stream()
                .map(CaregiverInfo::memberKey)
                .map(caregiverKey -> intervals.getOrDefault(caregiverKey, LocationCollectionInterval.DEFAULT))
                .reduce(LocationCollectionInterval::shorter)
                .orElse(LocationCollectionInterval.DEFAULT);
    }

    @Transactional
    public void deleteByRelationship(String wardMemberKey, String caregiverMemberKey) {
        locationSettingRepository.deleteByRelationship(wardMemberKey, caregiverMemberKey);
    }

    @Transactional
    public void updateCollectionInterval(
            String wardMemberKey,
            String caregiverMemberKey,
            LocationCollectionInterval interval
    ) {
        LocationSetting setting = locationSettingRepository
                .findByWardMemberKeyAndCaregiverMemberKey(wardMemberKey, caregiverMemberKey)
                .orElseGet(() -> LocationSetting.builder()
                        .wardMemberKey(wardMemberKey)
                        .caregiverMemberKey(caregiverMemberKey)
                        .collectionIntervalSeconds(interval.seconds())
                        .build());

        setting.updateCollectionIntervalSeconds(interval.seconds());
        locationSettingRepository.save(setting);
    }
}
