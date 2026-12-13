package io.life.bible.application.service;

import io.life.bible.application.dto.BookResponseDto;
import io.life.bible.application.dto.ChapterNavDto;
import io.life.bible.application.dto.ChapterResponseDto;
import io.life.bible.application.dto.ReferenceResponseDto;
import io.life.bible.application.dto.VerseResponseDto;
import io.life.bible.application.mapper.BibleMapper;
import io.life.bible.application.repository.BibleRepository;
import io.life.bible.domain.Book;
import io.life.bible.domain.BookNameAliases;
import io.life.bible.domain.Chapter;
import io.life.bible.domain.Verse;
import io.life.bible.domain.VerseReference;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 성경 읽기 — 목차 · 장 본문 · 절 참조 조회.
 * 본문은 불변 인메모리 데이터라 트랜잭션도 캐시도 필요 없다.
 */
@Service
@RequiredArgsConstructor
public class BibleReadService {

    private final BibleRepository bibleRepository;
    private final BibleMapper bibleMapper;
    private final VerseReferenceParser referenceParser;

    /**
     * 66권 목차.
     */
    public List<BookResponseDto> getBooks() {
        return bibleMapper.toBookDtos(bibleRepository.findAllBooks());
    }

    /**
     * 권 번호(1~66) 또는 이름/약칭("창세기" · "창")으로 장 본문 조회.
     * 프론트 URL 이 /bible/창/1 처럼 사람이 읽는 주소를 쓰기 때문에 이름도 받는다.
     */
    public ChapterResponseDto getChapter(String bookKey, int chapterNumber) {
        Book book = resolveBook(bookKey);
        Chapter chapter = book.chapter(chapterNumber)
                .orElseThrow(() -> new NotFoundException(ErrorCode.BIBLE_CHAPTER_NOT_FOUND,
                        "%s %d장은 없습니다(1~%d장).".formatted(book.name(), chapterNumber, book.chapterCount())));

        return new ChapterResponseDto(
                book.id(),
                book.name(),
                book.abbr(),
                book.testament().name(),
                chapter.number(),
                book.chapterCount(),
                navTo(book, chapterNumber - 1),
                navTo(book, chapterNumber + 1),
                bibleMapper.toVerseDtos(chapter.verses())
        );
    }

    /**
     * "창1:1-3, 요3:16" 같은 참조 문자열 조회. 해석 못 한 조각·없는 장절은 결과에서 빠진다.
     */
    public List<ReferenceResponseDto> getByReference(String query) {
        return referenceParser.parseAll(query).stream()
                .map(ref -> toReferenceDto(query, ref))
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * 입력이 절 참조로 읽히는지 여부. 검색창이 "단어 검색"과 "절 이동" 중 무엇을 할지 고를 때 쓴다.
     */
    public boolean looksLikeReference(String query) {
        return referenceParser.parse(query)
                .filter(ref -> bibleRepository.findBook(ref.bookId())
                        .flatMap(b -> b.chapter(ref.chapter()))
                        .isPresent())
                .isPresent();
    }

    private Optional<ReferenceResponseDto> toReferenceDto(String input, VerseReference ref) {
        Optional<Book> found = bibleRepository.findBook(ref.bookId());
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Book book = found.get();
        Optional<Chapter> foundChapter = book.chapter(ref.chapter());
        if (foundChapter.isEmpty()) {
            return Optional.empty();
        }
        Chapter chapter = foundChapter.get();

        List<Verse> verses = ref.isWholeChapter()
                ? chapter.verses()
                : chapter.versesBetween(ref.fromVerse(), ref.toVerse());
        if (verses.isEmpty()) {
            // 장은 있는데 그 절 번호가 없는 경우(범위 초과·결번)
            return Optional.empty();
        }

        List<VerseResponseDto> verseDtos = bibleMapper.toVerseDtos(verses);
        return Optional.of(new ReferenceResponseDto(
                input,
                displayReference(book, chapter, ref),
                book.id(),
                book.name(),
                book.abbr(),
                chapter.number(),
                ref.fromVerse(),
                ref.toVerse(),
                verseDtos
        ));
    }

    /**
     * 요청한 범위가 아니라 <b>실제로 찾은 절</b>로 주소를 만든다 —
     * "창1:1-99"를 요청하면 "창세기 1장 1-31절"로 정직하게 표시된다.
     */
    private String displayReference(Book book, Chapter chapter, VerseReference ref) {
        if (ref.isWholeChapter()) {
            return "%s %d장".formatted(book.name(), chapter.number());
        }
        List<Verse> verses = chapter.versesBetween(ref.fromVerse(), ref.toVerse());
        int first = verses.getFirst().number();
        int last = verses.getLast().number();
        return first == last
                ? "%s %d장 %d절".formatted(book.name(), chapter.number(), first)
                : "%s %d장 %d-%d절".formatted(book.name(), chapter.number(), first, last);
    }

    private ChapterNavDto navTo(Book book, int chapterNumber) {
        if (chapterNumber >= 1 && chapterNumber <= book.chapterCount()) {
            return bibleMapper.toNavDto(book, chapterNumber);
        }
        // 권 경계를 넘어간다 — 창세기 50장 다음은 출애굽기 1장, 창세기 1장 이전은 없음.
        int neighbourId = chapterNumber < 1 ? book.id() - 1 : book.id() + 1;
        return bibleRepository.findBook(neighbourId)
                .map(neighbour -> bibleMapper.toNavDto(
                        neighbour, chapterNumber < 1 ? neighbour.chapterCount() : 1))
                .orElse(null);
    }

    private Book resolveBook(String bookKey) {
        if (bookKey == null || bookKey.isBlank()) {
            throw new NotFoundException(ErrorCode.BIBLE_BOOK_NOT_FOUND, "권을 지정해주세요.");
        }
        String key = bookKey.trim();
        // 숫자면 권 번호, 아니면 이름/약칭. 3자리를 넘는 숫자는 파싱 전에 걸러 오버플로를 막는다.
        // 삼항으로 합치면 안 된다 — int 와 Integer 를 섞으면 결과 타입이 int 로 승격돼
        // 이름을 못 찾은 null 브랜치에서 언박싱 NPE 가 난다(404 가 500 이 됨).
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
