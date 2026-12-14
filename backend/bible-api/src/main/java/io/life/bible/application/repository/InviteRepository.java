package io.life.bible.application.repository;

import io.life.bible.domain.Invite;

import java.util.List;
import java.util.Optional;

public interface InviteRepository {

    Optional<Invite> findByTokenHash(String tokenHash);

    /** 사용 처리 직전 조회 — 행 잠금으로 동시 가입이 maxUses 를 넘지 못하게 한다. */
    Optional<Invite> findByTokenHashForUpdate(String tokenHash);

    Optional<Invite> findById(Long id);

    /** 최근 발급 순. */
    List<Invite> findAll();

    Invite save(Invite invite);
}
