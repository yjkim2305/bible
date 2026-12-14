package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.domain.User;
import io.life.bible.infrastructure.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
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
    public Optional<User> findByPublicId(String publicId) {
        return jpaRepository.findByPublicId(publicId).map(UserRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByLoginId(String loginId) {
        return jpaRepository.findByLoginId(loginId).map(UserRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByLoginId(String loginId) {
        return jpaRepository.existsByLoginId(loginId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return jpaRepository.findAll(Sort.by("id")).stream().map(UserRepositoryImpl::toDomain).toList();
    }

    @Override
    @Transactional
    public User save(User user) {
        if (user.id() == null) {
            UserEntity created = UserEntity.create(user.loginId(), user.name(), user.cohort(), user.role(),
                    user.passwordHash());
            created.update(user.role(), user.passwordHash(), user.failedLoginCount(), user.lockedUntil());
            return toDomain(jpaRepository.save(created));
        }
        UserEntity entity = jpaRepository.findById(user.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "없는 회원입니다."));
        entity.update(user.role(), user.passwordHash(), user.failedLoginCount(), user.lockedUntil());
        return toDomain(entity);
    }

    private static User toDomain(UserEntity e) {
        return new User(e.getId(), e.getPublicId(), e.getLoginId(), e.getName(), e.getCohort(), e.getRole(),
                e.getPasswordHash(), e.getFailedLoginCount(), e.getLockedUntil(), e.getCreatedDate());
    }
}
