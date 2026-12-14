package io.life.bible.application.dto;

import io.life.bible.domain.InvitePurpose;

import java.time.LocalDateTime;

/** 관리 화면 목록. 코드 원문은 없다. status: ACTIVE·USED_UP·EXPIRED·REVOKED. */
public record InviteDto(
        Long id,
        InvitePurpose purpose,
        String memo,
        String targetName,
        int maxUses,
        int usedCount,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        String status
) {
}
