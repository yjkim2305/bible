package io.life.bible.application.dto;

import java.util.List;

/**
 * 장 본문 화면 응답. 읽기 화면이 이 응답 하나로 완결되도록
 * 권 정보·장 수·앞뒤 이동 대상까지 함께 담는다(추가 요청 왕복 제거 — 모바일 체감 차이가 크다).
 */
public record ChapterResponseDto(
        int bookId,
        String bookName,
        String bookAbbr,
        String testament,
        int chapter,
        int chapterCount,
        ChapterNavDto prev,
        ChapterNavDto next,
        List<VerseResponseDto> verses
) {
}
