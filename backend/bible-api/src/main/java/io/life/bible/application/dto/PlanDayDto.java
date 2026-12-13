package io.life.bible.application.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * 하루치 배정.
 *
 * @param dayNumber 며칠째 (1-based)
 * @param allRead   그 날 배정이 전부 읽음 처리됐는지
 */
public record PlanDayDto(
        int dayNumber,
        LocalDate date,
        boolean allRead,
        List<PlanItemDto> items
) {

    public static PlanDayDto of(int dayNumber, LocalDate date, List<PlanItemDto> items) {
        return new PlanDayDto(dayNumber, date, !items.isEmpty() && items.stream().allMatch(PlanItemDto::read), items);
    }
}
