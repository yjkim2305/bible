package io.life.bible.domain;

/**
 * 통독 범위. 신약만 먼저 도는 사람이 흔해서 갈라둔다.
 */
public enum PlanScope {
    ALL,
    OLD,
    NEW;

    /** 이 범위에 그 권이 들어가는지 — 구약 1~39 / 신약 40~66. */
    public boolean includes(int bookId) {
        return switch (this) {
            case ALL -> true;
            case OLD -> bookId <= 39;
            case NEW -> bookId >= 40;
        };
    }
}
