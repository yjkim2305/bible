package io.life.bible.application.dto;

/**
 * 이전/다음 장 이동 대상. 권 경계를 넘는다 — 창세기 50장의 다음은 출애굽기 1장이다.
 * 성경 맨 앞/맨 뒤에서는 null 로 내려 프론트가 버튼을 비활성화한다.
 */
public record ChapterNavDto(int bookId, String bookName, String bookAbbr, int chapter) {
}
