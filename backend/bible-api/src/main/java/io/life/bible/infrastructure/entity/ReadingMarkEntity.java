package io.life.bible.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 읽은 장 표시. bible 스키마(application.yml 의 hibernate.default_schema)에 만들어진다.
 *
 * <p>유니크 (user_id, book_id, chapter) — 같은 장을 두 번 눌러도 행이 늘지 않는다.
 * 동시에 두 기기에서 눌러도 DB 가 막아준다(애플리케이션 체크만으로는 경합에서 샌다).
 */
@Entity
@Table(
        name = "bible_reading_mark",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reading_mark_user_book_chapter",
                columnNames = {"user_id", "book_id", "chapter"}),
        // 진도표는 항상 "내 표시 전부"를 읽는다 → user_id 단독 인덱스가 실제 조회 패턴이다.
        indexes = @Index(name = "idx_reading_mark_user", columnList = "user_id")
)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ReadingMarkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "book_id", nullable = false)
    private Integer bookId;

    @Column(nullable = false)
    private Integer chapter;

    @Column(name = "read_at", nullable = false)
    private LocalDateTime readAt;

    @PrePersist
    void onCreate() {
        if (readAt == null) {
            readAt = LocalDateTime.now();
        }
    }
}
