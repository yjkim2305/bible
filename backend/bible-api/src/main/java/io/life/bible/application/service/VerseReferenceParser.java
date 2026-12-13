package io.life.bible.application.service;

import io.life.bible.domain.BookNameAliases;
import io.life.bible.domain.VerseReference;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 절 참조 문자열 파서. 저장소를 모르는 순수 로직이라 단독 테스트가 가능하다
 * (실제 장·절이 존재하는지는 {@link BibleReadService} 가 본문을 보고 판정한다).
 *
 * <p>받는 형태 — 공백 유무 무관:
 * <pre>
 *   창                 → 창세기 1장 (권만 주면 1장)
 *   창1 · 창세기 1장     → 창세기 1장 전체
 *   창1:1 · 창세기 1장 1절 → 창세기 1장 1절
 *   창1:1-3 · 창1:1~3   → 창세기 1장 1~3절
 *   시23편              → 시편 23장 ("편"도 장 구분자로 받는다)
 *   창1:1, 요3:16       → 쉼표·세미콜론으로 여러 건
 * </pre>
 *
 * <p>권 이름은 <b>가장 긴 별칭부터</b> 맞춘다 — "요일1:1"을 "요"(요한복음)로 먼저 자르면
 * 요한일서가 영영 안 잡힌다. {@link BookNameAliases#sortedByLengthDesc()} 참고.
 */
@Component
public class VerseReferenceParser {

    /** 권 이름을 떼어낸 나머지: 장[:절[-끝절]] */
    private static final Pattern CHAPTER_VERSE =
            Pattern.compile("^(?<chapter>\\d{1,3})(?::(?<from>\\d{1,3})(?:-(?<to>\\d{1,3}))?)?$");

    /** 여러 참조 구분자 — 쉼표·세미콜론·가운뎃점 */
    private static final Pattern SEPARATOR = Pattern.compile("[,;·]");

    /** 긴 것부터 정렬된 별칭. 매 호출마다 정렬하지 않도록 한 번만 굳힌다. */
    private static final List<String> ALIASES_LONGEST_FIRST = BookNameAliases.sortedByLengthDesc();

    /**
     * 쉼표로 구분된 여러 참조를 한 번에 파싱. 해석 못 한 조각은 조용히 버린다 —
     * "창1:1, 아무말"에서 창세기까지 못 보여줄 이유는 없다.
     */
    public List<VerseReference> parseAll(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(SEPARATOR.split(raw))
                .map(this::parse)
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * 단일 참조 파싱. 형식이 아니면 {@link Optional#empty()} — 예외를 던지지 않는 이유는
     * 검색창 한 곳에서 "단어 검색"과 "절 참조"를 동시에 받기 때문이다.
     * 참조로 안 읽히면 그냥 단어 검색으로 흘려보낸다.
     */
    public Optional<VerseReference> parse(String raw) {
        String normalized = BookNameAliases.normalize(raw);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }

        for (String alias : ALIASES_LONGEST_FIRST) {
            if (!normalized.startsWith(alias)) {
                continue;
            }
            Optional<Integer> bookId = BookNameAliases.bookIdOf(alias);
            if (bookId.isEmpty()) {
                continue;
            }
            String rest = normalizeChapterVerse(normalized.substring(alias.length()));
            Optional<VerseReference> parsed = buildReference(bookId.get(), rest);
            if (parsed.isPresent()) {
                return parsed;
            }
            // 이 별칭으로는 뒤가 안 읽힌다 → 더 짧은 별칭으로 계속 시도.
            // ("요1서1:1" 을 "요" 로 잘라 "1서1:1" 이 남는 경우의 반대 방향 보정)
        }
        return Optional.empty();
    }

    private Optional<VerseReference> buildReference(int bookId, String rest) {
        if (rest.isEmpty()) {
            // 권만 준 경우 → 1장
            return Optional.of(VerseReference.wholeChapter(bookId, 1));
        }
        Matcher matcher = CHAPTER_VERSE.matcher(rest);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int chapter = Integer.parseInt(matcher.group("chapter"));
        if (chapter < 1) {
            return Optional.empty();
        }
        String from = matcher.group("from");
        if (from == null) {
            return Optional.of(VerseReference.wholeChapter(bookId, chapter));
        }
        int fromVerse = Integer.parseInt(from);
        String to = matcher.group("to");
        int toVerse = to == null ? fromVerse : Integer.parseInt(to);
        if (fromVerse < 1 || toVerse < fromVerse) {
            return Optional.empty();
        }
        return Optional.of(new VerseReference(bookId, chapter, fromVerse, toVerse));
    }

    /**
     * 권 이름을 뗀 나머지를 "장:절-절" 모양으로 통일한다.
     * 별칭 매칭 뒤에 실행해야 한다 — 먼저 하면 "시편"의 "편"이 장 구분자로 잘려나간다.
     */
    private String normalizeChapterVerse(String rest) {
        String s = rest
                .replace("제", "")
                .replace("장", ":")
                .replace("편", ":")
                .replace("절", "")
                .replace("~", "-")
                .replace("–", "-")   // en dash — 모바일 키보드에서 섞여 들어온다
                .replace("—", "-");  // em dash
        // "1장" → "1:" 처럼 남는 꼬리 구분자 제거
        while (s.endsWith(":") || s.endsWith("-")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
