package io.life.bible.domain;

import java.time.LocalDateTime;

/**
 * "이 장을 읽었다" 표시 하나. 사용자 · 권 · 장 조합이 유일하다.
 *
 * <p>읽은 장만 행으로 남긴다(안 읽은 장은 행이 없다) — 1189장 × 전 회원을 미리 깔면
 * 한 명 늘 때마다 1189행이 생긴다. 실제로 읽는 양은 그보다 훨씬 적다.
 *
 * @param userId   표시한 사람
 * @param bookId   권 번호 (1~66)
 * @param chapter  장 번호
 * @param readAt   표시한 시각
 */
public record ReadingMark(Long userId, int bookId, int chapter, LocalDateTime readAt) {

    public ReadingMark {
        if (userId == null) {
            throw new IllegalArgumentException("사용자가 없습니다");
        }
        if (bookId < 1 || bookId > 66) {
            throw new IllegalArgumentException("권 번호는 1~66 이어야 합니다: " + bookId);
        }
        if (chapter < 1) {
            throw new IllegalArgumentException("장 번호는 1 이상이어야 합니다: " + chapter);
        }
    }
}
