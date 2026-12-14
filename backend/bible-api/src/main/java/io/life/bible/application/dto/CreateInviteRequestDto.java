package io.life.bible.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** 가입 초대 발급. maxUses 생략 = 1회용, validDays 생략(null) = 무제한. */
public record CreateInviteRequestDto(
        @Size(max = 100) String memo,
        @Min(1) @Max(200) Integer maxUses,
        @Min(1) @Max(30) Integer validDays
) {
}
