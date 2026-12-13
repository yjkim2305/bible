package io.life.bible.application.dto;

public record LoginResponseDto(
        String accessToken,
        UserResponseDto user
) {
}
