package io.life.bible.infrastructure.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 자동로그인 refresh 토큰을 담는 HttpOnly 쿠키를 만든다.
 * - HttpOnly: JS 접근 불가 → XSS 로 탈취 불가.
 * - path=/api/auth: refresh/logout 요청에만 전송 → 노출 최소화.
 * - secure/same-site: 요청 스킴으로 동적 결정. https 요청이면 Secure=true + SameSite=None
 *   (모바일/웹뷰/교차출처에서도 전송됨), http 요청이면 Secure=false + SameSite=Lax(로컬 dev/LAN).
 *   AUTH_COOKIE_SECURE=true 로 항상 Secure 강제 가능(https 전용 운영).
 */
@Component
public class AuthCookieFactory {

    public static final String COOKIE_NAME = "refreshToken";

    private final boolean secureForced;
    private final Duration maxAge;

    public AuthCookieFactory(
            @Value("${auth.cookie.secure:false}") boolean secureForced,
            @Value("${jwt.refresh-token-expiration:2592000000}") long refreshTokenExpirationMs) {
        this.secureForced = secureForced;
        this.maxAge = Duration.ofMillis(refreshTokenExpirationMs);
    }

    /** refresh 토큰을 담은 만료기간 쿠키. requestSecure=요청이 https 인지. */
    public ResponseCookie create(String refreshToken, boolean requestSecure) {
        return base(refreshToken, maxAge, requestSecure).build();
    }

    /** 로그아웃 시 즉시 만료(Max-Age=0)시키는 빈 쿠키. */
    public ResponseCookie clear(boolean requestSecure) {
        return base("", Duration.ZERO, requestSecure).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value, Duration age, boolean requestSecure) {
        boolean secure = secureForced || requestSecure;
        // SameSite=None 은 Secure 필수. https 면 None(교차출처/웹뷰 대비), http 면 Lax.
        String sameSite = secure ? "None" : "Lax";
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(age);
    }
}
