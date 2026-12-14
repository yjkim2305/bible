package io.life.bible.application.dto;

import io.life.bible.domain.UserRole;

import java.time.LocalDateTime;

public record AdminUserDto(
        String id,
        String loginId,
        String name,
        String cohort,
        UserRole role,
        LocalDateTime createdDate,
        boolean locked
) {
}
