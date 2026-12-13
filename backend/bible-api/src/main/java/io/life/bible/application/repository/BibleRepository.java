package io.life.bible.application.repository;

import io.life.bible.domain.Book;
import io.life.bible.domain.VerseLocation;

import java.util.List;
import java.util.Optional;

/**
 * 성경 본문 조회 Port. 본문은 불변 참조 데이터라 쓰기 연산이 없다.
 * 구현체는 기동 시 전권을 메모리에 올린다(infrastructure).
 */
public interface BibleRepository {

    /**
     * 66권 전체 (정경 순서).
     */
    List<Book> findAllBooks();

    Optional<Book> findBook(int bookId);

    /**
     * 전권을 절 단위로 펼친 읽기 모델 — 단어 검색이 매번 권/장을 재귀 순회하지 않도록
     * 로드 시점에 한 번만 만들어 재사용한다.
     */
    List<VerseLocation> allVerses();
}
