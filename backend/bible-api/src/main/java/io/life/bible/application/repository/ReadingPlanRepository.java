package io.life.bible.application.repository;

import io.life.bible.domain.ReadingPlan;

import java.util.Optional;

/**
 * 통독 계획 Port. 한 사람당 하나뿐이라 조회는 userId 로만 한다.
 */
public interface ReadingPlanRepository {

    Optional<ReadingPlan> findByUser(Long userId);

    /**
     * 이미 있으면 덮어쓴다(계획은 1인 1개).
     */
    void save(ReadingPlan plan);

    void deleteByUser(Long userId);
}
