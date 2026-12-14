package io.life.bible.infrastructure.repository;

import io.life.bible.infrastructure.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByLoginId(String loginId);

    Optional<UserEntity> findByPublicId(String publicId);

    boolean existsByLoginId(String loginId);
}
