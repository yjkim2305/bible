package io.life.bible.application.dto;

import io.life.bible.domain.UserRole;
import jakarta.validation.constraints.NotNull;

public record RoleChangeRequestDto(@NotNull UserRole role) {
}
