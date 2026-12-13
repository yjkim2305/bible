package io.life.bible.application.repository;

import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(Long id);

    Optional<User> findByNameAndCohort(String name, String cohort);

    Optional<User> findFirstByNameAndRole(String name, UserRole role);

    List<User> findAll();

    /** id 가 null 이면 새로 만들고, 있으면 그 행을 갱신한다. */
    User save(User user);
}
