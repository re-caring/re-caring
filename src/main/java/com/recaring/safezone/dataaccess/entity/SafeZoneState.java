package com.recaring.safezone.dataaccess.entity;

import com.recaring.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "safe_zone_states")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SafeZoneState extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "safe_zone_state_id")
    private Long id;

    @Column(nullable = false, unique = true)
    private String wardMemberKey;

    @Column(nullable = false, length = 2000)
    private String safeZoneKeys;

    @Column(columnDefinition = "text")
    private String zoneVersions;

    @Builder
    public SafeZoneState(String wardMemberKey, String safeZoneKeys, String zoneVersions) {
        this.wardMemberKey = wardMemberKey;
        this.safeZoneKeys = safeZoneKeys;
        this.zoneVersions = zoneVersions;
    }

    public void replace(String safeZoneKeys, String zoneVersions) {
        this.safeZoneKeys = safeZoneKeys;
        this.zoneVersions = zoneVersions;
        update();
    }
}
