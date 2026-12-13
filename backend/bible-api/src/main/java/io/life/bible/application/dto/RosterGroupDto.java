package io.life.bible.application.dto;

import java.util.List;

/** 로그인 화면 드롭다운용 로스터. 소속별 회원 이름 목록. */
public record RosterGroupDto(String cohort, List<String> names) {
}
