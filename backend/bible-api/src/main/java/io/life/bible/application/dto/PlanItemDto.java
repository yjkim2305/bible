package io.life.bible.application.dto;

/**
 * 하루치 배정의 한 항목 — 장 하나.
 *
 * @param read 이미 읽음 표시가 된 장인지. 읽기표와 같은 데이터라 여기서도 바로 보여준다
 */
public record PlanItemDto(
        int bookId,
        String bookName,
        String bookAbbr,
        int chapter,
        String reference,
        boolean read
) {
}
