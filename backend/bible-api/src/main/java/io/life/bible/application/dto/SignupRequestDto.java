package io.life.bible.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 초대 링크로 가입. 아이디·비밀번호 규칙은 서비스(CredentialPolicy)에서 본다. */
public record SignupRequestDto(
        @NotBlank @Size(max = 100) String code,
        @NotBlank @Size(max = 20) String loginId,
        @NotBlank @Size(max = 100) String password,
        @NotBlank @Size(max = 30) String name
) {
}
