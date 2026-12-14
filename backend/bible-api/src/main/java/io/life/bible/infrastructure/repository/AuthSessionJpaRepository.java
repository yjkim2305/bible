package io.life.bible.infrastructure.repository;

import io.life.bible.infrastructure.entity.AuthSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AuthSessionJpaRepository extends JpaRepository<AuthSessionEntity, String> {

    @Modifying
    @Query("delete from AuthSessionEntity s where s.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from AuthSessionEntity s where s.userId = :userId and s.id <> :keepId")
    int deleteByUserIdExcept(@Param("userId") Long userId, @Param("keepId") String keepId);

    @Modifying
    @Query("delete from AuthSessionEntity s where s.idleExpiresAt <= :now or s.absoluteExpiresAt <= :now")
    int deleteExpired(@Param("now") LocalDateTime now);
}
