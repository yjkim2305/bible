package io.life.bible.application.repository;

import io.life.bible.domain.VerseHighlight;

import java.util.List;

/**
 * 형광펜 Port. 사용자별 데이터라 DB 에 둔다(본문과 달리 계속 바뀐다).
 */
public interface VerseHighlightRepository {

    /**
     * 한 사람의 형광펜 전체 (권 → 장 → 절 오름차순). "내가 칠한 곳 모아보기" 화면용.
     */
    List<VerseHighlight> findAllByUser(Long userId);

    /**
     * 특정 장의 형광펜만. 읽기 화면은 열려 있는 장만 필요하므로 전체를 내려받지 않는다.
     */
    List<VerseHighlight> findByUserAndChapter(Long userId, int bookId, int chapter);

    /**
     * 없으면 넣고 있으면 색을 바꾼다.
     */
    void save(VerseHighlight highlight);

    void delete(Long userId, int bookId, int chapter, int verse);
}
