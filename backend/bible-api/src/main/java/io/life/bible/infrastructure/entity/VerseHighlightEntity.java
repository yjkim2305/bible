package io.life.bible.infrastructure.entity;

import io.life.bible.domain.HighlightColor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 절에 칠한 형광펜. bible 스키마에 만들어진다.
 *
 * <p>유니크 (user_id, book_id, chapter, verse) — 한 절엔 한 색. 색을 바꾸면 행을 덮어쓴다.
 * 색은 {@link EnumType#STRING} 으로 저장한다 — ORDINAL 로 두면 열거형에 값을 끼워 넣는 순간
 * 이미 칠해둔 색이 전부 다른 색으로 바뀐다.
 */
@Entity
@Table(
        name = "bible_highlight",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_highlight_user_book_chapter_verse",
                columnNames = {"user_id", "book_id", "chapter", "verse"}),
        // 읽기 화면은 "내 것 중 이 장"만 찾는다 → 복합 인덱스가 실제 조회 패턴이다.
        indexes = @Index(name = "idx_highlight_user_book_chapter",
                columnList = "user_id, book_id, chapter")
)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class VerseHighlightEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "book_id", nullable = false)
    private Integer bookId;

    @Column(nullable = false)
    private Integer chapter;

    @Column(nullable = false)
    private Integer verse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HighlightColor color;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /** 색만 바꾼다 — 처음 칠한 날(createdAt)은 남긴다. */
    public void changeColor(HighlightColor newColor) {
        this.color = newColor;
    }
}
