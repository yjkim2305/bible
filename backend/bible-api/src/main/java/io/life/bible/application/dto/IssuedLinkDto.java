package io.life.bible.application.dto;

import io.life.bible.domain.InvitePurpose;

import java.time.LocalDateTime;

/** 발급 직후 한 번만 내려가는 코드 원문. 서버는 해시만 가지므로 다시 볼 수 없다. */
public record IssuedLinkDto(
        Long id,
        InvitePurpose purpose,
        String code,
        LocalDateTime expiresAt // null = 무제한
) {
}
