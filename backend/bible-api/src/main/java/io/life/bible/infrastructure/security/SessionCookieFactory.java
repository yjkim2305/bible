package io.life.bible.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 세션 쿠키.
 * <ul>
 *   <li>HttpOnly — JS 에서 읽을 수 없어 XSS 로 세션을 훔칠 수 없다.</li>
 *   <li>SameSite=Lax — 다른 사이트에서 보낸 POST 에는 실리지 않는다(CSRF 1차 방어, 2차는 CSRF 토큰).</li>
 *   <li>Secure — https 요청이거나 AUTH_COOKIE_SECURE=true 면.</li>
 *   <li>Max-Age — 로그인 유지일 때만. 아니면 브라우저를 닫으면 사라지는 세션 쿠키.</li>
 * </ul>
 */
@Component
public class SessionCookieFactory {

    public static final String COOKIE_NAME = "bible_sid";

    private final boolean secureForced;

    public SessionCookieFactory(@Value("${auth.cookie.secure:false}") boolean secureForced) {
        this.secureForced = secureForced;
    }

    public ResponseCookie create(String token, Duration maxAge, boolean requestSecure) {
        ResponseCookie.ResponseCookieBuilder b = base(token, requestSecure);
        if (maxAge != null) {
            b.maxAge(maxAge);
        }
        return b.build();
    }

    public ResponseCookie clear(boolean requestSecure) {
        return base("", requestSecure).maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value, boolean requestSecure) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secureForced || requestSecure)
                .sameSite("Lax")
                .path("/");
    }
}
