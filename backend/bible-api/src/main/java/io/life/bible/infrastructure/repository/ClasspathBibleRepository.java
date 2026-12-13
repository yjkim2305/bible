package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.BibleRepository;
import io.life.bible.domain.Book;
import io.life.bible.domain.Chapter;
import io.life.bible.domain.Testament;
import io.life.bible.domain.Verse;
import io.life.bible.domain.VerseLocation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 성경 본문을 classpath JSON 에서 읽어 메모리에 상주시키는 {@link BibleRepository} 구현체.
 *
 * <p>본문은 절대 바뀌지 않는 참조 데이터라 DB 를 쓰지 않는다 — 66권 4.9MB 를 기동 시 한 번 올려두면
 * 조회·검색에 I/O 가 없다. 개인화 데이터(북마크 등)는 별도 JPA 엔티티로 붙인다.
 *
 * <p>주의: Spring Boot 4 는 Jackson 3(`tools.jackson`)을 쓴다. 컨텍스트 없이도 로드 테스트가
 * 가능하도록 ObjectMapper 빈을 주입받지 않고 {@link JsonMapper} 를 직접 만든다.
 */
@Slf4j
@Repository
public class ClasspathBibleRepository implements BibleRepository {

    private static final int CANON_BOOK_COUNT = 66;
    private static final String RESOURCE_PATTERN = "bible/%02d.json";

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private final List<Book> books;
    private final Map<Integer, Book> booksById;
    private final List<VerseLocation> allVerses;

    /**
     * 생성자에서 전권을 올린다. 필드를 final 로 굳혀 발행 안전성을 확보하고,
     * 본문 없이 뜬 반쪽 빈이 존재할 수 있는 시간대를 아예 없앤다.
     */
    public ClasspathBibleRepository() {
        long startedAt = System.nanoTime();
        List<Book> loaded = new ArrayList<>(CANON_BOOK_COUNT);
        for (int bookId = 1; bookId <= CANON_BOOK_COUNT; bookId++) {
            loaded.add(readBook(bookId));
        }

        Map<Integer, Book> byId = new LinkedHashMap<>();
        List<VerseLocation> flattened = new ArrayList<>(32_000);
        for (Book book : loaded) {
            byId.put(book.id(), book);
            for (Chapter chapter : book.chapters()) {
                for (Verse verse : chapter.verses()) {
                    flattened.add(new VerseLocation(
                            book.id(), book.name(), book.abbr(),
                            chapter.number(), verse.number(), verse.text()));
                }
            }
        }

        this.books = List.copyOf(loaded);
        this.booksById = Map.copyOf(byId);
        this.allVerses = List.copyOf(flattened);

        long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;
        log.info("[BIBLE_LOAD] {}권 {}장 {}절 로드 완료 ({}ms)",
                books.size(),
                books.stream().mapToInt(Book::chapterCount).sum(),
                allVerses.size(),
                elapsedMs);
    }

    @Override
    public List<Book> findAllBooks() {
        return books;
    }

    @Override
    public Optional<Book> findBook(int bookId) {
        return Optional.ofNullable(booksById.get(bookId));
    }

    @Override
    public List<VerseLocation> allVerses() {
        return allVerses;
    }

    private Book readBook(int bookId) {
        String path = RESOURCE_PATTERN.formatted(bookId);
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            BookJson json = jsonMapper.readValue(in, BookJson.class);
            List<Chapter> chapters = json.chapters().stream()
                    .map(c -> new Chapter(c.n(), c.verses().stream()
                            .map(v -> new Verse(v.n(), v.t()))
                            .toList()))
                    .toList();
            return new Book(json.id(), json.name(), json.abbr(), Testament.valueOf(json.testament()), chapters);
        } catch (IOException e) {
            // 본문이 없으면 이 모듈은 아무 일도 못 한다 → 조용히 비어 있는 채로 뜨지 않고 기동을 막는다.
            throw new IllegalStateException("성경 본문 리소스를 읽을 수 없습니다: " + path, e);
        }
    }

    /** 리소스 JSON 스키마. 파일 크기를 줄이려고 절은 {@code n}/{@code t} 로 짧게 쓴다. */
    private record BookJson(int id, String name, String abbr, String testament, List<ChapterJson> chapters) {
    }

    private record ChapterJson(int n, List<VerseJson> verses) {
    }

    private record VerseJson(int n, String t) {
    }
}
