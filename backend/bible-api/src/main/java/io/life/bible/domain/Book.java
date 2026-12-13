package io.life.bible.domain;

import java.util.List;
import java.util.Optional;

/**
 * 성경 한 권.
 *
 * @param id         정경 순서 (창세기 1 ~ 요한계시록 66)
 * @param name       정식 이름 ("창세기")
 * @param abbr       약칭 ("창")
 * @param testament  구약/신약
 * @param chapters   장 목록 (장 번호 오름차순)
 */
public record Book(int id, String name, String abbr, Testament testament, List<Chapter> chapters) {

    public Book {
        if (id < 1 || id > 66) {
            throw new IllegalArgumentException("권 번호는 1~66 이어야 합니다: " + id);
        }
        chapters = List.copyOf(chapters);
    }

    public Optional<Chapter> chapter(int chapterNumber) {
        return chapters.stream()
                .filter(c -> c.number() == chapterNumber)
                .findFirst();
    }

    public int chapterCount() {
        return chapters.size();
    }

    public int verseCount() {
        return chapters.stream().mapToInt(c -> c.verses().size()).sum();
    }
}
