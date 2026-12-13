package io.life.bible.controller;

import io.life.bible.application.dto.PlanRequestDto;
import io.life.bible.application.dto.PlanResponseDto;
import io.life.bible.application.service.BibleReadingPlanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 통독 계획. (인증 필요)
 *
 * <p><b>대상 사용자는 항상 토큰에서 온다.</b> 남의 계획을 보거나 고칠 수 있는 입구가 없다.
 */
@RestController
@RequestMapping("/api/bible/plan")
@RequiredArgsConstructor
public class BibleReadingPlanController {

    private final BibleReadingPlanService planService;

    private static Long userId(Authentication authentication) {
        return (Long) authentication.getPrincipal();
    }

    /**
     * 내 계획 + 오늘 배정. 계획이 없으면 {@code active=false}.
     *
     * @param day 다른 날 배정도 함께 보고 싶을 때(1-based). 없으면 오늘만
     */
    @GetMapping
    public ResponseEntity<PlanResponseDto> myPlan(Authentication authentication,
                                                  @RequestParam(required = false) Integer day) {
        return ResponseEntity.ok(planService.getPlan(userId(authentication), day));
    }

    /** 계획 세우기 — 기존 계획이 있으면 덮어쓴다(1인 1개). */
    @PutMapping
    public ResponseEntity<PlanResponseDto> setPlan(Authentication authentication,
                                                   @Valid @RequestBody PlanRequestDto request) {
        return ResponseEntity.ok(planService.setPlan(
                userId(authentication), request.days(), request.scope(), request.startDate()));
    }

    /** 계획 그만두기. 읽음 표시는 그대로 남는다 — 계획만 없어진다. */
    @DeleteMapping
    public ResponseEntity<PlanResponseDto> clearPlan(Authentication authentication) {
        return ResponseEntity.ok(planService.clearPlan(userId(authentication)));
    }
}
