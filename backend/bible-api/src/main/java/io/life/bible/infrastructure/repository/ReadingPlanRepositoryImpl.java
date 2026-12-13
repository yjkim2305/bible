package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.ReadingPlanRepository;
import io.life.bible.domain.ReadingPlan;
import io.life.bible.infrastructure.entity.ReadingPlanEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ReadingPlanRepositoryImpl implements ReadingPlanRepository {

    private final ReadingPlanJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<ReadingPlan> findByUser(Long userId) {
        return jpaRepository.findByUserId(userId)
                .map(e -> new ReadingPlan(e.getUserId(), e.getStartDate(), e.getDays(), e.getScope()));
    }

    @Override
    @Transactional
    public void save(ReadingPlan plan) {
        // 1인 1계획이라 있으면 갈아끼운다 — 지우고 새로 넣으면 처음 세운 날(createdAt)을 잃는다.
        jpaRepository.findByUserId(plan.userId()).ifPresentOrElse(
                existing -> existing.reschedule(plan.startDate(), plan.days(), plan.scope()),
                () -> jpaRepository.save(ReadingPlanEntity.builder()
                        .userId(plan.userId())
                        .startDate(plan.startDate())
                        .days(plan.days())
                        .scope(plan.scope())
                        .build()));
    }

    @Override
    @Transactional
    public void deleteByUser(Long userId) {
        jpaRepository.deleteByUserId(userId);
    }
}
