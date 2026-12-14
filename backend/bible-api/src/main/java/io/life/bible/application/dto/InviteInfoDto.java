package io.life.bible.application.dto;

import io.life.bible.domain.InvitePurpose;

import java.time.LocalDateTime;

/** 링크를 연 사람에게 보여줄 정보. 재설정 링크면 대상 회원의 아이디·이름(확인용). */
public record InviteInfoDto(
        InvitePurpose purpose,
        String loginId,
        String name,
        LocalDateTime expiresAt
) {
}
