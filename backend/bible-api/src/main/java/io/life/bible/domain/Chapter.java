package io.life.bible.domain;

import java.util.List;
import java.util.Optional;

/**
 * 성경 한 장. 절 목록은 로드 시점에 불변 리스트로 굳힌다.
 *
 * @param number 장 번호 (1부터)
 * @param verses 절 목록 (절 번호 오름차순)
 */
public record Chapter(int number, List<Verse> verses) {

    public Chapter {
        if (number < 1) {
            throw new IllegalArgumentException("장 번호는 1 이상이어야 합니다: " + number);
        }
        verses = List.copyOf(verses);
    }

    /**
     * 절 번호로 조회. 원본에 결번(사본에 없는 절)이 있어 인덱스 계산 대신 탐색한다.
     */
    public Optional<Verse> verse(int verseNumber) {
        return verses.stream()
                .filter(v -> v.number() == verseNumber)
                .findFirst();
    }

    /**
     * [from, to] 구간의 절. 존재하지 않는 번호는 조용히 건너뛴다(결번 대응).
     */
    public List<Verse> versesBetween(int from, int to) {
        return verses.stream()
                .filter(v -> v.number() >= from && v.number() <= to)
                .toList();
    }

    public int lastVerseNumber() {
        return verses.isEmpty() ? 0 : verses.getLast().number();
    }
}
