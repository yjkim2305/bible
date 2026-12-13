package io.life.bible.application.dto;

/**
 * 목차 화면용 권 정보. 본문은 담지 않는다 — 66권 전체를 한 번에 내리는 응답이라
 * 여기에 절이 섞이면 목차 하나에 5MB 가 나간다.
 */
public record BookResponseDto(
        int id,
        String name,
        String abbr,
        String testament,
        int chapterCount,
        int verseCount
) {
}
