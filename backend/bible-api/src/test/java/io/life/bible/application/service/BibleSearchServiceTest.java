package io.life.bible.application.service;

import io.life.bible.application.dto.SearchHitDto;
import io.life.bible.application.dto.SearchResponseDto;
import io.life.bible.infrastructure.repository.ClasspathBibleRepository;
import io.life.bible.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 단어 검색. 특정 단어가 몇 절에서 나오는지는 번역본에 따라 달라지므로
 * 절대 개수를 박지 않고 <b>불변 관계</b>(구약+신약=전체, 필터가 실제로 걸리는지, 오프셋 정확도)를 검증한다.
 */
@DisplayName("성경 단어 검색")
class BibleSearchServiceTest {

    private static final String KEYWORD = "사랑";

    private static BibleSearchService service;

    @BeforeAll
    static void setUp() {
        ClasspathBibleRepository repository = new ClasspathBibleRepository();
        service = new BibleSearchService(repository);
    }

    @Test
    @DisplayName("검색 결과를 정경 순서로 돌려준다")
    void 정경_순서() {
        SearchResponseDto result = service.search(KEYWORD, null, null, 0, 50);

        assertThat(result.totalCount()).isPositive();
        assertThat(result.hits()).isSortedAccordingTo((a, b) -> {
            if (a.bookId() != b.bookId()) return Integer.compare(a.bookId(), b.bookId());
            if (a.chapter() != b.chapter()) return Integer.compare(a.chapter(), b.chapter());
            return Integer.compare(a.verse(), b.verse());
        });
    }

    @Test
    @DisplayName("하이라이트 오프셋이 본문의 실제 위치를 가리킨다")
    void 하이라이트_오프셋() {
        SearchResponseDto result = service.search(KEYWORD, null, null, 0, 50);

        assertThat(result.hits()).isNotEmpty();
        for (SearchHitDto hit : result.hits()) {
            assertThat(hit.matches()).isNotEmpty();
            for (var match : hit.matches()) {
                assertThat(hit.text().substring(match.start(), match.start() + match.length()))
                        .isEqualTo(KEYWORD);
            }
        }
    }

    @Test
    @DisplayName("구약 + 신약 = 전체")
    void 범위_필터() {
        long all = service.search(KEYWORD, null, null, 0, 1).totalCount();
        long old = service.search(KEYWORD, "OLD", null, 0, 1).totalCount();
        long recent = service.search(KEYWORD, "NEW", null, 0, 1).totalCount();

        assertThat(old + recent).isEqualTo(all);
        assertThat(service.search(KEYWORD, "OLD", null, 0, 50).hits())
                .allSatisfy(h -> assertThat(h.bookId()).isLessThanOrEqualTo(39));
        assertThat(service.search(KEYWORD, "NEW", null, 0, 50).hits())
                .allSatisfy(h -> assertThat(h.bookId()).isGreaterThanOrEqualTo(40));
    }

    @Test
    @DisplayName("권 한정 검색 — 이름·약칭·번호 모두 받는다")
    void 권_한정() {
        long byAbbr = service.search(KEYWORD, null, "요일", 0, 1).totalCount();
        long byName = service.search(KEYWORD, null, "요한일서", 0, 1).totalCount();
        long byId = service.search(KEYWORD, null, "62", 0, 1).totalCount();

        assertThat(byAbbr).isEqualTo(byName).isEqualTo(byId).isPositive();
        assertThat(service.search(KEYWORD, null, "요일", 0, 50).hits())
                .allSatisfy(h -> assertThat(h.bookId()).isEqualTo(62));
    }

    @Test
    @DisplayName("모르는 권으로 한정하면 400 — 언박싱 NPE 로 500 이 되면 안 된다")
    void 모르는_권은_400() {
        assertThatThrownBy(() -> service.search(KEYWORD, null, "없는책", 0, 20))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("페이지네이션 — 다음 쪽은 다른 절이고 마지막 쪽은 hasNext=false")
    void 페이지네이션() {
        SearchResponseDto first = service.search(KEYWORD, null, null, 0, 5);
        SearchResponseDto second = service.search(KEYWORD, null, null, 1, 5);

        assertThat(first.hits()).hasSize(5);
        assertThat(first.hasNext()).isTrue();
        assertThat(first.hits()).extracting(SearchHitDto::reference)
                .doesNotContainAnyElementsOf(second.hits().stream().map(SearchHitDto::reference).toList());

        int lastPage = (int) ((first.totalCount() - 1) / 5);
        assertThat(service.search(KEYWORD, null, null, lastPage, 5).hasNext()).isFalse();
    }

    @Test
    @DisplayName("페이지 범위를 넘어가면 빈 결과(예외 아님)")
    void 범위_밖_페이지() {
        SearchResponseDto result = service.search(KEYWORD, null, null, 100_000, 20);

        assertThat(result.hits()).isEmpty();
        assertThat(result.totalCount()).isPositive();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("빈 검색어·과도하게 긴 검색어·잘못된 범위는 400")
    void 잘못된_입력() {
        assertThatThrownBy(() -> service.search("  ", null, null, 0, 20))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.search("가".repeat(51), null, null, 0, 20))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.search(KEYWORD, "MIDDLE", null, 0, 20))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("찾는 단어가 없으면 빈 결과")
    void 결과_없음() {
        SearchResponseDto result = service.search("zzzzz없는단어zzzzz", null, null, 0, 20);

        assertThat(result.totalCount()).isZero();
        assertThat(result.hits()).isEmpty();
    }
}
