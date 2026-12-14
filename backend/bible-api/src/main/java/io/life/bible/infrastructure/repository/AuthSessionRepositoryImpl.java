package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.AuthSessionRepository;
import io.life.bible.domain.AuthSession;
import io.life.bible.infrastructure.entity.AuthSessionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AuthSessionRepositoryImpl implements AuthSessionRepository {

    private final AuthSessionJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<AuthSession> findById(String id) {
        return jpaRepository.findById(id).map(AuthSessionRepositoryImpl::toDomain);
    }

    @Override
    @Transactional
    public AuthSession save(AuthSession s) {
        Optional<AuthSessionEntity> existing = jpaRepository.findById(s.id());
        if (existing.isPresent()) {
            existing.get().touch(s.lastSeenAt(), s.idleExpiresAt());
            return toDomain(existing.get());
        }
        return toDomain(jpaRepository.save(AuthSessionEntity.of(s.id(), s.userId(), s.rememberMe(), s.createdAt(),
                s.lastSeenAt(), s.idleExpiresAt(), s.absoluteExpiresAt(), s.ip(), s.userAgent())));
    }

    @Override
    @Transactional
    public void deleteById(String id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void deleteByUserId(Long userId) {
        jpaRepository.deleteByUserId(userId);
    }

    @Override
    @Transactional
    public void deleteByUserIdExcept(Long userId, String keepId) {
        jpaRepository.deleteByUserIdExcept(userId, keepId);
    }

    @Override
    @Transactional
    public int deleteExpired(LocalDateTime now) {
        return jpaRepository.deleteExpired(now);
    }

    private static AuthSession toDomain(AuthSessionEntity e) {
        return new AuthSession(e.getId(), e.getUserId(), e.isRememberMe(), e.getCreatedAt(), e.getLastSeenAt(),
                e.getIdleExpiresAt(), e.getAbsoluteExpiresAt(), e.getIp(), e.getUserAgent());
    }
}
