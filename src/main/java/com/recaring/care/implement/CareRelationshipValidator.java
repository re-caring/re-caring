package com.recaring.care.implement;

import com.recaring.care.dataaccess.entity.CareRelationship;
import com.recaring.care.dataaccess.repository.CareRelationshipRepository;
import com.recaring.support.exception.AppException;
import com.recaring.support.exception.ErrorType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class CareRelationshipValidator {

    private static final int MAX_WARD_COUNT = 5;
    private static final int MAX_CAREGIVER_COUNT = 5;

    private final CareRelationshipRepository careRelationshipRepository;

    public void validateCanAddWard(String caregiverMemberKey, String wardMemberKey) {
        List<CareRelationship> caregiverRelationships = careRelationshipRepository.findAllByCaregiverMemberKey(caregiverMemberKey);
        checkGuardianLimit(caregiverRelationships);
        validateNotDuplicated(caregiverRelationships, CareRelationship::getWardMemberKey, wardMemberKey);
        checkCaregiverLimit(careRelationshipRepository.findAllByWardMemberKey(wardMemberKey));
    }

    public void validateCanAddCaregiver(String requesterKey, String wardMemberKey, String newCaregiverKey) {
        validateCaregiver(requesterKey, wardMemberKey);

        List<CareRelationship> careRelationships = careRelationshipRepository.findAllByWardMemberKey(wardMemberKey);
        checkCaregiverLimit(careRelationships);
        validateNotDuplicated(careRelationships, CareRelationship::getCaregiverMemberKey, newCaregiverKey);
    }

    public void validateCaregiverViewAccess(String requesterKey, String wardKey) {
        boolean isWardSelf = wardKey.equals(requesterKey);
        if (isWardSelf) {
            return;
        }
        validateCaregiver(requesterKey, wardKey);
    }

    public void validateCaregiver(String requesterKey, String wardKey) {
        boolean isCaregiver = careRelationshipRepository.existsCareRelationship(wardKey, requesterKey);
        if (!isCaregiver) {
            throw new AppException(ErrorType.NOT_FOUND_CARE_RELATIONSHIP);
        }
    }

    private void checkCaregiverLimit(List<CareRelationship> relationships) {
        if (relationships.size() >= MAX_CAREGIVER_COUNT) {
            throw new AppException(ErrorType.CARE_CAREGIVER_LIMIT_EXCEEDED);
        }
    }

    private void checkGuardianLimit(List<CareRelationship> relationships) {
        if (relationships.size() >= MAX_WARD_COUNT) {
            throw new AppException(ErrorType.CARE_WARD_LIMIT_EXCEEDED);
        }
    }

    private void validateNotDuplicated(List<CareRelationship> careRelationships, Function<CareRelationship, String> key, String targetKey) {
        boolean isDuplicated = careRelationships.stream()
                .map(key)
                .anyMatch(targetKey::equals);

        if (isDuplicated) {
            throw new AppException(ErrorType.ALREADY_CARE_RELATIONSHIP);
        }
    }
}
