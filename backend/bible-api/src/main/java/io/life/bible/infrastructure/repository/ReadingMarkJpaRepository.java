package io.life.bible.infrastructure.repository;

import io.life.bible.infrastructure.entity.ReadingMarkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReadingMarkJpaRepository extends JpaRepository<ReadingMarkEntity, Long> {

    List<ReadingMarkEntity> findAllByUserIdOrderByBookIdAscChapterAsc(Long userId);

    boolean existsByUserIdAndBookIdAndChapter(Long userId, Integer bookId, Integer chapter);

    @Modifying
    @Query("delete from ReadingMarkEntity m where m.userId = :userId and m.bookId = :bookId and m.chapter = :chapter")
    void deleteMark(@Param("userId") Long userId,
                    @Param("bookId") Integer bookId,
                    @Param("chapter") Integer chapter);

    @Modifying
    @Query("""
            delete from ReadingMarkEntity m
            where m.userId = :userId and m.bookId = :bookId and m.chapter in :chapters
            """)
    void deleteChapters(@Param("userId") Long userId,
                        @Param("bookId") Integer bookId,
                        @Param("chapters") Collection<Integer> chapters);

    @Modifying
    @Query("delete from ReadingMarkEntity m where m.userId = :userId and m.bookId = :bookId")
    void deleteBook(@Param("userId") Long userId, @Param("bookId") Integer bookId);

    @Modifying
    @Query("delete from ReadingMarkEntity m where m.userId = :userId")
    void deleteAllForUser(@Param("userId") Long userId);
}
