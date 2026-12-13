package io.life.bible.application.mapper;

import io.life.bible.application.dto.BookResponseDto;
import io.life.bible.application.dto.ChapterNavDto;
import io.life.bible.application.dto.VerseResponseDto;
import io.life.bible.domain.Book;
import io.life.bible.domain.Verse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * 도메인 → 응답 DTO 변환. 장 본문·검색 응답처럼 여러 도메인 객체를 조합해야 하는 것은
 * 서비스에서 만들고, 여기에는 1:1 로 떨어지는 변환만 둔다.
 */
@Mapper(componentModel = "spring")
public interface BibleMapper {

    @Mapping(target = "chapterCount", expression = "java(book.chapterCount())")
    @Mapping(target = "verseCount", expression = "java(book.verseCount())")
    @Mapping(target = "testament", expression = "java(book.testament().name())")
    BookResponseDto toBookDto(Book book);

    List<BookResponseDto> toBookDtos(List<Book> books);

    @Mapping(target = "verse", source = "number")
    VerseResponseDto toVerseDto(Verse verse);

    List<VerseResponseDto> toVerseDtos(List<Verse> verses);

    @Mapping(target = "bookId", source = "book.id")
    @Mapping(target = "bookName", source = "book.name")
    @Mapping(target = "bookAbbr", source = "book.abbr")
    @Mapping(target = "chapter", source = "chapter")
    ChapterNavDto toNavDto(Book book, int chapter);
}
