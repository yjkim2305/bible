package io.life.bible.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

/**
 * 통독 계획 세우기.
 *
 * @param days      기간(일). 365=1년1독, 180=6개월, 90=90일 등
 * @param scope     ALL · OLD · NEW
 * @param startDate 시작일. 비우면 오늘부터
 */
public record PlanRequestDto(
        @Min(1) @Max(3650) int days,
        @NotBlank String scope,
        LocalDate startDate
) {
}
