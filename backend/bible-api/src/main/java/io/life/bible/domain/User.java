package io.life.bible.domain;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 회원. 로그인 키는 {@code loginId}(소문자 정규화) + 비밀번호(BCrypt). 관리자도 같은 방식으로 로그인한다.
 *
 * <p>{@code id} 는 읽기표·통독계획·형광펜의 {@code userId} 와 같은 값이다.
 *
 * @param publicId         외부 노출용 식별자(UUID). 내부 PK 는 응답에 내보내지 않는다.
 * @param loginId          로그인 아이디. 유일.
 * @param cohort           소속(예: "43남"). 관리자는 null 일 수 있다.
 * @param passwordHash     BCrypt 해시.
 * @param failedLoginCount 연속 로그인 실패 횟수. 성공하면 0.
 * @param lockedUntil      이 시각까지 로그인 잠금. null 이면 잠기지 않음.
 */
public record User(
        Long id,
        String publicId,
        String loginId,
        String name,
        String cohort,
        UserRole role,
        String passwordHash,
        int failedLoginCount,
        LocalDateTime lockedUntil,
        LocalDateTime createdDate
) {
    /** 가입 화면에서 소속은 받지 않는다 → cohort 는 null. */
    public static User newMember(String loginId, String name, String passwordHash) {
        return new User(null, null, loginId, name, null, UserRole.MEMBER, passwordHash, 0, null, null);
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean isLocked(LocalDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public User withRole(UserRole newRole) {
        return new User(id, publicId, loginId, name, cohort, newRole, passwordHash, failedLoginCount, lockedUntil, createdDate);
    }

    /** 비밀번호를 바꾸면 잠금도 풀린다 — 재설정 링크가 잠긴 계정의 탈출구다. */
    public User withPassword(String newPasswordHash) {
        return new User(id, publicId, loginId, name, cohort, role, newPasswordHash, 0, null, createdDate);
    }

    /** 실패 1회 기록. maxFailures 에 닿으면 lockDuration 만큼 잠그고 횟수를 0으로 되돌린다. */
    public User withLoginFailure(int maxFailures, Duration lockDuration, LocalDateTime now) {
        int fails = failedLoginCount + 1;
        if (fails >= maxFailures) {
            return new User(id, publicId, loginId, name, cohort, role, passwordHash, 0, now.plus(lockDuration), createdDate);
        }
        return new User(id, publicId, loginId, name, cohort, role, passwordHash, fails, lockedUntil, createdDate);
    }

    public User withLoginSuccess() {
        return new User(id, publicId, loginId, name, cohort, role, passwordHash, 0, null, createdDate);
    }
}
