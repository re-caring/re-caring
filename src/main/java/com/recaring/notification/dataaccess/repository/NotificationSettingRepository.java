package com.recaring.notification.dataaccess.repository;

import com.recaring.notification.dataaccess.entity.NotificationSetting;
import com.recaring.notification.dataaccess.repository.custom.NotificationSettingRepositoryCustom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationSettingRepository extends JpaRepository<NotificationSetting, Long>,
        NotificationSettingRepositoryCustom {

    Optional<NotificationSetting> findByWardMemberKeyAndCaregiverMemberKey(String wardMemberKey, String caregiverMemberKey);

    List<NotificationSetting> findAllByWardMemberKey(String wardMemberKey);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            value = """
                    INSERT INTO notification_settings (created_at, updated_at, ward_member_key, caregiver_member_key)
                    VALUES (NOW(), NOW(), :wardMemberKey, :caregiverMemberKey)
                    ON CONFLICT (ward_member_key, caregiver_member_key) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertDefaultIfAbsent(
            @Param("wardMemberKey") String wardMemberKey,
            @Param("caregiverMemberKey") String caregiverMemberKey
    );
}
