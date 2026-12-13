package io.life.bible.application.dto;

/**
 * 절 하나. 장 본문·참조 조회 응답의 원소.
 */
public record VerseResponseDto(int verse, String text) {
}
