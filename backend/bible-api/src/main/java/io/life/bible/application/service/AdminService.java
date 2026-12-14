package io.life.bible.application.service;

import io.life.bible.application.dto.AdminUserDto;
import io.life.bible.application.dto.CreateInviteRequestDto;
import io.life.bible.application.dto.InviteDto;
import io.life.bible.application.dto.IssuedLinkDto;
import io.life.bible.application.repository.InviteRepository;
import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.domain.Invite;
import io.life.bible.domain.InvitePurpose;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 관리자 전용: 초대 링크·재설정 링크 발급, 회원 목록·등급 변경·강제 로그아웃. */
@Slf4j
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final InviteRepository inviteRepository;
    private final SessionService sessionService;
    private final Clock clock;
    private final Duration resetValidity;

    public AdminService(UserRepository userRepository,
                        InviteRepository inviteRepository,
                        SessionService sessionService,
                        Clock clock,
                        @Value("${auth.reset-link-validity:PT24H}") Duration resetValidity) {
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.sessionService = sessionService;
        this.clock = clock;
        this.resetValidity = resetValidity;
    }

    @Transactional
    public IssuedLinkDto createInvite(Long adminId, CreateInviteRequestDto dto) {
        LocalDateTime now = LocalDateTime.now(clock);
        int maxUses = dto.maxUses() == null ? 1 : dto.maxUses();
        Integer days = dto.validDays();
        String memo = StringUtils.hasText(dto.memo()) ? dto.memo().trim() : null;
        String code = SecureTokens.generate();
        Invite saved = inviteRepository.save(new Invite(null, SecureTokens.hash(code), InvitePurpose.SIGNUP, null,
                memo, maxUses, 0, days == null ? null : now.plusDays(days), false, adminId, now));
        log.info("[INVITE_CREATE] id={} by={} maxUses={} days={}", saved.id(), adminId, maxUses, days == null ? "unlimited" : days);
        return new IssuedLinkDto(saved.id(), saved.purpose(), code, saved.expiresAt());
    }

    /** 비밀번호를 잊은 회원용 1회용 링크. 같은 회원의 이전 재설정 링크는 무효화한다. */
    @Transactional
    public IssuedLinkDto createResetLink(Long adminId, String userPublicId) {
        User target = findUser(userPublicId);
        LocalDateTime now = LocalDateTime.now(clock);
        inviteRepository.findAll().stream()
                .filter(i -> i.purpose() == InvitePurpose.PASSWORD_RESET
                        && target.id().equals(i.targetUserId()) && i.isUsable(now))
                .forEach(i -> inviteRepository.save(i.withRevoked()));
        String code = SecureTokens.generate();
        Invite saved = inviteRepository.save(new Invite(null, SecureTokens.hash(code), InvitePurpose.PASSWORD_RESET,
                target.id(), null, 1, 0, now.plus(resetValidity), false, adminId, now));
        log.info("[RESET_LINK_CREATE] id={} by={} target={}", saved.id(), adminId, target.loginId());
        return new IssuedLinkDto(saved.id(), saved.purpose(), code, saved.expiresAt());
    }

    @Transactional(readOnly = true)
    public List<InviteDto> invites() {
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Long, String> names = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::id, User::name));
        return inviteRepository.findAll().stream()
                .map(i -> new InviteDto(i.id(), i.purpose(), i.memo(),
                        i.targetUserId() == null ? null : names.get(i.targetUserId()),
                        i.maxUses(), i.usedCount(), i.expiresAt(), i.createdAt(), i.status(now)))
                .toList();
    }

    @Transactional
    public void revokeInvite(Long inviteId) {
        Invite invite = inviteRepository.findById(inviteId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "없는 링크입니다."));
        inviteRepository.save(invite.withRevoked());
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> users() {
        LocalDateTime now = LocalDateTime.now(clock);
        return userRepository.findAll().stream()
                .map(u -> new AdminUserDto(u.publicId(), u.loginId(), u.name(), u.cohort(), u.role(),
                        u.createdDate(), u.isLocked(now)))
                .toList();
    }

    /**
     * 회원 ↔ 책임자만 바꾼다. 관리자 지정·해제는 화면에서 하지 않는다(ADMIN_LOGIN_ID 환경변수로만) —
     * 관리자 세션 하나가 털렸을 때 다른 계정을 관리자로 올려 거점을 늘리는 길을 막는다.
     */
    @Transactional
    public AdminUserDto changeRole(String userPublicId, UserRole role) {
        if (role == UserRole.ADMIN) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "관리자 등급은 여기서 지정할 수 없어요.");
        }
        User user = findUser(userPublicId);
        if (user.isAdmin()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "관리자 등급은 여기서 바꿀 수 없어요.");
        }
        User saved = userRepository.save(user.withRole(role));
        log.info("[ROLE_CHANGE] loginId={} {} → {}", user.loginId(), user.role(), role);
        return new AdminUserDto(saved.publicId(), saved.loginId(), saved.name(), saved.cohort(), saved.role(),
                saved.createdDate(), saved.isLocked(LocalDateTime.now(clock)));
    }

    /** 이 회원의 모든 기기 로그아웃(분실·도용 의심). */
    @Transactional
    public void revokeSessions(String userPublicId) {
        User user = findUser(userPublicId);
        sessionService.revokeAll(user.id());
        log.info("[SESSIONS_REVOKE] loginId={}", user.loginId());
    }

    private User findUser(String publicId) {
        return userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
