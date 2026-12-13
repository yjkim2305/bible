package io.life.bible.application.service;

import io.life.bible.domain.VerseReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("절 참조 파서")
class VerseReferenceParserTest {

    private final VerseReferenceParser parser = new VerseReferenceParser();

    @Nested
    @DisplayName("단일 참조")
    class SingleReference {

        @ParameterizedTest(name = "\"{0}\" → {1}권 {2}장 {3}-{4}절")
        @CsvSource({
                // 약칭 + 콜론
                "창1:1,        1,  1,  1,  1",
                "창1:1-3,      1,  1,  1,  3",
                "창1:1~3,      1,  1,  1,  3",
                // 정식 이름 + 한글 단위
                "창세기 1장 1절,  1,  1,  1,  1",
                "창세기 1장 1-3절, 1, 1,  1,  3",
                // 띄어쓰기 변형
                "창 1:1,       1,  1,  1,  1",
                "민 11:5,      4, 11,  5,  5",
                "요 3:16,     43,  3, 16, 16",
                // 두 글자 약칭
                "고전13:4,    46, 13,  4,  4",
                "살전5:16,    52,  5, 16, 16",
                "벧전2:9,     60,  2,  9,  9",
        })
        void 절_참조를_해석한다(String input, int bookId, int chapter, int from, int to) {
            Optional<VerseReference> ref = parser.parse(input);

            assertThat(ref).isPresent();
            assertThat(ref.get().bookId()).isEqualTo(bookId);
            assertThat(ref.get().chapter()).isEqualTo(chapter);
            assertThat(ref.get().fromVerse()).isEqualTo(from);
            assertThat(ref.get().toVerse()).isEqualTo(to);
        }

        @ParameterizedTest(name = "\"{0}\" → {1}권 {2}장 전체")
        @CsvSource({
                "창1,        1,  1",
                "창세기 1장,   1,  1",
                "민수기 11장,  4, 11",
                "요한계시록 22장, 66, 22",
                "계22,      66, 22",
                // 시편은 "편"도 장 구분자로 받는다
                "시23편,    19, 23",
                "시편 23편, 19, 23",
        })
        void 장_전체_참조는_절_범위가_비어있다(String input, int bookId, int chapter) {
            Optional<VerseReference> ref = parser.parse(input);

            assertThat(ref).isPresent();
            assertThat(ref.get().bookId()).isEqualTo(bookId);
            assertThat(ref.get().chapter()).isEqualTo(chapter);
            assertThat(ref.get().isWholeChapter()).isTrue();
            assertThat(ref.get().fromVerse()).isNull();
        }

        @Test
        @DisplayName("권 이름만 주면 1장으로 본다")
        void 권만_주면_1장() {
            assertThat(parser.parse("창세기")).contains(VerseReference.wholeChapter(1, 1));
            assertThat(parser.parse("민수기")).contains(VerseReference.wholeChapter(4, 1));
        }
    }

    @Nested
    @DisplayName("긴 별칭 우선 매칭")
    class LongestAliasWins {

        @Test
        @DisplayName("요1:1 은 요한복음, 요일1:1 은 요한일서")
        void 요한복음과_요한일서를_구분한다() {
            assertThat(parser.parse("요1:1")).contains(VerseReference.singleVerse(43, 1, 1));
            assertThat(parser.parse("요일1:1")).contains(VerseReference.singleVerse(62, 1, 1));
            assertThat(parser.parse("요이1:1")).contains(VerseReference.singleVerse(63, 1, 1));
            assertThat(parser.parse("요삼1:1")).contains(VerseReference.singleVerse(64, 1, 1));
        }

        @Test
        @DisplayName("사=이사야, 삿=사사기, 삼상=사무엘상 이 서로 안 섞인다")
        void 비슷한_약칭을_구분한다() {
            assertThat(parser.parse("사6:8")).contains(VerseReference.singleVerse(23, 6, 8));
            assertThat(parser.parse("삿6:8")).contains(VerseReference.singleVerse(7, 6, 8));
            assertThat(parser.parse("삼상1:1")).contains(VerseReference.singleVerse(9, 1, 1));
            assertThat(parser.parse("사무엘상 1장 1절")).contains(VerseReference.singleVerse(9, 1, 1));
        }

        @Test
        @DisplayName("고전/고후, 살전/살후 처럼 앞뒤 서신을 구분한다")
        void 전후서를_구분한다() {
            assertThat(parser.parse("고전1:1")).contains(VerseReference.singleVerse(46, 1, 1));
            assertThat(parser.parse("고후1:1")).contains(VerseReference.singleVerse(47, 1, 1));
            assertThat(parser.parse("살전1:1")).contains(VerseReference.singleVerse(52, 1, 1));
            assertThat(parser.parse("살후1:1")).contains(VerseReference.singleVerse(53, 1, 1));
        }
    }

    @Nested
    @DisplayName("여러 참조")
    class MultipleReferences {

        @Test
        @DisplayName("쉼표로 구분된 참조를 모두 해석한다")
        void 쉼표로_여러개() {
            List<VerseReference> refs = parser.parseAll("창1:1, 요3:16; 시23편");

            assertThat(refs).containsExactly(
                    VerseReference.singleVerse(1, 1, 1),
                    VerseReference.singleVerse(43, 3, 16),
                    VerseReference.wholeChapter(19, 23));
        }

        @Test
        @DisplayName("해석 못 한 조각은 버리고 나머지는 살린다")
        void 일부만_해석되면_나머지를_살린다() {
            List<VerseReference> refs = parser.parseAll("창1:1, 아무말이나");

            assertThat(refs).containsExactly(VerseReference.singleVerse(1, 1, 1));
        }
    }

    @Nested
    @DisplayName("참조가 아닌 입력")
    class NotAReference {

        @ParameterizedTest(name = "\"{0}\" 은 참조가 아니다")
        @ValueSource(strings = {
                "사랑",          // 단어 검색어
                "하나님의 사랑",
                "",
                "   ",
                "123",          // 권 이름 없음
                "창1:0",        // 0절은 없음
                "창1:5-2",      // 범위가 거꾸로
                "없는책1:1",
        })
        void 참조로_읽히지_않으면_비어있다(String input) {
            assertThat(parser.parse(input)).isEmpty();
        }

        @Test
        @DisplayName("null 입력도 터지지 않는다")
        void null_안전() {
            assertThat(parser.parse(null)).isEmpty();
            assertThat(parser.parseAll(null)).isEmpty();
        }
    }
}
