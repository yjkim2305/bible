package io.life.bible.domain;

import java.time.LocalDateTime;

/**
 * 회원. 로그인 키는 (이름, 소속). 관리자만 비밀번호(BCrypt 해시)를 가진다.
 *
 * <p>{@code id} 는 읽기표·통독계획·형광펜의 {@code userId} 와 같은 값이다 —
 * 기존 회원을 옮겨올 때 id 를 그대로 보존해야 개인화 데이터가 이어진다.
 *
 * @param publicId 외부 노출용 식별자(UUID). 내부 PK 는 응답에 내보내지 않는다.
 * @param cohort   소속(예: "43남"). 관리자는 null.
 * @param password 관리자만 보유(BCrypt). 회원은 null.
 */
public record User(
        Long id,
        String publicId,
        String name,
        String cohort,
        UserRole role,
        String password,
        LocalDateTime createdDate
) {
    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public User withRole(UserRole newRole) {
        return new User(id, publicId, name, cohort, newRole, password, createdDate);
    }

    public User withPassword(String newPasswordHash) {
        return new User(id, publicId, name, cohort, role, newPasswordHash, createdDate);
    }
}
