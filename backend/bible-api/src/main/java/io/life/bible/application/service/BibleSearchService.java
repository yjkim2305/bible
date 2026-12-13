package io.life.bible.application.service;

import io.life.bible.application.dto.MatchRangeDto;
import io.life.bible.application.dto.SearchHitDto;
import io.life.bible.application.dto.SearchResponseDto;
import io.life.bible.application.repository.BibleRepository;
import io.life.bible.domain.Book;
import io.life.bible.domain.BookNameAliases;
import io.life.bible.domain.Testament;
import io.life.bible.domain.VerseLocation;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 단어 검색. 전권 31,102절이 메모리에 있어 순차 스캔으로도 수 ms 안에 끝난다 —
 * 역색인을 두지 않는 이유는 한국어 형태소 분석 없이 만든 색인이 "사랑하시니" 같은
 * 활용형을 놓쳐 부분 문자열 검색보다 오히려 덜 찾기 때문이다.
 */
@Service
@RequiredArgsConstructor
public class BibleSearchService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final int MAX_QUERY_LENGTH = 50;
    /** 한 절에 같은 단어가 반복될 때 하이라이트 구간 상한 — 응답이 무한정 커지지 않도록. */
    private static final int MAX_MATCHES_PER_VERSE = 20;

    private final BibleRepository bibleRepository;

    /**
     * @param rawQuery  검색어 (부분 문자열 매칭)
     * @param scope     "OLD" · "NEW" · null(전체)
     * @param bookKey   특정 권으로 한정 ("창세기" · "창" · "1"), null 이면 전체
     * @param page      0-based
     * @param size      페이지 크기 (기본 20, 최대 100)
     */
    public SearchResponseDto search(String rawQuery, String scope, String bookKey, Integer page, Integer size) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        if (query.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "검색어를 입력해주세요.");
        }
        if (query.length() > MAX_QUERY_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "검색어는 %d자까지 입력할 수 있습니다.".formatted(MAX_QUERY_LENGTH));
        }

        int pageNumber = page == null || page < 0 ? 0 : page;
        int pageSize = size == null || size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);

        String needle = query.toLowerCase();
        Predicate<VerseLocation> inScope = scopeFilter(scope, bookKey);

        List<VerseLocation> matched = bibleRepository.allVerses().stream()
                .filter(inScope)
                .filter(v -> v.text().toLowerCase().contains(needle))
                .toList();

        long totalCount = matched.size();
        int from = Math.min(pageNumber * pageSize, matched.size());
        int to = Math.min(from + pageSize, matched.size());

        Map<Integer, String> testamentByBook = bibleRepository.findAllBooks().stream()
                .collect(Collectors.toMap(Book::id, b -> b.testament().name()));

        List<SearchHitDto> hits = matched.subList(from, to).stream()
                .map(v -> new SearchHitDto(
                        v.bookId(),
                        v.bookName(),
                        v.bookAbbr(),
                        testamentByBook.get(v.bookId()),
                        v.chapter(),
                        v.verse(),
                        v.text(),
                        v.displayReference(),
                        matchRanges(v.text(), needle)))
                .toList();

        return new SearchResponseDto(query, totalCount, pageNumber, pageSize, to < matched.size(), hits);
    }

    private Predicate<VerseLocation> scopeFilter(String scope, String bookKey) {
        Predicate<VerseLocation> filter = v -> true;

        if (bookKey != null && !bookKey.isBlank()) {
            // 삼항으로 합치면 int/Integer 혼합 승격 때문에 null 브랜치에서 언박싱 NPE 가 난다.
            Integer bookId;
            if (bookKey.matches("\\d{1,3}")) {
                bookId = Integer.valueOf(bookKey);
            } else {
                bookId = BookNameAliases.bookIdOf(BookNameAliases.normalize(bookKey)).orElse(null);
            }
            if (bookId == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT,
                        "'%s' 은(는) 성경 66권에서 찾을 수 없습니다.".formatted(bookKey));
            }
            int id = bookId;
            filter = filter.and(v -> v.bookId() == id);
        }

        if (scope != null && !scope.isBlank()) {
            Testament testament;
            try {
                testament = Testament.valueOf(scope.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "검색 범위는 OLD 또는 NEW 입니다.");
            }
            // 구약 1~39 / 신약 40~66 — 권 번호만으로 갈리므로 조회 없이 판정한다.
            filter = filter.and(testament == Testament.OLD
                    ? v -> v.bookId() <= 39
                    : v -> v.bookId() >= 40);
        }

        return filter;
    }

    /**
     * 검색어가 맞은 구간들. 대소문자 무시 비교를 하되 오프셋은 원문 기준이어야 하므로
     * 원문을 소문자화한 사본에서 위치를 찾는다(한글은 길이가 안 변한다).
     */
    private List<MatchRangeDto> matchRanges(String text, String needle) {
        List<MatchRangeDto> ranges = new ArrayList<>();
        String haystack = text.toLowerCase();
        int at = haystack.indexOf(needle);
        while (at >= 0 && ranges.size() < MAX_MATCHES_PER_VERSE) {
            ranges.add(new MatchRangeDto(at, needle.length()));
            at = haystack.indexOf(needle, at + needle.length());
        }
        return ranges;
    }
}
