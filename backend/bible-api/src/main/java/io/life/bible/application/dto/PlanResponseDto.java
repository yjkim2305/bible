package io.life.bible.application.dto;

import java.time.LocalDate;

/**
 * 통독 계획 현황. 계획이 없으면 {@code active=false} 하나만 의미가 있다.
 *
 * @param dayNumber  오늘이 며칠째. 시작 전이면 0, 기간을 넘겼으면 days 보다 큰 값
 * @param scheduled  오늘까지 예정된 누적 장 수
 * @param read       계획 범위 안에서 실제로 읽은 장 수
 * @param behind     밀린 장 수 (예정 - 읽음, 앞서 있으면 0)
 * @param today      오늘 배정. 기간 밖이면 null
 */
public record PlanResponseDto(
        boolean active,
        LocalDate startDate,
        LocalDate endDate,
        int days,
        String scope,
        int totalChapters,
        long dayNumber,
        int scheduled,
        int read,
        int behind,
        PlanDayDto today,
        PlanDayDto viewing
) {

    public static PlanResponseDto inactive() {
        return new PlanResponseDto(false, null, null, 0, null, 0, 0, 0, 0, 0, null, null);
    }
}
