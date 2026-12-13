package io.life.bible.application.service;

import io.life.bible.application.dto.PlanDayDto;
import io.life.bible.application.dto.PlanItemDto;
import io.life.bible.application.dto.PlanResponseDto;
import io.life.bible.application.repository.BibleRepository;
import io.life.bible.application.repository.ReadingMarkRepository;
import io.life.bible.application.repository.ReadingPlanRepository;
import io.life.bible.domain.Book;
import io.life.bible.domain.Chapter;
import io.life.bible.domain.PlanScope;
import io.life.bible.domain.ReadingMark;
import io.life.bible.domain.ReadingPlan;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 통독 계획 — "오늘 읽을 곳"을 만들어준다.
 *
 * <p><b>배정을 저장하지 않고 계산한다.</b> 시작일 · 기간 · 범위가 같으면 며칠째에 어느 장인지
 * 언제 물어도 같은 답이 나온다. 저장하면 1인당 최대 1189행이 생기고 기간을 바꿀 때 전부 다시 써야 한다.
 *
 * <p>나눗셈은 {@code floor(i*n/d)} 방식이라 나머지가 앞뒤로 고르게 흩어진다 —
 * 몫으로 자르고 남는 걸 마지막 날에 몰면 1년 통독의 마지막 날이 수십 장이 된다.
 */
@Service
@RequiredArgsConstructor
public class BibleReadingPlanService {

    private final BibleRepository bibleRepository;
    private final ReadingPlanRepository planRepository;
    private final ReadingMarkRepository readingMarkRepository;

    /** 한 장을 가리키는 좌표. 계산 중에만 쓰는 값이라 서비스 안에 둔다. */
    private record Slot(int bookId, int chapter) {
    }

    /**
     * 현재 계획 + 오늘 배정. {@code viewDay} 를 주면 그 날 배정도 함께 돌려준다(다른 날 미리보기).
     */
    public PlanResponseDto getPlan(Long userId, Integer viewDay) {
        Optional<ReadingPlan> found = planRepository.findByUser(userId);
        if (found.isEmpty()) {
            return PlanResponseDto.inactive();
        }
        ReadingPlan plan = found.get();
        List<Slot> slots = slotsFor(plan.scope());
        Set<Long> readKeys = readKeys(userId);

        LocalDate today = LocalDate.now();
        long dayNumber = plan.dayNumberOn(today);

        // 오늘까지 예정된 누적 — 시작 전이면 0, 기간을 넘겼으면 전체.
        int scheduled;
        if (dayNumber <= 0) {
            scheduled = 0;
        } else if (dayNumber >= plan.days()) {
            scheduled = slots.size();
        } else {
            scheduled = boundary(slots.size(), plan.days(), (int) dayNumber);
        }

        int read = (int) slots.stream().filter(s -> readKeys.contains(key(s.bookId(), s.chapter()))).count();

        PlanDayDto todayDto = (dayNumber >= 1 && dayNumber <= plan.days())
                ? dayOf(plan, slots, readKeys, (int) dayNumber)
                : null;
        PlanDayDto viewingDto = (viewDay != null && viewDay >= 1 && viewDay <= plan.days())
                ? dayOf(plan, slots, readKeys, viewDay)
                : null;

        return new PlanResponseDto(
                true,
                plan.startDate(),
                plan.endDate(),
                plan.days(),
                plan.scope().name(),
                slots.size(),
                dayNumber,
                scheduled,
                read,
                Math.max(0, scheduled - read),
                todayDto,
                viewingDto);
    }

    /**
     * 계획 세우기(1인 1개 — 기존 계획은 덮어쓴다).
     */
    public PlanResponseDto setPlan(Long userId, int days, String scopeName, LocalDate startDate) {
        PlanScope scope = parseScope(scopeName);
        List<Slot> slots = slotsFor(scope);
        if (days > slots.size()) {
            // 장 수보다 기간이 길면 아무것도 배정되지 않는 날이 생긴다 → 애초에 막는다.
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "기간이 너무 깁니다. %s 은(는) %d장이라 최대 %d일까지 가능해요."
                            .formatted(scopeLabel(scope), slots.size(), slots.size()));
        }
        planRepository.save(new ReadingPlan(userId, startDate != null ? startDate : LocalDate.now(), days, scope));
        return getPlan(userId, null);
    }

    public PlanResponseDto clearPlan(Long userId) {
        planRepository.deleteByUser(userId);
        return PlanResponseDto.inactive();
    }

    private PlanDayDto dayOf(ReadingPlan plan, List<Slot> slots, Set<Long> readKeys, int dayNumber) {
        int from = boundary(slots.size(), plan.days(), dayNumber - 1);
        int to = boundary(slots.size(), plan.days(), dayNumber);

        List<PlanItemDto> items = new ArrayList<>(to - from);
        for (Slot slot : slots.subList(from, to)) {
            bibleRepository.findBook(slot.bookId()).ifPresent(book -> items.add(new PlanItemDto(
                    book.id(), book.name(), book.abbr(), slot.chapter(),
                    "%s %d장".formatted(book.name(), slot.chapter()),
                    readKeys.contains(key(slot.bookId(), slot.chapter())))));
        }
        return PlanDayDto.of(dayNumber, plan.dateOfDay(dayNumber), items);
    }

    /**
     * {@code dayIndex} 일까지 누적된 장 수. floor(i*n/d) — 나머지를 마지막 날에 몰지 않는다.
     */
    private int boundary(int total, int days, int dayIndex) {
        return (int) ((long) dayIndex * total / days);
    }

    private List<Slot> slotsFor(PlanScope scope) {
        List<Slot> slots = new ArrayList<>(1189);
        for (Book book : bibleRepository.findAllBooks()) {
            if (!scope.includes(book.id())) {
                continue;
            }
            for (Chapter chapter : book.chapters()) {
                slots.add(new Slot(book.id(), chapter.number()));
            }
        }
        return slots;
    }

    private Set<Long> readKeys(Long userId) {
        Set<Long> keys = new HashSet<>();
        for (ReadingMark mark : readingMarkRepository.findAllByUser(userId)) {
            keys.add(key(mark.bookId(), mark.chapter()));
        }
        return keys;
    }

    /** 권·장을 하나의 long 으로 — Set<String> 보다 가볍고 비교가 빠르다. */
    private long key(int bookId, int chapter) {
        return (long) bookId * 1000 + chapter;
    }

    private PlanScope parseScope(String name) {
        try {
            return PlanScope.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "범위는 ALL · OLD · NEW 중 하나여야 합니다.");
        }
    }

    private String scopeLabel(PlanScope scope) {
        return switch (scope) {
            case ALL -> "성경 전체";
            case OLD -> "구약";
            case NEW -> "신약";
        };
    }
}
