package io.life.bible.domain;

/**
 * 형광펜 색. 자유 문자열(#rrggbb)이 아니라 열거형인 이유 —
 * 프론트가 다크모드·대비까지 고려한 팔레트를 CSS 에서 관리하고, 서버는 "어느 색인지"만 저장한다.
 * 임의 색을 받으면 읽을 수 없는 조합(검은 배경에 검은 글씨)이 저장될 수 있다.
 */
public enum HighlightColor {
    YELLOW,
    GREEN,
    BLUE,
    PINK,
    PURPLE
}
