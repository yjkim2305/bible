package io.life.bible.infrastructure.repository;

import io.life.bible.infrastructure.entity.ReadingPlanEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReadingPlanJpaRepository extends JpaRepository<ReadingPlanEntity, Long> {

    Optional<ReadingPlanEntity> findByUserId(Long userId);

    @Modifying
    @Query("delete from ReadingPlanEntity p where p.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
