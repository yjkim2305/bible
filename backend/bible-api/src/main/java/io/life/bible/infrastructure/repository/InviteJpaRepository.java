package io.life.bible.infrastructure.repository;

import io.life.bible.infrastructure.entity.InviteEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InviteJpaRepository extends JpaRepository<InviteEntity, Long> {

    Optional<InviteEntity> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InviteEntity i where i.tokenHash = :tokenHash")
    Optional<InviteEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
