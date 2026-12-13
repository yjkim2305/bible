package io.life.bible.application.service;

import io.life.bible.application.dto.ChapterResponseDto;
import io.life.bible.application.dto.ReferenceResponseDto;
import io.life.bible.application.mapper.BibleMapperImpl;
import io.life.bible.infrastructure.repository.ClasspathBibleRepository;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.common.exception.NotFoundException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 읽기 서비스. 실제 리소스를 올려 검증하는 대신 스텁을 쓰지 않는 이유는
 * 본문이 불변이라 "테스트용 가짜 성경"을 만들 이유가 없기 때문이다(로딩까지 156ms).
 */
@DisplayName("성경 읽기 서비스")
class BibleReadServiceTest {

    private static BibleReadService service;

    @BeforeAll
    static void setUp() {
        ClasspathBibleRepository repository = new ClasspathBibleRepository();
        service = new BibleReadService(repository, new BibleMapperImpl(), new VerseReferenceParser());
    }

    @Nested
    @DisplayName("장 조회")
    class GetChapter {

        @ParameterizedTest(name = "\"{0}\" 으로도 창세기 1장이 열린다")
        @ValueSource(strings = {"1", "창세기", "창", " 창 "})
        void 권_번호_이름_약칭_모두_받는다(String bookKey) {
            ChapterResponseDto chapter = service.getChapter(bookKey, 1);

            assertThat(chapter.bookId()).isEqualTo(1);
            assertThat(chapter.bookName()).isEqualTo("창세기");
            assertThat(chapter.chapter()).isEqualTo(1);
            assertThat(chapter.verses()).hasSize(31);
            assertThat(chapter.chapterCount()).isEqualTo(50);
        }

        @Test
        @DisplayName("모르는 권 이름은 404 — 언박싱 NPE 로 500 이 되면 안 된다")
        void 모르는_권_이름은_404() {
            // int(파싱 결과)와 Integer(별칭 조회 결과)를 삼항으로 합치면 결과 타입이 int 로 승격돼
            // null 브랜치에서 NPE 가 터진다. 그러면 404 가 500 으로 새어나간다.
            assertThatThrownBy(() -> service.getChapter("없는책", 1))
                    .isInstanceOf(NotFoundException.class)
                    .extracting(e -> ((NotFoundException) e).getErrorCode())
                    .isEqualTo(ErrorCode.BIBLE_BOOK_NOT_FOUND);
        }

        @Test
        @DisplayName("범위 밖 권 번호·장 번호는 404")
        void 범위_밖은_404() {
            assertThatThrownBy(() -> service.getChapter("999", 1))
                    .isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> service.getChapter("창", 999))
                    .isInstanceOf(NotFoundException.class)
                    .extracting(e -> ((NotFoundException) e).getErrorCode())
                    .isEqualTo(ErrorCode.BIBLE_CHAPTER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("앞뒤 장 이동")
    class Navigation {

        @Test
        @DisplayName("권 경계를 넘어간다")
        void 권_경계를_넘는다() {
            assertThat(service.getChapter("1", 50).next())
                    .satisfies(next -> {
                        assertThat(next.bookId()).isEqualTo(2);
                        assertThat(next.chapter()).isEqualTo(1);
                    });
            assertThat(service.getChapter("40", 1).prev())
                    .satisfies(prev -> {
                        assertThat(prev.bookId()).isEqualTo(39);
                        assertThat(prev.chapter()).isEqualTo(4);   // 말라기 마지막 장
                    });
        }

        @Test
        @DisplayName("성경 맨 앞/맨 뒤는 null")
        void 양_끝은_null() {
            assertThat(service.getChapter("1", 1).prev()).isNull();
            assertThat(service.getChapter("66", 22).next()).isNull();
        }
    }

    @Nested
    @DisplayName("절 참조 조회")
    class ByReference {

        @Test
        @DisplayName("단절·범위·장 전체를 구분해 표시 주소를 만든다")
        void 표시_주소() {
            assertThat(service.getByReference("창1:1").getFirst().reference())
                    .isEqualTo("창세기 1장 1절");
            assertThat(service.getByReference("창1:1-3").getFirst().reference())
                    .isEqualTo("창세기 1장 1-3절");
            assertThat(service.getByReference("창1").getFirst().reference())
                    .isEqualTo("창세기 1장");
        }

        @Test
        @DisplayName("범위가 실제 절 수를 넘으면 있는 만큼만 돌려주고 주소도 그에 맞춘다")
        void 범위_초과는_있는_만큼() {
            ReferenceResponseDto result = service.getByReference("창1:1-99").getFirst();

            assertThat(result.verses()).hasSize(31);
            assertThat(result.reference()).isEqualTo("창세기 1장 1-31절");
        }

        @Test
        @DisplayName("여러 참조를 한 번에, 해석 못 한 조각은 뺀다")
        void 여러_참조() {
            List<ReferenceResponseDto> results = service.getByReference("창1:1, 요3:16, 아무말");

            assertThat(results).hasSize(2);
            assertThat(results).extracting(ReferenceResponseDto::bookId).containsExactly(1, 43);
        }

        @Test
        @DisplayName("없는 장·절은 결과에서 빠진다(예외 아님)")
        void 없는_장절은_빈_결과() {
            assertThat(service.getByReference("창999:1")).isEmpty();
            assertThat(service.getByReference("창1:99")).isEmpty();
            assertThat(service.getByReference("사랑")).isEmpty();
        }

        @Test
        @DisplayName("참조 판별 — 단어는 false, 실재하는 주소만 true")
        void 참조_판별() {
            assertThat(service.looksLikeReference("창1:1")).isTrue();
            assertThat(service.looksLikeReference("민수기 11장")).isTrue();
            assertThat(service.looksLikeReference("사랑")).isFalse();
            assertThat(service.looksLikeReference("창999")).isFalse();
        }
    }
}
