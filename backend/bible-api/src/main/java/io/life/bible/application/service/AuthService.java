package io.life.bible.application.service;

import io.life.bible.application.dto.LoginRequestDto;
import io.life.bible.application.dto.LoginResponseDto;
import io.life.bible.application.dto.LoginResult;
import io.life.bible.application.dto.RefreshResult;
import io.life.bible.application.dto.RosterGroupDto;
import io.life.bible.application.dto.UserResponseDto;
import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.common.security.JwtTokenProvider;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 로그인·토큰 재발급·로스터.
 *
 * <p><b>자동 회원가입 없음.</b> 사전 등록된 로스터 회원만 로그인한다(members.csv → {@link MemberBootstrap}).
 * <ul>
 *   <li>회원: 이름 + 소속. 비밀번호 없음.</li>
 *   <li>관리자: 이름 + 비밀번호.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String SESSION_EXPIRED = "세션이 만료되었습니다. 다시 로그인해주세요.";

    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public LoginResult login(LoginRequestDto dto) {
        User user = StringUtils.hasText(dto.password()) ? adminLogin(dto) : memberLogin(dto);

        String accessToken = jwtTokenProvider.createAccessToken(user.id(), user.role().name());
        // 자동로그인 체크 시에만 refresh 토큰. 미체크면 쿠키 없이 세션 한정.
        String refreshToken = Boolean.TRUE.equals(dto.rememberMe()) ? jwtTokenProvider.createRefreshToken(user.id()) : null;
        return new LoginResult(new LoginResponseDto(accessToken, toResponse(user)), refreshToken);
    }

    private User adminLogin(LoginRequestDto dto) {
        String name = dto.name().trim();
        User user = userRepository.findFirstByNameAndRole(name, UserRole.ADMIN)
                .orElseThrow(() -> {
                    log.warn("[ADMIN_LOGIN_DENY] not-found name={}", name);
                    return new BusinessException(ErrorCode.INVALID_CREDENTIALS, "관리자 계정을 찾을 수 없습니다.");
                });
        if (user.password() == null || !passwordEncoder.matches(dto.password(), user.password())) {
            log.warn("[ADMIN_LOGIN_DENY] bad-password name={}", name);
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "관리자 비밀번호가 올바르지 않습니다.");
        }
        return user;
    }

    private User memberLogin(LoginRequestDto dto) {
        String cohort = dto.cohort() == null ? null : dto.cohort().trim();
        if (!StringUtils.hasText(cohort)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "소속을 선택해주세요.");
        }
        User user = userRepository.findByNameAndCohort(dto.name().trim(), cohort)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS,
                        "등록된 회원이 아니에요. 이름과 소속을 확인해주세요."));
        // 관리자가 비밀번호 없이 회원 탭으로 들어오는 길을 막는다.
        if (user.isAdmin()) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS,
                    "이 계정은 관리자예요. ‘관리자’ 탭에서 비밀번호로 로그인하세요.");
        }
        return user;
    }

    /**
     * refresh 쿠키로 새 access 토큰. 슬라이딩 만료 — refresh 도 새로 발급해 활동 중이면 끊기지 않는다.
     * 사용자를 다시 조회해 현재 등급을 반영한다(삭제된 회원은 여기서 끊긴다).
     */
    @Transactional(readOnly = true)
    public RefreshResult refresh(String refreshToken) {
        if (!StringUtils.hasText(refreshToken) || !jwtTokenProvider.validateRefreshToken(refreshToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, SESSION_EXPIRED);
        }
        User user = userRepository.findById(jwtTokenProvider.getUserId(refreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, SESSION_EXPIRED));
        return new RefreshResult(
                jwtTokenProvider.createAccessToken(user.id(), user.role().name()),
                jwtTokenProvider.createRefreshToken(user.id()));
    }

    @Transactional(readOnly = true)
    public UserResponseDto me(Long userId) {
        return userRepository.findById(userId)
                .map(AuthService::toResponse)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, SESSION_EXPIRED));
    }

    /** 로그인 드롭다운용. 관리자는 제외(관리자 탭에서 이름을 직접 입력). 소속·이름 모두 정렬. */
    @Transactional(readOnly = true)
    public List<RosterGroupDto> roster() {
        Map<String, List<String>> byCohort = userRepository.findAll().stream()
                .filter(u -> !u.isAdmin() && StringUtils.hasText(u.cohort()))
                .collect(Collectors.groupingBy(User::cohort, TreeMap::new,
                        Collectors.mapping(User::name, Collectors.toCollection(ArrayList::new))));
        List<RosterGroupDto> out = new ArrayList<>();
        byCohort.forEach((cohort, names) -> {
            Collections.sort(names);
            out.add(new RosterGroupDto(cohort, names));
        });
        return out;
    }

    private static UserResponseDto toResponse(User u) {
        return new UserResponseDto(u.publicId(), u.name(), u.cohort(), u.role(), u.createdDate());
    }
}
