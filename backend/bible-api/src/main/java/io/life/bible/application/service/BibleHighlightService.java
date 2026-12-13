package io.life.bible.application.service;

import io.life.bible.application.dto.VerseHighlightDto;
import io.life.bible.application.repository.BibleRepository;
import io.life.bible.application.repository.VerseHighlightRepository;
import io.life.bible.domain.Book;
import io.life.bible.domain.BookNameAliases;
import io.life.bible.domain.Chapter;
import io.life.bible.domain.HighlightColor;
import io.life.bible.domain.Verse;
import io.life.bible.domain.VerseHighlight;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 절 형광펜 — 개인이 절에 색을 칠한다.
 *
 * <p><b>개인 데이터다.</b> userId 는 항상 JWT 에서 온다. 남의 형광펜을 보거나 고치는 경로를 만들지 말 것.
 */
@Service
@RequiredArgsConstructor
public class BibleHighlightService {

    private final BibleRepository bibleRepository;
    private final VerseHighlightRepository highlightRepository;

    /**
     * 한 장의 형광펜. 읽기 화면이 매번 부르므로 본문은 담지 않고 위치·색만 돌려준다
     * (본문은 이미 장 응답으로 갖고 있다).
     */
    public List<VerseHighlightDto> getChapterHighlights(Long userId, String bookKey, int chapter) {
        Book book = resolveBook(bookKey);
        return highlightRepository.findByUserAndChapter(userId, book.id(), chapter).stream()
                .map(h -> toDto(h, book, null))
                .toList();
    }

    /**
     * 내가 칠한 곳 전부 — 본문까지 담아 돌려준다(모아보기 화면이 장을 하나씩 조회하지 않도록).
     */
    public List<VerseHighlightDto> getAllHighlights(Long userId) {
        return highlightRepository.findAllByUser(userId).stream()
                .map(h -> bibleRepository.findBook(h.bookId())
                        .map(book -> toDto(h, book, findText(book, h.chapter(), h.verse())))
                        .orElse(null))
                .filter(dto -> dto != null)
                .toList();
    }

    /**
     * 칠하기. 이미 칠해져 있으면 색만 바뀐다.
     */
    public VerseHighlightDto highlight(Long userId, String bookKey, int chapter, int verse, String colorName) {
        Book book = resolveBook(bookKey);
        requireVerse(book, chapter, verse);
        HighlightColor color = parseColor(colorName);

        VerseHighlight mark = new VerseHighlight(userId, book.id(), chapter, verse, color, LocalDateTime.now());
        highlightRepository.save(mark);
        return toDto(mark, book, null);
    }

    public void erase(Long userId, String bookKey, int chapter, int verse) {
        Book book = resolveBook(bookKey);
        highlightRepository.delete(userId, book.id(), chapter, verse);
    }

    private HighlightColor parseColor(String colorName) {
        try {
            return HighlightColor.valueOf(colorName.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "색은 YELLOW · GREEN · BLUE · PINK · PURPLE 중 하나여야 합니다.");
        }
    }

    private VerseHighlightDto toDto(VerseHighlight h, Book book, String text) {
        return new VerseHighlightDto(
                book.id(), book.name(), book.abbr(),
                h.chapter(), h.verse(), h.color().name(),
                "%s %d장 %d절".formatted(book.name(), h.chapter(), h.verse()),
                text,
                h.updatedAt());
    }

    private String findText(Book book, int chapter, int verse) {
        return book.chapter(chapter)
                .flatMap(c -> c.verse(verse))
                .map(Verse::text)
                .orElse(null);
    }

    private void requireVerse(Book book, int chapter, int verse) {
        Optional<Chapter> found = book.chapter(chapter);
        if (found.isEmpty()) {
            throw new NotFoundException(ErrorCode.BIBLE_CHAPTER_NOT_FOUND,
                    "%s %d장은 없습니다(1~%d장).".formatted(book.name(), chapter, book.chapterCount()));
        }
        if (found.get().verse(verse).isEmpty()) {
            throw new NotFoundException(ErrorCode.BIBLE_CHAPTER_NOT_FOUND,
                    "%s %d장 %d절은 없습니다.".formatted(book.name(), chapter, verse));
        }
    }

    /**
     * 권 번호 · 이름 · 약칭 모두 받는다. 삼항으로 합치면 int/Integer 승격 때문에
     * null 브랜치에서 언박싱 NPE 가 난다 — if/else 로 푼다.
     */
    private Book resolveBook(String bookKey) {
        if (bookKey == null || bookKey.isBlank()) {
            throw new NotFoundException(ErrorCode.BIBLE_BOOK_NOT_FOUND, "권을 지정해주세요.");
        }
        String key = bookKey.trim();
        Integer bookId;
        if (key.matches("\\d{1,3}")) {
            bookId = Integer.valueOf(key);
        } else {
            bookId = BookNameAliases.bookIdOf(BookNameAliases.normalize(key)).orElse(null);
        }
        if (bookId == null) {
            throw new NotFoundException(ErrorCode.BIBLE_BOOK_NOT_FOUND,
                    "'%s' 은(는) 성경 66권에서 찾을 수 없습니다.".formatted(bookKey));
        }
        return bibleRepository.findBook(bookId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.BIBLE_BOOK_NOT_FOUND,
                        "'%s' 은(는) 성경 66권에서 찾을 수 없습니다.".formatted(bookKey)));
    }
}
