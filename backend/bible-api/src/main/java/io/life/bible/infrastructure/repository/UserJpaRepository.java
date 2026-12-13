package io.life.bible.infrastructure.repository;

import io.life.bible.domain.UserRole;
import io.life.bible.infrastructure.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByNameAndCohort(String name, String cohort);

    Optional<UserEntity> findFirstByNameAndRoleOrderByIdAsc(String name, UserRole role);
}
