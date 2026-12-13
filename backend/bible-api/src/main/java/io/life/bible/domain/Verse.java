package io.life.bible.domain;

/**
 * 성경 한 절. 본문은 불변 참조 데이터라 record 로 둔다(빌더가 필요한 가변 도메인 아님).
 *
 * @param number 절 번호 (1부터)
 * @param text   본문
 */
public record Verse(int number, String text) {

    public Verse {
        if (number < 1) {
            throw new IllegalArgumentException("절 번호는 1 이상이어야 합니다: " + number);
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("절 본문이 비어 있습니다: " + number + "절");
        }
    }
}
