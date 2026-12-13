package io.life.bible.application.dto;

import java.util.List;

/**
 * 진도표의 한 줄 — 권 하나.
 *
 * <p>{@code completed} 는 파생값이지만 <b>메서드가 아니라 컴포넌트</b>여야 한다 —
 * record 의 추가 메서드는 Jackson 이 직렬화하지 않아 응답에서 통째로 빠진다.
 * 계산은 {@link #of} 에서 한 번만 한다.
 *
 * @param readChapters 읽은 장 번호만 담는다(오름차순). 안 읽은 장까지 보내면 66권이 1189개 항목이 된다
 */
public record BookReadingDto(
        int bookId,
        String name,
        String abbr,
        String testament,
        int chapterCount,
        int readCount,
        boolean completed,
        List<Integer> readChapters
) {

    public static BookReadingDto of(int bookId, String name, String abbr, String testament,
                                    int chapterCount, List<Integer> readChapters) {
        int readCount = readChapters.size();
        return new BookReadingDto(bookId, name, abbr, testament, chapterCount, readCount,
                chapterCount > 0 && readCount >= chapterCount, readChapters);
    }
}
