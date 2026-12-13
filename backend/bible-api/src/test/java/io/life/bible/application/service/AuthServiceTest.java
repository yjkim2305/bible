package io.life.bible.application.service;

import io.life.bible.application.dto.LoginRequestDto;
import io.life.bible.application.dto.LoginResult;
import io.life.bible.application.dto.RosterGroupDto;
import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.common.security.JwtTokenProvider;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtTokenProvider jwt = mock(JwtTokenProvider.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService authService;

    private final User member = new User(7L, "p-7", "홍길동", "43남", UserRole.MEMBER, null, null);
    private User admin;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, jwt, encoder);
        admin = new User(1L, "p-1", "관리자", null, UserRole.ADMIN, encoder.encode("secret"), null);
        when(jwt.createAccessToken(anyLong(), any())).thenReturn("access");
        when(jwt.createRefreshToken(anyLong())).thenReturn("refresh");
    }

    @Test
    void 회원은_이름과_소속으로_로그인하고_토큰의_사용자는_기존_id_다() {
        when(userRepository.findByNameAndCohort("홍길동", "43남")).thenReturn(Optional.of(member));

        LoginResult result = authService.login(new LoginRequestDto(" 홍길동 ", "43남", null, false));

        assertThat(result.response().accessToken()).isEqualTo("access");
        assertThat(result.response().user().id()).isEqualTo("p-7"); // 내부 PK 가 아니라 publicId
        assertThat(result.refreshToken()).isNull(); // 자동로그인 미체크 → 쿠키 없음
    }

    @Test
    void 로스터에_없는_회원은_거부한다_자동가입_없음() {
        when(userRepository.findByNameAndCohort("없는사람", "43남")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequestDto("없는사람", "43남", null, false)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void 관리자는_회원_탭으로_비밀번호_없이_들어올_수_없다() {
        User adminWithCohort = new User(1L, "p-1", "관리자", "43남", UserRole.ADMIN, "hash", null);
        when(userRepository.findByNameAndCohort("관리자", "43남")).thenReturn(Optional.of(adminWithCohort));

        assertThatThrownBy(() -> authService.login(new LoginRequestDto("관리자", "43남", null, false)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 관리자_비밀번호가_틀리면_거부한다() {
        when(userRepository.findFirstByNameAndRole("관리자", UserRole.ADMIN)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> authService.login(new LoginRequestDto("관리자", null, "wrong", false)))
                .isInstanceOf(BusinessException.class);
        assertThat(authService.login(new LoginRequestDto("관리자", null, "secret", true)).refreshToken())
                .isEqualTo("refresh");
    }

    @Test
    void 로스터는_관리자를_빼고_소속별로_정렬한다() {
        User b = new User(8L, "p-8", "김철수", "44남", UserRole.MEMBER, null, null);
        User a = new User(9L, "p-9", "가나다", "43남", UserRole.RESPONSIBLE, null, null);
        when(userRepository.findAll()).thenReturn(List.of(admin, b, member, a));

        List<RosterGroupDto> roster = authService.roster();

        assertThat(roster).extracting(RosterGroupDto::cohort).containsExactly("43남", "44남");
        assertThat(roster.getFirst().names()).containsExactly("가나다", "홍길동");
    }
}
