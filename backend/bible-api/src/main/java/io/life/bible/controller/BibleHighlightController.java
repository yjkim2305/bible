package io.life.bible.controller;

import io.life.bible.application.dto.HighlightRequestDto;
import io.life.bible.application.dto.VerseHighlightDto;
import io.life.bible.application.service.BibleHighlightService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 절 형광펜. (인증 필요)
 *
 * <p><b>대상 사용자는 항상 토큰에서 온다.</b> 경로·본문으로 userId 를 받지 않는다.
 */
@RestController
@RequestMapping("/api/bible/highlights")
@RequiredArgsConstructor
public class BibleHighlightController {

    private final BibleHighlightService bibleHighlightService;

    private static Long userId(Authentication authentication) {
        return (Long) authentication.getPrincipal();
    }

    /** 내가 칠한 곳 전부(본문 포함) — 모아보기용. */
    @GetMapping
    public ResponseEntity<List<VerseHighlightDto>> all(Authentication authentication) {
        return ResponseEntity.ok(bibleHighlightService.getAllHighlights(userId(authentication)));
    }

    /** 한 장의 형광펜만 — 읽기 화면이 장을 넘길 때마다 부른다(본문은 빼고 위치·색만). */
    @GetMapping("/{book}/{chapter}")
    public ResponseEntity<List<VerseHighlightDto>> chapter(Authentication authentication,
                                                           @PathVariable String book,
                                                           @PathVariable int chapter) {
        return ResponseEntity.ok(
                bibleHighlightService.getChapterHighlights(userId(authentication), book, chapter));
    }

    /** 칠하기 · 색 바꾸기(멱등). */
    @PutMapping("/{book}/{chapter}/{verse}")
    public ResponseEntity<VerseHighlightDto> highlight(Authentication authentication,
                                                       @PathVariable String book,
                                                       @PathVariable int chapter,
                                                       @PathVariable int verse,
                                                       @Valid @RequestBody HighlightRequestDto request) {
        return ResponseEntity.ok(bibleHighlightService.highlight(
                userId(authentication), book, chapter, verse, request.color()));
    }

    /** 지우기. 칠해져 있지 않아도 204(멱등). */
    @DeleteMapping("/{book}/{chapter}/{verse}")
    public ResponseEntity<Void> erase(Authentication authentication,
                                      @PathVariable String book,
                                      @PathVariable int chapter,
                                      @PathVariable int verse) {
        bibleHighlightService.erase(userId(authentication), book, chapter, verse);
        return ResponseEntity.noContent().build();
    }
}
