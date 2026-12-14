package io.life.bible.application.dto;

import io.life.bible.domain.UserRole;

import java.time.LocalDateTime;

public record UserResponseDto(
        String id,   // 외부 노출용 publicId(UUID). 내부 PK 는 노출하지 않는다.
        String loginId,
        String name,
        String cohort,
        UserRole role,
        LocalDateTime createdDate
) {
}
