package io.life.bible.infrastructure.repository;

import io.life.bible.domain.Book;
import io.life.bible.domain.Chapter;
import io.life.bible.domain.Testament;
import io.life.bible.domain.VerseLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 리소스 JSON 로딩 검증. 스프링 컨텍스트 없이 도는 순수 단위 테스트다.
 *
 * <p>본문 문자열을 단정하지 않고 <b>구조와 개수</b>만 검사한다 — 번역본을 교체해도
 * 이 테스트는 그대로 유효해야 하고, 본문을 테스트 코드에 박아두면 그게 안 된다.
 */
@DisplayName("성경 본문 로더")
class ClasspathBibleRepositoryTest {

    private static ClasspathBibleRepository repository;

    @BeforeAll
    static void loadOnce() {
        repository = new ClasspathBibleRepository();
    }

    @Test
    @DisplayName("66권이 정경 순서대로 로드된다")
    void 육십육권_로드() {
        List<Book> books = repository.findAllBooks();

        assertThat(books).hasSize(66);
        assertThat(books).extracting(Book::id).containsExactlyElementsOf(
                java.util.stream.IntStream.rangeClosed(1, 66).boxed().toList());
        assertThat(books.getFirst().name()).isEqualTo("창세기");
        assertThat(books.getLast().name()).isEqualTo("요한계시록");
    }

    @Test
    @DisplayName("구약 39권 / 신약 27권으로 갈린다")
    void 구약_신약_구분() {
        assertThat(repository.findAllBooks())
                .filteredOn(b -> b.testament() == Testament.OLD)
                .hasSize(39);
        assertThat(repository.findAllBooks())
                .filteredOn(b -> b.testament() == Testament.NEW)
                .hasSize(27);
    }

    @Test
    @DisplayName("장 수가 알려진 값과 일치한다")
    void 장_수_검증() {
        assertThat(repository.findBook(1)).get().extracting(Book::chapterCount).isEqualTo(50);
        assertThat(repository.findBook(4)).get().extracting(Book::chapterCount).isEqualTo(36);
        assertThat(repository.findBook(19)).get().extracting(Book::chapterCount).isEqualTo(150);
        assertThat(repository.findBook(66)).get().extracting(Book::chapterCount).isEqualTo(22);

        int totalChapters = repository.findAllBooks().stream().mapToInt(Book::chapterCount).sum();
        assertThat(totalChapters).isEqualTo(1189);
    }

    @Test
    @DisplayName("모든 장의 절 번호가 1부터 오름차순이고 본문이 비어 있지 않다")
    void 절_구조_무결성() {
        for (Book book : repository.findAllBooks()) {
            for (Chapter chapter : book.chapters()) {
                assertThat(chapter.verses())
                        .as("%s %d장에 절이 없다", book.name(), chapter.number())
                        .isNotEmpty();
                assertThat(chapter.verses().getFirst().number())
                        .as("%s %d장이 1절로 시작하지 않는다", book.name(), chapter.number())
                        .isEqualTo(1);
                assertThat(chapter.verses())
                        .extracting(v -> v.number())
                        .as("%s %d장의 절 번호가 오름차순이 아니다", book.name(), chapter.number())
                        .isSorted();
            }
        }
    }

    @Test
    @DisplayName("검색용 평탄화 목록이 전체 절 수와 같고 정경 순서를 지킨다")
    void 평탄화_목록() {
        List<VerseLocation> verses = repository.allVerses();

        int expected = repository.findAllBooks().stream().mapToInt(Book::verseCount).sum();
        assertThat(verses).hasSize(expected);
        assertThat(verses.getFirst().bookId()).isEqualTo(1);
        assertThat(verses.getLast().bookId()).isEqualTo(66);
        assertThat(verses).allSatisfy(v -> assertThat(v.text()).isNotBlank());
    }

    @Test
    @DisplayName("없는 권 번호는 빈 결과")
    void 없는_권() {
        assertThat(repository.findBook(0)).isEmpty();
        assertThat(repository.findBook(67)).isEmpty();
    }
}
