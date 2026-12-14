package io.life.bible.application.service;

import io.life.bible.application.repository.AuthSessionRepository;
import io.life.bible.application.repository.UserRepository;
import io.life.bible.domain.AuthSession;
import io.life.bible.domain.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 서버 세션 발급·검증·폐기.
 *
 * <p>쿠키에는 256비트 무작위 토큰, DB 에는 그 해시. 요청마다 DB 에서 세션과 회원을 다시 읽으므로
 * 등급 변경·비밀번호 재설정·강제 로그아웃이 즉시 반영된다.
 *
 * <ul>
 *   <li>일반: 유휴 {@code auth.session.idle}(기본 2시간), 최대 {@code auth.session.absolute}(기본 12시간). 브라우저를 닫으면 쿠키도 사라진다.</li>
 *   <li>로그인 유지: 유휴 {@code auth.session.remember-idle}(기본 30일), 최대 {@code auth.session.remember-absolute}(기본 90일).</li>
 * </ul>
 */
@Slf4j
@Service
public class SessionService {

    /** lastSeen 갱신 간격. 요청마다 쓰면 읽기 위주 API 가 전부 쓰기가 된다. */
    private static final Duration TOUCH_INTERVAL = Duration.ofMinutes(5);
    private static final int USER_AGENT_MAX = 255;

    private final AuthSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    private final Duration idle;
    private final Duration absolute;
    private final Duration rememberIdle;
    private final Duration rememberAbsolute;

    public SessionService(AuthSessionRepository sessionRepository,
                          UserRepository userRepository,
                          Clock clock,
                          @Value("${auth.session.idle:PT2H}") Duration idle,
                          @Value("${auth.session.absolute:PT12H}") Duration absolute,
                          @Value("${auth.session.remember-idle:P30D}") Duration rememberIdle,
                          @Value("${auth.session.remember-absolute:P90D}") Duration rememberAbsolute) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.clock = clock;
        this.idle = idle;
        this.absolute = absolute;
        this.rememberIdle = rememberIdle;
        this.rememberAbsolute = rememberAbsolute;
    }

    /** 인증된 요청의 주체. sessionId 는 해시(로그아웃·비밀번호 변경 때 "이 세션" 식별용). */
    public record Authenticated(User user, String sessionId) {
    }

    /** 새 세션. 반환값은 쿠키에 넣을 토큰 원문 — 다시 얻을 수 없다. */
    @Transactional
    public String create(Long userId, boolean rememberMe, String ip, String userAgent) {
        LocalDateTime now = LocalDateTime.now(clock);
        String token = SecureTokens.generate();
        sessionRepository.save(new AuthSession(
                SecureTokens.hash(token), userId, rememberMe, now, now,
                now.plus(rememberMe ? rememberIdle : idle),
                now.plus(rememberMe ? rememberAbsolute : absolute),
                truncate(ip, 64), truncate(userAgent, USER_AGENT_MAX)));
        return token;
    }

    /** 쿠키 토큰 → 회원. 없음·만료·회원 삭제면 empty(만료된 세션은 지운다). */
    @Transactional
    public Optional<Authenticated> authenticate(String token) {
        if (!StringUtils.hasText(token) || token.length() > 100) {
            return Optional.empty();
        }
        String id = SecureTokens.hash(token);
        Optional<AuthSession> found = sessionRepository.findById(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        AuthSession session = found.get();
        LocalDateTime now = LocalDateTime.now(clock);
        if (session.isExpired(now)) {
            sessionRepository.deleteById(id);
            return Optional.empty();
        }
        Optional<User> user = userRepository.findById(session.userId());
        if (user.isEmpty()) {
            sessionRepository.deleteById(id);
            return Optional.empty();
        }
        if (Duration.between(session.lastSeenAt(), now).compareTo(TOUCH_INTERVAL) >= 0) {
            sessionRepository.save(session.touched(now, now.plus(session.rememberMe() ? rememberIdle : idle)));
        }
        return Optional.of(new Authenticated(user.get(), id));
    }

    /** 쿠키 Max-Age. 로그인 유지가 아니면 null(브라우저 세션 쿠키). */
    public Duration cookieMaxAge(boolean rememberMe) {
        return rememberMe ? rememberAbsolute : null;
    }

    @Transactional
    public void revokeByToken(String token) {
        if (StringUtils.hasText(token) && token.length() <= 100) {
            sessionRepository.deleteById(SecureTokens.hash(token));
        }
    }

    @Transactional
    public void revokeAll(Long userId) {
        sessionRepository.deleteByUserId(userId);
    }

    @Transactional
    public void revokeOthers(Long userId, String keepSessionId) {
        sessionRepository.deleteByUserIdExcept(userId, keepSessionId);
    }

    /** 만료 세션 정리(매시 정각 근처). 만료 판정은 authenticate 가 하므로 이건 청소일 뿐이다. */
    @Scheduled(cron = "0 7 * * * *")
    @Transactional
    public void purgeExpired() {
        int n = sessionRepository.deleteExpired(LocalDateTime.now(clock));
        if (n > 0) {
            log.info("[SESSION_PURGE] 만료 세션 {}건 삭제", n);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
