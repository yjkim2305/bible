package io.life.bible.controller;

import io.life.bible.application.dto.InviteInfoDto;
import io.life.bible.application.dto.LoginRequestDto;
import io.life.bible.application.dto.LoginResult;
import io.life.bible.application.dto.PasswordResetRequestDto;
import io.life.bible.application.dto.SignupRequestDto;
import io.life.bible.application.dto.UserResponseDto;
import io.life.bible.application.service.AuthService;
import io.life.bible.application.service.SessionService;
import io.life.bible.infrastructure.security.ClientIp;
import io.life.bible.infrastructure.security.SessionCookieFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 로그인·로그아웃·초대 가입·비밀번호 재설정. 전부 미인증 상태에서 부른다(CSRF 토큰은 필요). */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SessionService sessionService;
    private final SessionCookieFactory cookieFactory;

    /**
     * CSRF 토큰 발급. 토큰을 읽는 순간 XSRF-TOKEN 쿠키가 응답에 실린다.
     * 프론트는 쿠키가 없을 때 첫 POST 전에 한 번 부른다.
     */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    /** 성공하면 세션 쿠키. 이미 갖고 있던 세션은 폐기한다(세션 고정 방지). */
    @PostMapping("/login")
    public ResponseEntity<UserResponseDto> login(
            @Valid @RequestBody LoginRequestDto dto,
            @CookieValue(name = SessionCookieFactory.COOKIE_NAME, required = false) String oldToken,
            HttpServletRequest request) {
        LoginResult result = authService.login(dto, ClientIp.of(request), request.getHeader(HttpHeaders.USER_AGENT));
        sessionService.revokeByToken(oldToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.create(result.sessionToken(),
                        sessionService.cookieMaxAge(result.rememberMe()), request.isSecure()).toString())
                .body(result.user());
    }

    /** 서버 세션을 지우고 쿠키도 만료시킨다. 세션이 없어도 204. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = SessionCookieFactory.COOKIE_NAME, required = false) String token,
            HttpServletRequest request) {
        sessionService.revokeByToken(token);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.clear(request.isSecure()).toString())
                .build();
    }

    /** 초대·재설정 링크를 열었을 때 유효한지와 표시 정보. */
    @GetMapping("/invites/{code}")
    public InviteInfoDto invite(@PathVariable String code) {
        return authService.inspectInvite(code);
    }

    @PostMapping("/signup")
    public ResponseEntity<UserResponseDto> signup(@Valid @RequestBody SignupRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(dto));
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequestDto dto) {
        authService.resetPassword(dto);
        return ResponseEntity.noContent().build();
    }
}
