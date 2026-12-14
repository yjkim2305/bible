package io.life.bible.domain;

import java.time.LocalDateTime;

/**
 * 서버 세션. 브라우저 쿠키에는 무작위 토큰 원문만 있고, DB 에는 그 SHA-256 해시({@code id})만 둔다 —
 * DB 가 새어도 쿠키를 만들어낼 수 없다.
 *
 * @param idleExpiresAt     이 시각까지 요청이 없으면 만료(활동하면 뒤로 밀린다).
 * @param absoluteExpiresAt 활동과 무관한 최종 만료.
 */
public record AuthSession(
        String id,
        Long userId,
        boolean rememberMe,
        LocalDateTime createdAt,
        LocalDateTime lastSeenAt,
        LocalDateTime idleExpiresAt,
        LocalDateTime absoluteExpiresAt,
        String ip,
        String userAgent
) {
    public boolean isExpired(LocalDateTime now) {
        return !idleExpiresAt.isAfter(now) || !absoluteExpiresAt.isAfter(now);
    }

    public AuthSession touched(LocalDateTime now, LocalDateTime newIdleExpiresAt) {
        LocalDateTime idle = newIdleExpiresAt.isAfter(absoluteExpiresAt) ? absoluteExpiresAt : newIdleExpiresAt;
        return new AuthSession(id, userId, rememberMe, createdAt, now, idle, absoluteExpiresAt, ip, userAgent);
    }
}
