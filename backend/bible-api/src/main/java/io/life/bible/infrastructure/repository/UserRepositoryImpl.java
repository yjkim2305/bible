package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import io.life.bible.infrastructure.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return jpaRepository.findById(id).map(UserRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByNameAndCohort(String name, String cohort) {
        return jpaRepository.findByNameAndCohort(name, cohort).map(UserRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findFirstByNameAndRole(String name, UserRole role) {
        return jpaRepository.findFirstByNameAndRoleOrderByIdAsc(name, role).map(UserRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return jpaRepository.findAll().stream().map(UserRepositoryImpl::toDomain).toList();
    }

    @Override
    @Transactional
    public User save(User user) {
        if (user.id() == null) {
            return toDomain(jpaRepository.save(
                    UserEntity.create(user.name(), user.cohort(), user.role(), user.password())));
        }
        UserEntity entity = jpaRepository.findById(user.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "없는 회원입니다."));
        entity.update(user.role(), user.password());
        return toDomain(entity);
    }

    private static User toDomain(UserEntity e) {
        return new User(e.getId(), e.getPublicId(), e.getName(), e.getCohort(), e.getRole(),
                e.getPassword(), e.getCreatedDate());
    }
}
