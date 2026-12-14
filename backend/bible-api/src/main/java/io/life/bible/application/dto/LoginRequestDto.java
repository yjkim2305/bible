package io.life.bible.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDto(
        @NotBlank @Size(max = 20) String loginId,
        @NotBlank @Size(max = 100) String password,
        // true → 브라우저를 닫아도 유지되는 세션(쿠키 Max-Age). Boolean: Jackson 3 은 primitive 에 null 이면 400.
        Boolean rememberMe
) {
}
