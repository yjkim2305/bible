package io.life.bible.controller;

import io.life.bible.application.dto.ChangePasswordRequestDto;
import io.life.bible.application.dto.UserResponseDto;
import io.life.bible.application.service.AuthService;
import io.life.bible.infrastructure.security.SessionAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    /** 대상은 항상 세션의 사용자 — 경로로 다른 사람을 지정하는 엔드포인트는 두지 않는다. */
    @GetMapping("/me")
    public UserResponseDto me(Authentication authentication) {
        return authService.me((Long) authentication.getPrincipal());
    }

    /** 내 비밀번호 변경. 이 기기만 로그인 유지, 다른 기기는 로그아웃된다. */
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(Authentication authentication,
                                               @Valid @RequestBody ChangePasswordRequestDto dto,
                                               HttpServletRequest request) {
        authService.changePassword((Long) authentication.getPrincipal(),
                (String) request.getAttribute(SessionAuthenticationFilter.SESSION_ID_ATTR),
                dto.currentPassword(), dto.newPassword());
        return ResponseEntity.noContent().build();
    }
}
