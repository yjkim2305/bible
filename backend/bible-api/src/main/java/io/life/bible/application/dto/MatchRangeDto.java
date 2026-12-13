package io.life.bible.application.dto;

/**
 * 검색어가 본문에서 맞은 구간(문자 오프셋). 프론트가 하이라이트를 그릴 때 쓴다.
 * 서버가 HTML 을 만들어 내리지 않는 이유는 XSS 때문이다 — 본문은 평문으로만 나간다.
 */
public record MatchRangeDto(int start, int length) {
}
