package io.life.bible.application.dto;

import java.time.LocalDateTime;

/**
 * 칠해진 절 하나.
 *
 * @param color YELLOW · GREEN · BLUE · PINK · PURPLE — 실제 색상값은 프론트 CSS 가 정한다
 * @param text  본문. "내가 칠한 곳 모아보기"에서 본문을 다시 조회하지 않도록 함께 담는다
 */
public record VerseHighlightDto(
        int bookId,
        String bookName,
        String bookAbbr,
        int chapter,
        int verse,
        String color,
        String reference,
        String text,
        LocalDateTime updatedAt
) {
}
