package com.recaring.care.dataaccess.entity;

import com.recaring.care.vo.CareRole;
import com.recaring.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "care_relationships",
        uniqueConstraints = @UniqueConstraint(columnNames = {"ward_member_key", "caregiver_member_key"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CareRelationship extends BaseEntity {

    public static final int MAX_WARD_NICKNAME_LENGTH = 20;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "care_relationship_id")
    private Long id;

    @Column(nullable = false)
    private String wardMemberKey;

    @Column(nullable = false)
    private String caregiverMemberKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CareRole careRole;

    @Column(length = MAX_WARD_NICKNAME_LENGTH)
    private String wardNickname;

    @Builder
    public CareRelationship(String wardMemberKey, String caregiverMemberKey, CareRole careRole) {
        this.wardMemberKey = wardMemberKey;
        this.caregiverMemberKey = caregiverMemberKey;
        this.careRole = careRole;
    }

    public static CareRelationship of(String wardMemberKey, String caregiverMemberKey, CareRole careRole) {
        return CareRelationship.builder()
                .wardMemberKey(wardMemberKey)
                .caregiverMemberKey(caregiverMemberKey)
                .careRole(careRole)
                .build();
    }

    public void changeWardNickname(String wardNickname) {
        this.wardNickname = wardNickname;
    }
}
