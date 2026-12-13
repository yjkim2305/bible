package io.life.bible.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDto(
        @NotBlank @Size(min = 1, max = 30) String name,
        // 회원 로그인 키(이름+소속, 예: "43남"). 관리자 로그인 시에는 비운다.
        @Size(max = 20) String cohort,
        // 관리자 로그인 시에만 필요. 회원은 비워둔다.
        @Size(max = 100) String password,
        // 자동로그인 체크 시 true → refresh 토큰(30일) 쿠키 발급. 생략·null 이면 false(세션 한정).
        // Boolean 인 이유: Jackson 3 은 primitive 에 null 을 넣으면 400 을 낸다.
        Boolean rememberMe
) {
}
