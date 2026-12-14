package io.life.bible.application.service;

import io.life.bible.application.dto.CreateInviteRequestDto;
import io.life.bible.application.dto.IssuedLinkDto;
import io.life.bible.application.dto.LoginRequestDto;
import io.life.bible.application.dto.LoginResult;
import io.life.bible.application.dto.PasswordResetRequestDto;
import io.life.bible.application.dto.SignupRequestDto;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.domain.InvitePurpose;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthServiceTest {

    private static final String PW = "correct-horse-battery";

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final MutableClock clock = new MutableClock();
    private InMemoryAuthRepos.Users users;
    private InMemoryAuthRepos.Sessions sessions;
    private InMemoryAuthRepos.Invites invites;
    private SessionService sessionService;
    private AuthService authService;
    private AdminService adminService;
    private User admin;

    @BeforeEach
    void setUp() {
        users = new InMemoryAuthRepos.Users();
        sessions = new InMemoryAuthRepos.Sessions();
        invites = new InMemoryAuthRepos.Invites();
        sessionService = new SessionService(sessions, users, clock,
                Duration.ofHours(2), Duration.ofHours(12), Duration.ofDays(30), Duration.ofDays(90));
        authService = new AuthService(users, invites, sessionService, encoder, clock, 5, Duration.ofMinutes(15));
        adminService = new AdminService(users, invites, sessionService, clock, Duration.ofHours(24));
        admin = users.save(new User(null, null, "admin", "관리자", null, UserRole.ADMIN, encoder.encode(PW), 0, null, null));
    }

    private String signup(String loginId) {
        IssuedLinkDto link = adminService.createInvite(admin.id(), new CreateInviteRequestDto(null, 1, 7));
        authService.signup(new SignupRequestDto(link.code(), loginId, PW, "홍길동"));
        return loginId;
    }

    private LoginResult login(String loginId, String pw, boolean remember) {
        return authService.login(new LoginRequestDto(loginId, pw, remember), "1.2.3.4", "test");
    }

    private static ErrorCode codeOf(Throwable t) {
        return ((BusinessException) t).getErrorCode();
    }

    @Test
    void 관리자와_회원이_같은_로그인으로_들어오고_세션으로_인증된다() {
        signup("hong");

        LoginResult member = login(" HONG ", PW, false);
        LoginResult adminLogin = login("admin", PW, true);

        assertThat(member.user().role()).isEqualTo(UserRole.MEMBER);
        assertThat(adminLogin.user().role()).isEqualTo(UserRole.ADMIN);
        assertThat(sessionService.authenticate(member.sessionToken())).get()
                .extracting(a -> a.user().loginId()).isEqualTo("hong");
        // DB 에는 해시만 — 원문 토큰이 키로 들어가 있지 않다.
        assertThat(sessions.rows).doesNotContainKey(member.sessionToken());
        assertThat(sessionService.cookieMaxAge(false)).isNull();
        assertThat(sessionService.cookieMaxAge(true)).isEqualTo(Duration.ofDays(90));
    }

    @Test
    void 없는_아이디와_틀린_비밀번호는_같은_오류다() {
        signup("hong");

        assertThatThrownBy(() -> login("nobody", PW, false))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
        assertThatThrownBy(() -> login("hong", "wrong-password!", false))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
    }

    @Test
    void 다섯번_틀리면_15분_잠기고_맞는_비밀번호도_거부한다() {
        signup("hong");
        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> login("hong", "wrong-password!", false))
                    .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
        }
        assertThatThrownBy(() -> login("hong", "wrong-password!", false))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.ACCOUNT_LOCKED));
        assertThatThrownBy(() -> login("hong", PW, false))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.ACCOUNT_LOCKED));

        clock.advance(Duration.ofMinutes(16));
        assertThat(login("hong", PW, false).user().loginId()).isEqualTo("hong");
    }

    @Test
    void 세션은_유휴시간과_최대수명이_지나면_끊긴다() {
        signup("hong");
        String token = login("hong", PW, false).sessionToken();

        // 1시간마다 활동하면 유휴 만료(2시간)는 계속 밀리지만
        for (int i = 0; i < 11; i++) {
            clock.advance(Duration.ofHours(1));
            assertThat(sessionService.authenticate(token)).isPresent();
        }
        // 최대 수명(12시간)은 넘지 못한다.
        clock.advance(Duration.ofHours(1));
        assertThat(sessionService.authenticate(token)).isEmpty();

        String idleToken = login("hong", PW, false).sessionToken();
        clock.advance(Duration.ofHours(2));
        assertThat(sessionService.authenticate(idleToken)).isEmpty();
    }

    @Test
    void 로그아웃하면_그_세션은_더_이상_통하지_않는다() {
        signup("hong");
        String token = login("hong", PW, true).sessionToken();

        sessionService.revokeByToken(token);

        assertThat(sessionService.authenticate(token)).isEmpty();
    }

    @Test
    void 초대_없이는_가입할_수_없고_1회용_초대는_두번_못쓴다() {
        assertThatThrownBy(() -> authService.signup(new SignupRequestDto("made-up-code", "hong", PW, "홍길동")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));

        IssuedLinkDto link = adminService.createInvite(admin.id(), new CreateInviteRequestDto(null, 1, 7));
        authService.signup(new SignupRequestDto(link.code(), "hong", PW, "홍길동"));

        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "kimcs", PW, "김철수")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));
        // 코드 원문은 저장되지 않는다.
        assertThat(invites.rows.values()).noneMatch(i -> i.tokenHash().equals(link.code()));
    }

    @Test
    void 만료되거나_취소된_초대는_못쓴다() {
        IssuedLinkDto expired = adminService.createInvite(admin.id(), new CreateInviteRequestDto(null, 5, 1));
        IssuedLinkDto revoked = adminService.createInvite(admin.id(), new CreateInviteRequestDto(null, 5, 7));
        adminService.revokeInvite(revoked.id());
        clock.advance(Duration.ofDays(1).plusMinutes(1));

        assertThatThrownBy(() -> authService.inspectInvite(expired.code()))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));
        assertThatThrownBy(() -> authService.inspectInvite(revoked.code()))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));
    }

    @Test
    void 유효기간_없는_초대는_만료되지_않고_인원이_차면_끝난다() {
        IssuedLinkDto link = adminService.createInvite(admin.id(), new CreateInviteRequestDto(null, 2, null));
        assertThat(link.expiresAt()).isNull();

        clock.advance(Duration.ofDays(3650));
        authService.signup(new SignupRequestDto(link.code(), "hong", PW, "홍길동"));
        authService.signup(new SignupRequestDto(link.code(), "kimcs", PW, "김철수"));

        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "leeyh", PW, "이영희")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));
        assertThat(adminService.invites().getFirst().status()).isEqualTo("USED_UP");
    }

    @Test
    void 아이디_중복과_약한_비밀번호는_거부한다() {
        signup("hong");
        IssuedLinkDto link = adminService.createInvite(admin.id(), new CreateInviteRequestDto(null, 5, 7));

        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "HONG", PW, "홍길동")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.DUPLICATE_LOGIN_ID));
        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "kim1", "short", "김")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.WEAK_PASSWORD));
        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "kim1", "1234567890", "김")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.WEAK_PASSWORD));
        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "kim1", "kim1kim1kim1", "김")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.WEAK_PASSWORD));
        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "1abc", PW, "김")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVALID_INPUT));
    }

    @Test
    void 재설정_링크는_비밀번호를_바꾸고_잠금을_풀고_모든_세션을_끊는다() {
        signup("hong");
        User hong = users.findByLoginId("hong").orElseThrow();
        String oldSession = login("hong", PW, true).sessionToken();
        for (int i = 0; i < 5; i++) {
            try { login("hong", "wrong-password!", false); } catch (BusinessException ignored) { }
        }

        IssuedLinkDto link = adminService.createResetLink(admin.id(), hong.publicId());
        assertThat(authService.inspectInvite(link.code()).loginId()).isEqualTo("hong");
        assertThat(link.purpose()).isEqualTo(InvitePurpose.PASSWORD_RESET);
        // 재설정 링크로 가입은 못 한다.
        assertThatThrownBy(() -> authService.signup(new SignupRequestDto(link.code(), "kim1", PW, "김")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));

        authService.resetPassword(new PasswordResetRequestDto(link.code(), "brand-new-secret"));

        assertThat(sessionService.authenticate(oldSession)).isEmpty();
        assertThat(login("hong", "brand-new-secret", false).user().loginId()).isEqualTo("hong");
        assertThatThrownBy(() -> authService.resetPassword(new PasswordResetRequestDto(link.code(), "another-secret!")))
                .satisfies(t -> assertThat(codeOf(t)).isEqualTo(ErrorCode.INVITE_INVALID));
    }

    @Test
    void 비밀번호를_바꾸면_다른_기기만_로그아웃된다() {
        signup("hong");
        String here = login("hong", PW, false).sessionToken();
        String other = login("hong", PW, true).sessionToken();
        var current = sessionService.authenticate(here).orElseThrow();

        assertThatThrownBy(() -> authService.changePassword(current.user().id(), current.sessionId(), "wrong-password!", "brand-new-secret"))
                .isInstanceOf(BusinessException.class);
        authService.changePassword(current.user().id(), current.sessionId(), PW, "brand-new-secret");

        assertThat(sessionService.authenticate(here)).isPresent();
        assertThat(sessionService.authenticate(other)).isEmpty();
    }

    @Test
    void 관리자_등급은_화면에서_주거나_뺏을_수_없다() {
        signup("hong");
        User hong = users.findByLoginId("hong").orElseThrow();

        assertThat(adminService.changeRole(hong.publicId(), UserRole.RESPONSIBLE).role()).isEqualTo(UserRole.RESPONSIBLE);
        assertThatThrownBy(() -> adminService.changeRole(hong.publicId(), UserRole.ADMIN)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> adminService.changeRole(admin.publicId(), UserRole.MEMBER)).isInstanceOf(BusinessException.class);
    }
}
