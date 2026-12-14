package io.life.bible.application.repository;

import io.life.bible.domain.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(Long id);

    Optional<User> findByPublicId(String publicId);

    /** loginId 는 소문자로 정규화된 값으로 찾는다. */
    Optional<User> findByLoginId(String loginId);

    boolean existsByLoginId(String loginId);

    List<User> findAll();

    /** id 가 null 이면 새로 만들고, 있으면 그 행을 갱신한다. */
    User save(User user);
}
