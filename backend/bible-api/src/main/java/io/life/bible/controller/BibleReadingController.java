package io.life.bible.controller;

import io.life.bible.application.dto.ChapterBatchRequestDto;
import io.life.bible.application.dto.ReadingProgressResponseDto;
import io.life.bible.application.service.BibleReadingService;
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

/**
 * 개인 성경읽기표. (인증 필요)
 *
 * <p><b>대상 사용자는 항상 토큰에서 온다.</b> 경로·본문으로 userId 를 받지 않으므로
 * 남의 진도를 조회하거나 고칠 수 있는 입구가 없다. 그런 파라미터를 추가하지 말 것.
 *
 * <p>표시/해제 응답으로 갱신된 진도표 전체를 돌려준다 — 프론트가 재조회 없이 화면을 갱신한다
 * (모바일에서 한 장 누를 때마다 왕복 두 번이면 체감이 느리다).
 */
@RestController
@RequestMapping("/api/bible/reading")
@RequiredArgsConstructor
public class BibleReadingController {

    private final BibleReadingService bibleReadingService;

    private static Long userId(Authentication authentication) {
        return (Long) authentication.getPrincipal();
    }

    @GetMapping
    public ResponseEntity<ReadingProgressResponseDto> myProgress(Authentication authentication) {
        return ResponseEntity.ok(bibleReadingService.getProgress(userId(authentication)));
    }

    /** 장 하나 읽음 표시. 이미 표시돼 있어도 200(멱등). */
    @PutMapping("/{book}/{chapter}")
    public ResponseEntity<ReadingProgressResponseDto> mark(Authentication authentication,
                                                           @PathVariable String book,
                                                           @PathVariable int chapter) {
        return ResponseEntity.ok(bibleReadingService.mark(userId(authentication), book, chapter));
    }

    @DeleteMapping("/{book}/{chapter}")
    public ResponseEntity<ReadingProgressResponseDto> unmark(Authentication authentication,
                                                             @PathVariable String book,
                                                             @PathVariable int chapter) {
        return ResponseEntity.ok(bibleReadingService.unmark(userId(authentication), book, chapter));
    }

    /**
     * 여러 장 한 번에 표시/해제 — 폰에서 칸을 쭉 끌었을 때 손을 뗄 때 한 번만 호출한다.
     * 장마다 요청을 보내면 40장 끌 때 40번이 나간다.
     */
    @PutMapping("/{book}/chapters")
    public ResponseEntity<ReadingProgressResponseDto> markChapters(
            Authentication authentication,
            @PathVariable String book,
            @Valid @RequestBody ChapterBatchRequestDto request) {
        return ResponseEntity.ok(bibleReadingService.markChapters(
                userId(authentication), book, request.chapters(), request.read()));
    }

    /** 권 전체 표시 — 이미 읽은 권을 장 수만큼 누르게 하지 않기 위해. */
    @PutMapping("/{book}")
    public ResponseEntity<ReadingProgressResponseDto> markBook(Authentication authentication,
                                                               @PathVariable String book) {
        return ResponseEntity.ok(bibleReadingService.markBook(userId(authentication), book));
    }

    @DeleteMapping("/{book}")
    public ResponseEntity<ReadingProgressResponseDto> unmarkBook(Authentication authentication,
                                                                 @PathVariable String book) {
        return ResponseEntity.ok(bibleReadingService.unmarkBook(userId(authentication), book));
    }

    /** 전체 초기화. 되돌릴 수 없다 — 프론트에서 확인 대화상자를 반드시 거친다. */
    @DeleteMapping
    public ResponseEntity<ReadingProgressResponseDto> reset(Authentication authentication) {
        return ResponseEntity.ok(bibleReadingService.reset(userId(authentication)));
    }
}
