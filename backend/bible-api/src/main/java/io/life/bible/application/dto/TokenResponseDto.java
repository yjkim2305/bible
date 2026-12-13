package io.life.bible.application.dto;

/** /api/auth/refresh 응답 본문. refresh 토큰은 HttpOnly 쿠키로만 전달한다. */
public record TokenResponseDto(String accessToken) {
}
