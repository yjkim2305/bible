package io.life.bible.infrastructure.repository;

import io.life.bible.infrastructure.entity.VerseHighlightEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VerseHighlightJpaRepository extends JpaRepository<VerseHighlightEntity, Long> {

    List<VerseHighlightEntity> findAllByUserIdOrderByBookIdAscChapterAscVerseAsc(Long userId);

    List<VerseHighlightEntity> findAllByUserIdAndBookIdAndChapterOrderByVerseAsc(
            Long userId, Integer bookId, Integer chapter);

    Optional<VerseHighlightEntity> findByUserIdAndBookIdAndChapterAndVerse(
            Long userId, Integer bookId, Integer chapter, Integer verse);

    @Modifying
    @Query("""
            delete from VerseHighlightEntity h
            where h.userId = :userId and h.bookId = :bookId
              and h.chapter = :chapter and h.verse = :verse
            """)
    void deleteHighlight(@Param("userId") Long userId,
                         @Param("bookId") Integer bookId,
                         @Param("chapter") Integer chapter,
                         @Param("verse") Integer verse);
}
