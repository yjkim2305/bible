package io.life.bible.application.repository;

import io.life.bible.domain.AuthSession;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthSessionRepository {

    Optional<AuthSession> findById(String id);

    AuthSession save(AuthSession session);

    void deleteById(String id);

    /** 이 회원의 세션 전부(비밀번호 재설정·강제 로그아웃). */
    void deleteByUserId(Long userId);

    /** 이 회원의 세션 중 keepId 를 뺀 나머지(내 비밀번호 변경 — 지금 기기는 유지). */
    void deleteByUserIdExcept(Long userId, String keepId);

    /** 만료된 세션 정리. 지운 개수. */
    int deleteExpired(LocalDateTime now);
}
