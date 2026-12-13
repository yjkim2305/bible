package io.life.bible.controller;

import io.life.bible.application.dto.BookResponseDto;
import io.life.bible.application.dto.ChapterResponseDto;
import io.life.bible.application.dto.ReferenceResponseDto;
import io.life.bible.application.dto.SearchResponseDto;
import io.life.bible.application.service.BibleReadService;
import io.life.bible.application.service.BibleSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/**
 * 성경 읽기·검색 API. (인증 필요 — CommonSecurityConfig 의 anyRequest().authenticated())
 *
 * <p>본문은 절대 바뀌지 않으므로 목차·장 본문 응답에 긴 캐시를 건다.
 * 모바일에서 장을 넘길 때마다 5KB 씩 다시 받지 않게 하는 게 체감상 가장 크다.
 * 검색 결과는 질의마다 달라 캐시하지 않는다.
 */
@RestController
@RequestMapping("/api/bible")
@RequiredArgsConstructor
public class BibleController {

    /** 본문 불변 → 브라우저 캐시 7일. private 인 이유는 인증된 응답이라 공용 프록시에 남으면 안 되기 때문. */
    private static final CacheControl IMMUTABLE_TEXT =
            CacheControl.maxAge(Duration.ofDays(7)).cachePrivate();

    private final BibleReadService bibleReadService;
    private final BibleSearchService bibleSearchService;

    /**
     * 66권 목차 (본문 제외).
     */
    @GetMapping("/books")
    public ResponseEntity<List<BookResponseDto>> books() {
        return ResponseEntity.ok()
                .cacheControl(IMMUTABLE_TEXT)
                .body(bibleReadService.getBooks());
    }

    /**
     * 장 본문. {@code book} 은 권 번호(1~66) · 이름("창세기") · 약칭("창") 모두 받는다.
     */
    @GetMapping("/books/{book}/chapters/{chapter}")
    public ResponseEntity<ChapterResponseDto> chapter(@PathVariable String book,
                                                      @PathVariable int chapter) {
        return ResponseEntity.ok()
                .cacheControl(IMMUTABLE_TEXT)
                .body(bibleReadService.getChapter(book, chapter));
    }

    /**
     * 단어 검색. 부분 문자열 매칭 + 하이라이트 구간 반환.
     *
     * @param q     검색어
     * @param scope OLD · NEW (생략 시 전체)
     * @param book  특정 권으로 한정 (생략 시 전체)
     */
    @GetMapping("/search")
    public ResponseEntity<SearchResponseDto> search(@RequestParam String q,
                                                    @RequestParam(required = false) String scope,
                                                    @RequestParam(required = false) String book,
                                                    @RequestParam(required = false) Integer page,
                                                    @RequestParam(required = false) Integer size) {
        return ResponseEntity.ok(bibleSearchService.search(q, scope, book, page, size));
    }

    /**
     * 절 참조 조회 — "창1:1-3" · "창세기 1장 1절" · "창1:1, 요3:16".
     * 해석 못 한 조각은 결과에서 빠지므로 빈 배열이 올 수 있다(404 아님).
     */
    @GetMapping("/refs")
    public ResponseEntity<List<ReferenceResponseDto>> refs(@RequestParam String q) {
        return ResponseEntity.ok()
                .cacheControl(IMMUTABLE_TEXT)
                .body(bibleReadService.getByReference(q));
    }

    /**
     * 입력이 절 참조로 읽히는지 미리보기. 검색창이 "이동"과 "검색" 중 무엇을 제안할지 정할 때 쓴다.
     */
    @GetMapping("/refs/probe")
    public ResponseEntity<Boolean> probe(@RequestParam String q) {
        return ResponseEntity.ok(bibleReadService.looksLikeReference(q));
    }
}
