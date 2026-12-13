package io.life.bible.infrastructure.entity;

import io.life.bible.domain.PlanScope;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 통독 계획. bible 스키마에 만들어진다.
 *
 * <p>유니크 (user_id) — 1인 1계획. 날짜별 배정은 저장하지 않는다(시작일·기간·범위로 계산).
 * 범위는 {@link EnumType#STRING} — ORDINAL 이면 열거형에 값을 끼우는 순간 남의 계획 범위가 바뀐다.
 */
@Entity
@Table(
        name = "bible_reading_plan",
        uniqueConstraints = @UniqueConstraint(name = "uk_reading_plan_user", columnNames = "user_id")
)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ReadingPlanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private Integer days;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PlanScope scope;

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

    /** 계획을 새로 세울 때 — 행을 지웠다 만들지 않고 갈아끼운다(처음 세운 날은 남긴다). */
    public void reschedule(LocalDate newStartDate, int newDays, PlanScope newScope) {
        this.startDate = newStartDate;
        this.days = newDays;
        this.scope = newScope;
    }
}
