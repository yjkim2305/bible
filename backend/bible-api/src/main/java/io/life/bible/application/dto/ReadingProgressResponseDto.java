package io.life.bible.application.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 개인 성경읽기표 전체. 화면 하나가 이 응답으로 완결되도록 66권을 모두 담는다
 * (읽은 장만 실어 보내므로 다 읽어도 수 KB).
 *
 * @param readCount    읽은 장 수 (전체 1189 중)
 * @param oldReadCount 구약에서 읽은 장 수 — 구약/신약 진행률을 따로 보여주기 위해
 * @param lastReadAt   가장 최근 표시 시각. 표시가 하나도 없으면 null
 */
public record ReadingProgressResponseDto(
        int totalChapters,
        int readCount,
        int oldTotalChapters,
        int oldReadCount,
        int newTotalChapters,
        int newReadCount,
        LocalDateTime lastReadAt,
        List<BookReadingDto> books
) {
}
