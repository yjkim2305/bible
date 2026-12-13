package io.life.bible.controller;

import io.life.bible.application.dto.UserResponseDto;
import io.life.bible.application.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    /** 대상은 항상 토큰의 사용자 — 경로로 다른 사람을 지정하는 엔드포인트는 두지 않는다. */
    @GetMapping("/me")
    public UserResponseDto me(Authentication authentication) {
        return authService.me((Long) authentication.getPrincipal());
    }
}
