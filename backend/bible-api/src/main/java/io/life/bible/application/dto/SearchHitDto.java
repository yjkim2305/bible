package io.life.bible.application.dto;

import java.util.List;

/**
 * 단어 검색 결과 한 건. 절 단위다.
 *
 * @param reference 표시용 주소 ("창세기 1장 1절")
 * @param matches   검색어가 맞은 구간들 — 한 절에 여러 번 나오면 여러 개
 */
public record SearchHitDto(
        int bookId,
        String bookName,
        String bookAbbr,
        String testament,
        int chapter,
        int verse,
        String text,
        String reference,
        List<MatchRangeDto> matches
) {
}
