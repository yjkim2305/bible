package io.life.bible.application.service;

import io.life.bible.application.repository.AuthSessionRepository;
import io.life.bible.application.repository.InviteRepository;
import io.life.bible.application.repository.UserRepository;
import io.life.bible.domain.AuthSession;
import io.life.bible.domain.Invite;
import io.life.bible.domain.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/** 인증 서비스 테스트용 인메모리 저장소. */
final class InMemoryAuthRepos {

    static final class Users implements UserRepository {
        final Map<Long, User> rows = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong();

        public Optional<User> findById(Long id) { return Optional.ofNullable(rows.get(id)); }
        public Optional<User> findByPublicId(String p) { return rows.values().stream().filter(u -> u.publicId().equals(p)).findFirst(); }
        public Optional<User> findByLoginId(String l) { return rows.values().stream().filter(u -> u.loginId().equals(l)).findFirst(); }
        public boolean existsByLoginId(String l) { return findByLoginId(l).isPresent(); }
        public List<User> findAll() { return new ArrayList<>(rows.values()); }

        public User save(User u) {
            User saved = u.id() == null
                    ? new User(seq.incrementAndGet(), UUID.randomUUID().toString(), u.loginId(), u.name(), u.cohort(),
                    u.role(), u.passwordHash(), u.failedLoginCount(), u.lockedUntil(), LocalDateTime.now())
                    : u;
            rows.put(saved.id(), saved);
            return saved;
        }
    }

    static final class Sessions implements AuthSessionRepository {
        final Map<String, AuthSession> rows = new LinkedHashMap<>();

        public Optional<AuthSession> findById(String id) { return Optional.ofNullable(rows.get(id)); }
        public AuthSession save(AuthSession s) { rows.put(s.id(), s); return s; }
        public void deleteById(String id) { rows.remove(id); }
        public void deleteByUserId(Long userId) { rows.values().removeIf(s -> s.userId().equals(userId)); }
        public void deleteByUserIdExcept(Long userId, String keepId) {
            rows.values().removeIf(s -> s.userId().equals(userId) && !s.id().equals(keepId));
        }
        public int deleteExpired(LocalDateTime now) {
            int before = rows.size();
            rows.values().removeIf(s -> s.isExpired(now));
            return before - rows.size();
        }
    }

    static final class Invites implements InviteRepository {
        final Map<Long, Invite> rows = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong();

        public Optional<Invite> findByTokenHash(String h) { return rows.values().stream().filter(i -> i.tokenHash().equals(h)).findFirst(); }
        public Optional<Invite> findByTokenHashForUpdate(String h) { return findByTokenHash(h); }
        public Optional<Invite> findById(Long id) { return Optional.ofNullable(rows.get(id)); }
        public List<Invite> findAll() {
            return rows.values().stream().sorted(Comparator.comparing(Invite::id).reversed()).toList();
        }
        public Invite save(Invite i) {
            Invite saved = i.id() == null
                    ? new Invite(seq.incrementAndGet(), i.tokenHash(), i.purpose(), i.targetUserId(), i.memo(),
                    i.maxUses(), i.usedCount(), i.expiresAt(), i.revoked(), i.createdBy(), i.createdAt())
                    : i;
            rows.put(saved.id(), saved);
            return saved;
        }
    }

    private InMemoryAuthRepos() {
    }
}
