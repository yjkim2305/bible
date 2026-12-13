package io.life.bible.application.dto;

import java.util.List;

/**
 * 절 참조 조회 결과 한 건. "창1:1-3" 같은 입력 하나에 대응한다.
 *
 * @param input     사용자가 친 원문 — 여러 참조를 한 번에 물었을 때 어느 입력의 결과인지 짝지으려면 필요하다
 * @param reference 정규화된 표시 주소 ("창세기 1장 1-3절")
 * @param fromVerse 장 전체 조회면 null
 */
public record ReferenceResponseDto(
        String input,
        String reference,
        int bookId,
        String bookName,
        String bookAbbr,
        int chapter,
        Integer fromVerse,
        Integer toVerse,
        List<VerseResponseDto> verses
) {
}
