package io.life.bible.application.service;

import io.life.bible.application.dto.InviteInfoDto;
import io.life.bible.application.dto.LoginRequestDto;
import io.life.bible.application.dto.LoginResult;
import io.life.bible.application.dto.PasswordResetRequestDto;
import io.life.bible.application.dto.SignupRequestDto;
import io.life.bible.application.dto.UserResponseDto;
import io.life.bible.application.repository.InviteRepository;
import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.domain.Invite;
import io.life.bible.domain.InvitePurpose;
import io.life.bible.domain.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 로그인(아이디+비밀번호, 회원·관리자 공통) · 초대 가입 · 비밀번호 재설정/변경.
 *
 * <p>자유 가입은 없다. 관리자가 발급한 초대 링크로만 가입한다.
 * 연속 실패 {@code auth.lock.max-failures}회(기본 5)면 {@code auth.lock.duration}(기본 15분) 잠근다.
 */
@Slf4j
@Service
public class AuthService {

    private static final String SESSION_EXPIRED = "세션이 만료되었습니다. 다시 로그인해주세요.";

    private final UserRepository userRepository;
    private final InviteRepository inviteRepository;
    private final SessionService sessionService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final int maxFailures;
    private final Duration lockDuration;
    /** 없는 아이디에도 같은 시간만큼 BCrypt 를 돌려 응답 시간으로 아이디 존재를 알 수 없게 한다. */
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       InviteRepository inviteRepository,
                       SessionService sessionService,
                       PasswordEncoder passwordEncoder,
                       Clock clock,
                       @Value("${auth.lock.max-failures:5}") int maxFailures,
                       @Value("${auth.lock.duration:PT15M}") Duration lockDuration) {
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.sessionService = sessionService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.maxFailures = maxFailures;
        this.lockDuration = lockDuration;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    /** 실패 횟수 기록은 예외를 던져도 남아야 하므로 BusinessException 에 롤백하지 않는다. */
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResult login(LoginRequestDto dto, String ip, String userAgent) {
        String loginId = CredentialPolicy.normalizeLoginId(dto.loginId());
        LocalDateTime now = LocalDateTime.now(clock);

        Optional<User> found = userRepository.findByLoginId(loginId);
        if (found.isEmpty()) {
            passwordEncoder.matches(dto.password(), dummyHash);
            log.warn("[LOGIN_DENY] unknown-id ip={}", ip);
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        User user = found.get();
        if (user.isLocked(now)) {
            log.warn("[LOGIN_DENY] locked loginId={} ip={}", loginId, ip);
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }
        if (!passwordEncoder.matches(dto.password(), user.passwordHash())) {
            User failed = userRepository.save(user.withLoginFailure(maxFailures, lockDuration, now));
            log.warn("[LOGIN_DENY] bad-password loginId={} ip={} fails={}", loginId, ip, failed.failedLoginCount());
            if (failed.isLocked(now)) {
                throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
            }
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (user.failedLoginCount() > 0 || user.lockedUntil() != null) {
            user = userRepository.save(user.withLoginSuccess());
        }
        boolean remember = Boolean.TRUE.equals(dto.rememberMe());
        String token = sessionService.create(user.id(), remember, ip, userAgent);
        log.info("[LOGIN] loginId={} role={} remember={} ip={}", loginId, user.role(), remember, ip);
        return new LoginResult(toResponse(user), token, remember);
    }

    @Transactional(readOnly = true)
    public UserResponseDto me(Long userId) {
        return userRepository.findById(userId)
                .map(AuthService::toResponse)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, SESSION_EXPIRED));
    }

    /** 링크를 열었을 때 화면에 보여줄 정보. 못 쓰는 링크는 이유를 구분하지 않고 같은 오류. */
    @Transactional(readOnly = true)
    public InviteInfoDto inspectInvite(String code) {
        Invite invite = usableInvite(inviteRepository.findByTokenHash(hashOrNull(code)));
        if (invite.purpose() == InvitePurpose.PASSWORD_RESET) {
            User target = userRepository.findById(invite.targetUserId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVITE_INVALID));
            return new InviteInfoDto(invite.purpose(), target.loginId(), target.name(), invite.expiresAt());
        }
        return new InviteInfoDto(invite.purpose(), null, null, invite.expiresAt());
    }

    @Transactional
    public UserResponseDto signup(SignupRequestDto dto) {
        String loginId = CredentialPolicy.normalizeLoginId(dto.loginId());
        CredentialPolicy.checkLoginId(loginId);
        CredentialPolicy.checkPassword(dto.password(), loginId);
        String name = dto.name().trim();
        if (name.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "이름을 입력해주세요.");
        }

        Invite invite = usableInvite(inviteRepository.findByTokenHashForUpdate(hashOrNull(dto.code())));
        if (invite.purpose() != InvitePurpose.SIGNUP) {
            throw new BusinessException(ErrorCode.INVITE_INVALID);
        }
        if (userRepository.existsByLoginId(loginId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        User created;
        try {
            created = userRepository.save(User.newMember(loginId, name, passwordEncoder.encode(dto.password())));
        } catch (DataIntegrityViolationException e) {
            // 같은 아이디로 동시에 가입한 경우 — 유니크 제약이 막는다.
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        inviteRepository.save(invite.used());
        log.info("[SIGNUP] loginId={} inviteId={}", loginId, invite.id());
        return toResponse(created);
    }

    /** 재설정 링크로 새 비밀번호. 잠금 해제 + 그 회원의 모든 세션 종료. */
    @Transactional
    public void resetPassword(PasswordResetRequestDto dto) {
        Invite invite = usableInvite(inviteRepository.findByTokenHashForUpdate(hashOrNull(dto.code())));
        if (invite.purpose() != InvitePurpose.PASSWORD_RESET) {
            throw new BusinessException(ErrorCode.INVITE_INVALID);
        }
        User user = userRepository.findById(invite.targetUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVITE_INVALID));
        CredentialPolicy.checkPassword(dto.password(), user.loginId());
        userRepository.save(user.withPassword(passwordEncoder.encode(dto.password())));
        inviteRepository.save(invite.used());
        sessionService.revokeAll(user.id());
        log.info("[PASSWORD_RESET] loginId={} inviteId={}", user.loginId(), invite.id());
    }

    /** 로그인한 본인의 비밀번호 변경. 지금 세션만 남기고 다른 기기는 로그아웃. */
    @Transactional
    public void changePassword(Long userId, String currentSessionId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, SESSION_EXPIRED));
        if (!passwordEncoder.matches(currentPassword, user.passwordHash())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "현재 비밀번호가 올바르지 않습니다.");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, "지금과 다른 비밀번호를 입력해주세요.");
        }
        CredentialPolicy.checkPassword(newPassword, user.loginId());
        userRepository.save(user.withPassword(passwordEncoder.encode(newPassword)));
        sessionService.revokeOthers(userId, currentSessionId);
        log.info("[PASSWORD_CHANGE] loginId={}", user.loginId());
    }

    private Invite usableInvite(Optional<Invite> found) {
        return found.filter(i -> i.isUsable(LocalDateTime.now(clock)))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVITE_INVALID));
    }

    /** 코드가 비었거나 비정상 길이면 어떤 해시와도 맞지 않는 값. */
    private static String hashOrNull(String code) {
        if (!StringUtils.hasText(code) || code.length() > 100) {
            return "-";
        }
        return SecureTokens.hash(code.trim());
    }

    static UserResponseDto toResponse(User u) {
        return new UserResponseDto(u.publicId(), u.loginId(), u.name(), u.cohort(), u.role(), u.createdDate());
    }
}
