package io.life.bible.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 요청자 IP. Cloudflare 터널 뒤면 {@code CF-Connecting-IP}(Cloudflare 가 덮어써서 클라이언트가 위조 못 함),
 * 아니면 {@code X-Forwarded-For} 의 첫 값, 그것도 없으면 소켓 주소.
 * X-Forwarded-For 는 Cloudflare 를 거치지 않은 직접 접속에서 위조 가능하다 — 속도 제한 키로만 쓰고
 * 계정 보호는 계정별 잠금이 맡는다.
 */
public final class ClientIp {

    private ClientIp() {
    }

    public static String of(HttpServletRequest request) {
        String cf = request.getHeader("CF-Connecting-IP");
        if (cf != null && !cf.isBlank()) {
            return cf.trim();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
