package io.life.bible.domain;

/**
 * 파싱된 절 참조. "창1:1-3" · "창세기 1장 1절" 같은 입력의 구조화 결과.
 *
 * <p>절 범위가 없는 참조(장 전체, 예 "창1")는 {@code fromVerse == null && toVerse == null} 이다 —
 * 0 이나 1 로 채우면 "1장 전체"와 "1장 1절"을 구분할 수 없다.
 *
 * @param bookId    권 번호 (1~66)
 * @param chapter   장 번호
 * @param fromVerse 시작 절 (장 전체면 null)
 * @param toVerse   끝 절 (단절이면 fromVerse 와 같음, 장 전체면 null)
 */
public record VerseReference(int bookId, int chapter, Integer fromVerse, Integer toVerse) {

    public VerseReference {
        if (bookId < 1 || bookId > 66) {
            throw new IllegalArgumentException("권 번호는 1~66 이어야 합니다: " + bookId);
        }
        if (chapter < 1) {
            throw new IllegalArgumentException("장 번호는 1 이상이어야 합니다: " + chapter);
        }
        if ((fromVerse == null) != (toVerse == null)) {
            throw new IllegalArgumentException("절 범위는 시작·끝이 함께 있거나 함께 없어야 합니다");
        }
        if (fromVerse != null && fromVerse > toVerse) {
            throw new IllegalArgumentException("절 범위가 거꾸로입니다: " + fromVerse + "-" + toVerse);
        }
    }

    public static VerseReference wholeChapter(int bookId, int chapter) {
        return new VerseReference(bookId, chapter, null, null);
    }

    public static VerseReference singleVerse(int bookId, int chapter, int verse) {
        return new VerseReference(bookId, chapter, verse, verse);
    }

    public boolean isWholeChapter() {
        return fromVerse == null;
    }
}
