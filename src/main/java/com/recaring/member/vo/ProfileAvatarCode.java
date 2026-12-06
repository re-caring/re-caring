package com.recaring.member.vo;

import com.recaring.support.exception.AppException;
import com.recaring.support.exception.ErrorType;

import java.util.Set;

public record ProfileAvatarCode(String value) {

    private static final int VARIANT_COUNT = 4;

    private static final Set<String> ALLOWED_CODES = Set.of(
            "senior_female_1", "senior_female_2", "senior_female_3", "senior_female_4",
            "senior_male_1", "senior_male_2", "senior_male_3", "senior_male_4",
            "adult_female_1", "adult_female_2", "adult_female_3", "adult_female_4",
            "adult_male_1", "adult_male_2", "adult_male_3", "adult_male_4"
    );

    public ProfileAvatarCode {
        if (value != null && !ALLOWED_CODES.contains(value)) {
            throw new AppException(ErrorType.INVALID_PROFILE_AVATAR_CODE);
        }
    }

    public static ProfileAvatarCode from(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ProfileAvatarCode(null);
        }
        return new ProfileAvatarCode(raw.trim());
    }

    public static ProfileAvatarCode defaultFor(String memberKey, MemberRole role, Gender gender) {
        String age = role == MemberRole.WARD ? "senior" : "adult";
        String sex = gender == Gender.FEMALE ? "female" : "male";
        int variant = Math.floorMod(memberKey.hashCode(), VARIANT_COUNT) + 1;
        return new ProfileAvatarCode(age + "_" + sex + "_" + variant);
    }

    public boolean isCleared() {
        return value == null;
    }
}
