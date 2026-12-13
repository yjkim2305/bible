package io.life.bible.domain;

import java.time.LocalDate;

/**
 * 통독 계획. 한 사람당 하나만 둔다 — 새로 만들면 이전 것을 덮어쓴다.
 *
 * <p><b>날짜별 배정을 저장하지 않는다.</b> 시작일 · 기간 · 범위만 있으면 며칠째에 어느 장인지
 * 계산으로 항상 같은 답이 나온다. 배정을 테이블에 깔면 1인당 최대 1189행이 생기고,
 * 기간을 바꿀 때 전부 다시 써야 한다.
 *
 * @param userId    계획 주인
 * @param startDate 시작일 (이 날이 1일째)
 * @param days      기간(일). 1년=365, 6개월=180 처럼 화면에서 고른다
 * @param scope     전체/구약/신약
 */
public record ReadingPlan(Long userId, LocalDate startDate, int days, PlanScope scope) {

    /** 하루에 한 장도 안 나오는 기간은 계획이라 할 수 없다. 위쪽은 10년치까지. */
    private static final int MAX_DAYS = 3650;

    public ReadingPlan {
        if (userId == null) {
            throw new IllegalArgumentException("사용자가 없습니다");
        }
        if (startDate == null) {
            throw new IllegalArgumentException("시작일이 없습니다");
        }
        if (days < 1 || days > MAX_DAYS) {
            throw new IllegalArgumentException("기간은 1~%d일이어야 합니다: %d".formatted(MAX_DAYS, days));
        }
        if (scope == null) {
            throw new IllegalArgumentException("범위가 없습니다");
        }
    }

    public LocalDate endDate() {
        return startDate.plusDays(days - 1L);
    }

    /**
     * 기준일이 며칠째인지 (1-based). 시작 전이면 0, 기간을 넘겼으면 days 보다 큰 값이 나온다 —
     * 화면에서 "아직 시작 전" / "기간 종료"를 구분할 수 있도록 자르지 않고 그대로 준다.
     */
    public long dayNumberOn(LocalDate date) {
        if (date.isBefore(startDate)) {
            return 0;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(startDate, date) + 1;
    }

    public LocalDate dateOfDay(int dayNumber) {
        return startDate.plusDays(dayNumber - 1L);
    }
}
