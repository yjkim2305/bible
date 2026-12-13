package io.life.bible.application.dto;

import java.util.List;

/**
 * 단어 검색 응답 (페이지 단위).
 *
 * @param totalCount 전체 매치 절 수 — 페이지에 잘린 개수가 아니라 총계다("1,234절에서 발견" 표시용)
 * @param hasNext    다음 페이지 존재 여부. 무한 스크롤 판정에 쓴다
 */
public record SearchResponseDto(
        String query,
        long totalCount,
        int page,
        int size,
        boolean hasNext,
        List<SearchHitDto> hits
) {
}
