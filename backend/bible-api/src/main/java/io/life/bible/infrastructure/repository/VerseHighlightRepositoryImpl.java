package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.VerseHighlightRepository;
import io.life.bible.domain.VerseHighlight;
import io.life.bible.infrastructure.entity.VerseHighlightEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Repository
@RequiredArgsConstructor
public class VerseHighlightRepositoryImpl implements VerseHighlightRepository {

    private final VerseHighlightJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<VerseHighlight> findAllByUser(Long userId) {
        return jpaRepository.findAllByUserIdOrderByBookIdAscChapterAscVerseAsc(userId).stream()
                .map(VerseHighlightRepositoryImpl::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VerseHighlight> findByUserAndChapter(Long userId, int bookId, int chapter) {
        return jpaRepository.findAllByUserIdAndBookIdAndChapterOrderByVerseAsc(userId, bookId, chapter).stream()
                .map(VerseHighlightRepositoryImpl::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void save(VerseHighlight highlight) {
        var existing = jpaRepository.findByUserIdAndBookIdAndChapterAndVerse(
                highlight.userId(), highlight.bookId(), highlight.chapter(), highlight.verse());
        if (existing.isPresent()) {
            // 색만 교체 — 처음 칠한 날은 남긴다. 더티 체킹으로 UPDATE 가 나간다.
            existing.get().changeColor(highlight.color());
            return;
        }
        try {
            jpaRepository.save(VerseHighlightEntity.builder()
                    .userId(highlight.userId())
                    .bookId(highlight.bookId())
                    .chapter(highlight.chapter())
                    .verse(highlight.verse())
                    .color(highlight.color())
                    .build());
        } catch (DataIntegrityViolationException e) {
            // 두 기기에서 동시에 칠한 경우 — 조회와 저장 사이에 상대가 먼저 넣었다.
            // 실패로 볼 일이 아니다(둘 다 "칠하기"였고 결과도 칠해진 상태다).
            log.debug("[HIGHLIGHT] 동시 저장 — 이미 존재: user={} {}:{}:{}",
                    highlight.userId(), highlight.bookId(), highlight.chapter(), highlight.verse());
        }
    }

    @Override
    @Transactional
    public void delete(Long userId, int bookId, int chapter, int verse) {
        jpaRepository.deleteHighlight(userId, bookId, chapter, verse);
    }

    private static VerseHighlight toDomain(VerseHighlightEntity e) {
        return new VerseHighlight(e.getUserId(), e.getBookId(), e.getChapter(),
                e.getVerse(), e.getColor(), e.getUpdatedAt());
    }
}
