package io.life.bible.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetRequestDto(
        @NotBlank @Size(max = 100) String code,
        @NotBlank @Size(max = 100) String password
) {
}
