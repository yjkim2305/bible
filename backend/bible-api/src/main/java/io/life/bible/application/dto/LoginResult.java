package io.life.bible.application.dto;

/** 서비스 → 컨트롤러 전달용. refreshToken 은 응답 본문이 아니라 HttpOnly 쿠키로만 나간다(null 이면 쿠키 없음). */
public record LoginResult(LoginResponseDto response, String refreshToken) {
}
