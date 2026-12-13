package io.life.bible.domain;

/**
 * 절 하나의 위치 + 본문. 검색 결과·참조 조회 결과의 원소로 쓴다.
 * {@link Verse} 는 장 안에서의 번호만 알기 때문에, 결과 목록에는 권·장까지 붙은 이 타입이 필요하다.
 *
 * @param bookId   권 번호 (1~66)
 * @param bookName 권 이름 ("창세기") — 결과 렌더링·복사 문구에 매번 권을 다시 찾지 않도록 함께 담는다
 * @param bookAbbr 권 약칭 ("창")
 * @param chapter  장 번호
 * @param verse    절 번호
 * @param text     본문
 */
public record VerseLocation(
        int bookId,
        String bookName,
        String bookAbbr,
        int chapter,
        int verse,
        String text
) {

    /**
     * "창세기 1장 1절" 형태의 사람이 읽는 주소.
     */
    public String displayReference() {
        return "%s %d장 %d절".formatted(bookName, chapter, verse);
    }

    /**
     * "창1:1" 형태의 짧은 주소 — 공유 링크·복사 문구에 쓴다.
     */
    public String shortReference() {
        return "%s%d:%d".formatted(bookAbbr, chapter, verse);
    }
}
