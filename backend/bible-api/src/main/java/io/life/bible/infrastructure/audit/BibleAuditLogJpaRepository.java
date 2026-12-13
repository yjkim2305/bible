package io.life.bible.infrastructure.audit;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 쓰기 전용. 조회 화면은 아직 없다 — 필요하면 DB 에서 직접 본다.
 */
public interface BibleAuditLogJpaRepository extends JpaRepository<BibleAuditLogEntity, Long> {
}
