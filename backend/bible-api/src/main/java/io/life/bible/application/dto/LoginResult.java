package io.life.bible.application.dto;

/** 서비스 → 컨트롤러. sessionToken 은 응답 본문이 아니라 HttpOnly 쿠키로만 나간다. */
public record LoginResult(UserResponseDto user, String sessionToken, boolean rememberMe) {
}
