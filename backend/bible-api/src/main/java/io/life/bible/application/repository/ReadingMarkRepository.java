package io.life.bible.application.repository;

import io.life.bible.domain.ReadingMark;

import java.util.Collection;
import java.util.List;

/**
 * 성경 읽기 표시 Port. 본문과 달리 사용자별로 바뀌는 데이터라 DB 에 둔다.
 */
public interface ReadingMarkRepository {

    /**
     * 한 사람의 표시 전체 (권 → 장 오름차순).
     */
    List<ReadingMark> findAllByUser(Long userId);

    /**
     * 이미 있으면 아무것도 하지 않는다(멱등). 같은 장을 두 번 눌러도 읽은 시각이 바뀌지 않는다 —
     * 처음 읽은 날을 남기는 쪽이 진도표로서 의미가 있다.
     */
    void mark(ReadingMark mark);

    /**
     * 여러 장을 한 번에 표시(권 전체 읽음 등). 이미 있는 장은 건너뛴다.
     */
    void markAll(Collection<ReadingMark> marks);

    void unmark(Long userId, int bookId, int chapter);

    /**
     * 여러 장 한 번에 해제(끌어서 지우기). 표시돼 있지 않은 장이 섞여 있어도 무시된다.
     */
    void unmarkChapters(Long userId, int bookId, Collection<Integer> chapters);

    /**
     * 한 권 전체 해제.
     */
    void unmarkBook(Long userId, int bookId);

    /**
     * 전체 초기화.
     */
    void unmarkAll(Long userId);
}
