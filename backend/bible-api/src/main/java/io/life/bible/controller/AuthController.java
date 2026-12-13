package io.life.bible.controller;

import io.life.bible.application.dto.LoginRequestDto;
import io.life.bible.application.dto.LoginResponseDto;
import io.life.bible.application.dto.LoginResult;
import io.life.bible.application.dto.RefreshResult;
import io.life.bible.application.dto.RosterGroupDto;
import io.life.bible.application.dto.TokenResponseDto;
import io.life.bible.application.service.AuthService;
import io.life.bible.infrastructure.web.AuthCookieFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 로그인·자동로그인(refresh)·로그아웃·로스터. 전부 공개(/api/auth/** permitAll). */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthCookieFactory cookieFactory;

    /** 자동로그인이면 refresh 토큰을 HttpOnly 쿠키로 내려준다. */
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto dto, HttpServletRequest request) {
        LoginResult result = authService.login(dto);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.refreshToken() != null) {
            builder.header(HttpHeaders.SET_COOKIE, cookieFactory.create(result.refreshToken(), request.isSecure()).toString());
        }
        return builder.body(result.response());
    }

    @GetMapping("/roster")
    public List<RosterGroupDto> roster() {
        return authService.roster();
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponseDto> refresh(
            @CookieValue(name = AuthCookieFactory.COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        RefreshResult result = authService.refresh(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.create(result.refreshToken(), request.isSecure()).toString())
                .body(new TokenResponseDto(result.accessToken()));
    }

    /** refresh 쿠키를 즉시 만료시킨다. access 토큰은 클라이언트가 버린다. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.clear(request.isSecure()).toString())
                .build();
    }
}
