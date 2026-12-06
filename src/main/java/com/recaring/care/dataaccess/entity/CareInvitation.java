package com.recaring.care.dataaccess.entity;

import com.recaring.care.vo.CarePartyRole;
import com.recaring.care.vo.CareRole;
import com.recaring.care.vo.NewCareInvitation;
import com.recaring.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Entity
@Table(name = "care_invitation")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CareInvitation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "care_invitation_id")
    private Long id;

    @Column(nullable = false, unique = true)
    private String requestKey;

    @Column(nullable = false)
    private String requesterMemberKey;

    @Column(nullable = false)
    private String targetMemberKey;

    @Column(nullable = false)
    private String wardMemberKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CareRole careRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CareInvitationStatus status;

    @Builder
    public CareInvitation(String requesterMemberKey, String targetMemberKey, String wardMemberKey, String caregiverMemberKey,
                          CareRole careRole) {
        this.requestKey = UUID.randomUUID().toString();
        this.requesterMemberKey = requesterMemberKey;
        this.targetMemberKey = targetMemberKey;
        this.wardMemberKey = wardMemberKey;
        this.careRole = careRole;
        this.status = CareInvitationStatus.PENDING;
    }

    public static CareInvitation from(NewCareInvitation invitation) {
        return CareInvitation.builder()
                .requesterMemberKey(invitation.requesterMemberKey())
                .targetMemberKey(invitation.targetMemberKey())
                .wardMemberKey(invitation.wardMemberKey())
                .careRole(invitation.careRole())
                .build();
    }

    public String getCaregiverKey() {
        if (this.targetMemberKey.equals(this.wardMemberKey)) {
            return this.requesterMemberKey;
        }
        return this.targetMemberKey;
    }

    public CarePartyRole targetRole() {
        if (this.targetMemberKey.equals(this.wardMemberKey)) {
            return CarePartyRole.WARD;
        }
        return CarePartyRole.GUARDIAN;
    }

    public void accept() {
        this.status = CareInvitationStatus.ACCEPTED;
    }

    public void reject() {
        this.status = CareInvitationStatus.REJECTED;
    }
}
