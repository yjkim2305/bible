package io.life.bible.domain;

import java.time.LocalDateTime;

/**
 * 관리자가 발급하는 일회성(또는 N회) 링크.
 * <ul>
 *   <li>{@link InvitePurpose#SIGNUP}: 가입 초대. 받은 사람이 아이디·비밀번호·이름을 정한다.</li>
 *   <li>{@link InvitePurpose#PASSWORD_RESET}: {@code targetUserId} 회원의 비밀번호 재설정. 항상 1회용.</li>
 * </ul>
 * 코드 원문은 발급 응답에서 한 번만 보이고, DB 에는 SHA-256 해시({@code tokenHash})만 남는다.
 *
 * @param expiresAt 만료 시각. null 이면 무제한(가입 초대만 — 재설정 링크는 항상 기한이 있다).
 */
public record Invite(
        Long id,
        String tokenHash,
        InvitePurpose purpose,
        Long targetUserId,
        String memo,
        int maxUses,
        int usedCount,
        LocalDateTime expiresAt,
        boolean revoked,
        Long createdBy,
        LocalDateTime createdAt
) {
    public boolean isUsable(LocalDateTime now) {
        return !revoked && usedCount < maxUses && !isExpired(now);
    }

    public boolean isExpired(LocalDateTime now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }

    public Invite used() {
        return new Invite(id, tokenHash, purpose, targetUserId, memo, maxUses, usedCount + 1, expiresAt, revoked,
                createdBy, createdAt);
    }

    public Invite withRevoked() {
        return new Invite(id, tokenHash, purpose, targetUserId, memo, maxUses, usedCount, expiresAt, true,
                createdBy, createdAt);
    }

    /** 관리 화면 표시용 상태. */
    public String status(LocalDateTime now) {
        if (revoked) return "REVOKED";
        if (usedCount >= maxUses) return "USED_UP";
        if (isExpired(now)) return "EXPIRED";
        return "ACTIVE";
    }
}
