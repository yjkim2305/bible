package io.life.bible.domain;

public enum UserRole {
    MEMBER,
    /** 책임자 — 회장·부회장·총무. 관리자 권한은 없고 등급 표시용. */
    RESPONSIBLE,
    ADMIN
}
