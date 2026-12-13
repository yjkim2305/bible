package io.life.bible.application.service;

import io.life.bible.application.dto.BookReadingDto;
import io.life.bible.application.dto.ReadingProgressResponseDto;
import io.life.bible.application.repository.BibleRepository;
import io.life.bible.application.repository.ReadingMarkRepository;
import io.life.bible.domain.Book;
import io.life.bible.domain.BookNameAliases;
import io.life.bible.domain.Chapter;
import io.life.bible.domain.ReadingMark;
import io.life.bible.domain.Testament;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 개인 성경읽기표 — 어느 장을 읽었는지 표시하고 진행률을 낸다.
 *
 * <p><b>개인 데이터다.</b> 사용자 자기 것만 읽고 쓴다 — userId 는 항상 JWT 에서 오고
 * 요청 본문/경로로 받지 않는다. 남의 진도를 보거나 고칠 수 있는 경로를 만들지 말 것.
 */
@Service
@RequiredArgsConstructor
public class BibleReadingService {

    private final BibleRepository bibleRepository;
    private final ReadingMarkRepository readingMarkRepository;

    /**
     * 내 진도표. 66권 전체를 돌려주되 읽은 장 번호만 실어 보낸다.
     */
    public ReadingProgressResponseDto getProgress(Long userId) {
        // 조회는 한 번만 — 진도표는 매 표시마다 다시 그려지므로 왕복을 늘리면 그대로 체감된다.
        List<ReadingMark> marks = readingMarkRepository.findAllByUser(userId);

        // 권별 읽은 장 집합. TreeSet 이라 응답의 장 번호가 정렬돼 나간다.
        Map<Integer, TreeSet<Integer>> readByBook = marks.stream()
                .collect(Collectors.groupingBy(
                        ReadingMark::bookId,
                        Collectors.mapping(ReadingMark::chapter, Collectors.toCollection(TreeSet::new))));

        LocalDateTime lastReadAt = marks.stream()
                .map(ReadingMark::readAt)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        List<BookReadingDto> books = bibleRepository.findAllBooks().stream()
                .map(book -> toBookDto(book, readByBook.getOrDefault(book.id(), new TreeSet<>())))
                .toList();

        int oldTotal = sumChapters(books, Testament.OLD);
        int newTotal = sumChapters(books, Testament.NEW);
        int oldRead = sumRead(books, Testament.OLD);
        int newRead = sumRead(books, Testament.NEW);

        return new ReadingProgressResponseDto(
                oldTotal + newTotal,
                oldRead + newRead,
                oldTotal, oldRead,
                newTotal, newRead,
                lastReadAt,
                books);
    }

    /**
     * 장 하나 표시. 이미 표시돼 있으면 아무 일도 없다(멱등).
     */
    public ReadingProgressResponseDto mark(Long userId, String bookKey, int chapter) {
        Book book = resolveBook(bookKey);
        requireChapter(book, chapter);
        readingMarkRepository.mark(new ReadingMark(userId, book.id(), chapter, LocalDateTime.now()));
        return getProgress(userId);
    }

    public ReadingProgressResponseDto unmark(Long userId, String bookKey, int chapter) {
        Book book = resolveBook(bookKey);
        requireChapter(book, chapter);
        readingMarkRepository.unmark(userId, book.id(), chapter);
        return getProgress(userId);
    }

    /**
     * 여러 장 한 번에 표시/해제 — 폰에서 칸을 쭉 끌었을 때.
     *
     * <p>실제로 없는 장 번호는 <b>거부하지 않고 걸러낸다.</b> 손가락 궤적으로 만들어진 목록이라
     * 경계에서 이상한 값이 하나 섞였다고 40장짜리 동작 전체를 실패시키는 건 손해다.
     */
    public ReadingProgressResponseDto markChapters(Long userId, String bookKey,
                                                   List<Integer> chapters, boolean read) {
        Book book = resolveBook(bookKey);
        List<Integer> valid = chapters.stream()
                .distinct()
                .filter(c -> c != null && book.chapter(c).isPresent())
                .toList();
        if (valid.isEmpty()) {
            return getProgress(userId);
        }
        if (read) {
            LocalDateTime now = LocalDateTime.now();
            readingMarkRepository.markAll(valid.stream()
                    .map(c -> new ReadingMark(userId, book.id(), c, now))
                    .toList());
        } else {
            readingMarkRepository.unmarkChapters(userId, book.id(), valid);
        }
        return getProgress(userId);
    }

    /**
     * 권 전체 표시 — "창세기는 예전에 다 읽었다" 를 50번 눌러 입력하게 두지 않기 위해.
     */
    public ReadingProgressResponseDto markBook(Long userId, String bookKey) {
        Book book = resolveBook(bookKey);
        LocalDateTime now = LocalDateTime.now();
        readingMarkRepository.markAll(book.chapters().stream()
                .map(c -> new ReadingMark(userId, book.id(), c.number(), now))
                .toList());
        return getProgress(userId);
    }

    public ReadingProgressResponseDto unmarkBook(Long userId, String bookKey) {
        Book book = resolveBook(bookKey);
        readingMarkRepository.unmarkBook(userId, book.id());
        return getProgress(userId);
    }

    /**
     * 전체 초기화(통독을 새로 시작할 때). 되돌릴 수 없으므로 화면에서 반드시 한 번 더 확인받는다.
     */
    public ReadingProgressResponseDto reset(Long userId) {
        readingMarkRepository.unmarkAll(userId);
        return getProgress(userId);
    }

    private BookReadingDto toBookDto(Book book, Set<Integer> readChapters) {
        return BookReadingDto.of(
                book.id(),
                book.name(),
                book.abbr(),
                book.testament().name(),
                book.chapterCount(),
                List.copyOf(readChapters));
    }

    private int sumChapters(List<BookReadingDto> books, Testament testament) {
        return books.stream()
                .filter(b -> b.testament().equals(testament.name()))
                .mapToInt(BookReadingDto::chapterCount)
                .sum();
    }

    private int sumRead(List<BookReadingDto> books, Testament testament) {
        return books.stream()
                .filter(b -> b.testament().equals(testament.name()))
                .mapToInt(BookReadingDto::readCount)
                .sum();
    }

    private void requireChapter(Book book, int chapter) {
        Chapter found = book.chapter(chapter).orElse(null);
        if (found == null) {
            throw new NotFoundException(ErrorCode.BIBLE_CHAPTER_NOT_FOUND,
                    "%s %d장은 없습니다(1~%d장).".formatted(book.name(), chapter, book.chapterCount()));
        }
    }

    /**
     * 권 번호(1~66) · 이름 · 약칭 모두 받는다. 삼항으로 합치면 int/Integer 승격 때문에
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
