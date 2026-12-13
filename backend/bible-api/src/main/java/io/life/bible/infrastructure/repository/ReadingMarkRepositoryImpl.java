package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.ReadingMarkRepository;
import io.life.bible.domain.ReadingMark;
import io.life.bible.infrastructure.entity.ReadingMarkEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Slf4j
@Repository
@RequiredArgsConstructor
public class ReadingMarkRepositoryImpl implements ReadingMarkRepository {

    private final ReadingMarkJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ReadingMark> findAllByUser(Long userId) {
        return jpaRepository.findAllByUserIdOrderByBookIdAscChapterAsc(userId).stream()
                .map(e -> new ReadingMark(e.getUserId(), e.getBookId(), e.getChapter(), e.getReadAt()))
                .toList();
    }

    @Override
    @Transactional
    public void mark(ReadingMark mark) {
        insertIfAbsent(mark);
    }

    @Override
    @Transactional
    public void markAll(Collection<ReadingMark> marks) {
        marks.forEach(this::insertIfAbsent);
    }

    @Override
    @Transactional
    public void unmark(Long userId, int bookId, int chapter) {
        jpaRepository.deleteMark(userId, bookId, chapter);
    }

    @Override
    @Transactional
    public void unmarkChapters(Long userId, int bookId, Collection<Integer> chapters) {
        if (chapters.isEmpty()) {
            return;   // 빈 in () 는 DB 에 따라 문법 오류가 된다
        }
        jpaRepository.deleteChapters(userId, bookId, chapters);
    }

    @Override
    @Transactional
    public void unmarkBook(Long userId, int bookId) {
        jpaRepository.deleteBook(userId, bookId);
    }

    @Override
    @Transactional
    public void unmarkAll(Long userId) {
        jpaRepository.deleteAllForUser(userId);
    }

    /**
     * 이미 있으면 건너뛴다. exists 체크와 insert 사이에 다른 기기가 끼어들 수 있으므로
     * 유니크 제약 위반은 "이미 표시됨"으로 보고 삼킨다 — 두 기기에서 같은 장을 눌러도 에러가 나면 안 된다.
     */
    private void insertIfAbsent(ReadingMark mark) {
        if (jpaRepository.existsByUserIdAndBookIdAndChapter(mark.userId(), mark.bookId(), mark.chapter())) {
            return;
        }
        try {
            jpaRepository.save(ReadingMarkEntity.builder()
                    .userId(mark.userId())
                    .bookId(mark.bookId())
                    .chapter(mark.chapter())
                    .readAt(mark.readAt())
                    .build());
        } catch (DataIntegrityViolationException e) {
            log.debug("[READING_MARK] 동시 표시 — 이미 존재: user={} {}:{}",
                    mark.userId(), mark.bookId(), mark.chapter());
        }
    }
}
