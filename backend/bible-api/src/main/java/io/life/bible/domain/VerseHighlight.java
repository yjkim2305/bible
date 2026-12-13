package io.life.bible.domain;

import java.time.LocalDateTime;

/**
 * 절 하나에 칠한 형광펜. 사용자 · 권 · 장 · 절 조합이 유일하다 —
 * 같은 절에 두 색을 겹쳐 칠하는 건 지원하지 않는다(색을 바꾸면 덮어쓴다).
 */
public record VerseHighlight(
        Long userId,
        int bookId,
        int chapter,
        int verse,
        HighlightColor color,
        LocalDateTime updatedAt
) {

    public VerseHighlight {
        if (userId == null) {
            throw new IllegalArgumentException("사용자가 없습니다");
        }
        if (bookId < 1 || bookId > 66) {
            throw new IllegalArgumentException("권 번호는 1~66 이어야 합니다: " + bookId);
        }
        if (chapter < 1) {
            throw new IllegalArgumentException("장 번호는 1 이상이어야 합니다: " + chapter);
        }
        if (verse < 1) {
            throw new IllegalArgumentException("절 번호는 1 이상이어야 합니다: " + verse);
        }
        if (color == null) {
            throw new IllegalArgumentException("색이 없습니다");
        }
    }
}
