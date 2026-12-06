package com.recaring.care.dataaccess.entity;

import com.recaring.common.entity.BaseEntity;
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
        name = "designated_avatars",
        uniqueConstraints = @UniqueConstraint(columnNames = {"owner_member_key", "ward_member_key", "target_member_key"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignatedAvatar extends BaseEntity {

    // TODO: CREATE INDEX idx_designated_avatars_ward ON designated_avatars(ward_member_key);
    // TODO: CREATE INDEX idx_designated_avatars_target ON designated_avatars(target_member_key);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "designated_avatar_id")
    private Long id;

    @Column(nullable = false)
    private String ownerMemberKey;

    @Column(nullable = false)
    private String wardMemberKey;

    @Column(nullable = false)
    private String targetMemberKey;

    @Column(nullable = false, length = 30)
    private String profileAvatarCode;

    @Builder
    public DesignatedAvatar(String ownerMemberKey, String wardMemberKey, String targetMemberKey, String profileAvatarCode) {
        this.ownerMemberKey = ownerMemberKey;
        this.wardMemberKey = wardMemberKey;
        this.targetMemberKey = targetMemberKey;
        this.profileAvatarCode = profileAvatarCode;
    }

    public void changeProfileAvatarCode(String profileAvatarCode) {
        this.profileAvatarCode = profileAvatarCode;
        update();
    }
}
