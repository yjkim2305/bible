package io.life.bible.infrastructure.audit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 성경 열람·변경을 감사 로그 테이블에 남긴다.
 *
 * <p><b>열람(GET)은 묶어서 남긴다.</b> 장을 넘길 때마다 1행이면 한 명이 하루 30장만 읽어도 30행이고,
 * 감사 화면이 성경 기록으로 뒤덮여 정작 봐야 할 관리 행위가 묻힌다.
 * 사용자·영역 조합으로 {@code viewWindow} 동안 한 번만 기록한다 — "누가 언제 성경을 썼나"에는 충분하다.
 *
 * <p>변경(PUT/DELETE)은 묶지 않는다. 읽음 표시·형광펜은 실제 데이터 변경이라 전부 남겨야 한다.
 *
 * <p>중복 방지 캐시는 인스턴스 메모리다. 다중 인스턴스로 늘리면 인스턴스 수만큼 기록될 수 있는데,
 * 감사 목적상 과하게 남는 쪽은 문제가 아니라 그대로 둔다(적게 남는 것이 문제다).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BibleAuditRecorder {

    private final BibleAuditLogJpaRepository repository;

    /** 같은 사람이 같은 영역을 다시 열어도 이 시간 안에는 기록하지 않는다. */
    @Value("${bible.audit.view-window-minutes:30}")
    private long viewWindowMinutes;

    @Value("${bible.audit.enabled:true}")
    private boolean enabled;

    /** (userId, 영역) → 마지막 기록 시각. 상한을 둬 무한정 커지지 않게 한다. */
    private static final int MAX_CACHE_ENTRIES = 5_000;
    private final Map<String, Instant> lastViewAt = new ConcurrentHashMap<>();

    /**
     * @param area 열람 영역(읽기·검색·읽기표·형광펜·통독계획). 묶음 기준이자 화면 표기의 근거
     */
    public void record(Long actorUserId, String actorRole, String method, String path,
                       String area, int status, String ip) {
        if (!enabled || actorUserId == null) {
            return;   // 비로그인 요청은 남길 사람이 없다(그런 요청은 애초에 401로 막힌다)
        }
        if ("GET".equals(method) && !shouldRecordView(actorUserId, area)) {
            return;
        }
        save(actorUserId, actorRole, method, path, status, ip);
    }

    private boolean shouldRecordView(Long userId, String area) {
        String key = userId + "|" + area;
        Instant now = Instant.now();
        Instant previous = lastViewAt.get(key);
        if (previous != null && Duration.between(previous, now).toMinutes() < viewWindowMinutes) {
            return false;
        }
        if (lastViewAt.size() >= MAX_CACHE_ENTRIES) {
            // 오래된 항목을 골라 지우는 대신 통째로 비운다 — 한 번 더 기록되는 게 전부라 손해가 없다.
            lastViewAt.clear();
        }
        lastViewAt.put(key, now);
        return true;
    }

    /**
     * 감사 기록 실패가 본 요청을 깨뜨리면 안 된다 — 성경은 이미 보여줬는데 500 을 주는 꼴이 된다.
     *
     * <p>여기에 {@code @Transactional} 을 달아도 소용없다(같은 빈 안에서 부르면 프록시를 안 탄다).
     * 애초에 인터셉터의 afterCompletion 은 요청 트랜잭션 밖이라, 리포지토리 save 가 여는
     * 자체 트랜잭션이면 충분하다.
     */
    private void save(Long actorUserId, String actorRole, String method, String path, int status, String ip) {
        try {
            repository.save(BibleAuditLogEntity.builder()
                    .actorUserId(actorUserId)
                    .actorRole(actorRole)
                    .method(method)
                    .path(path != null && path.length() > 512 ? path.substring(0, 512) : path)
                    .status(status)
                    .ip(ip)
                    .createdDate(LocalDateTime.now())
                    .build());
        } catch (Exception e) {
            log.warn("[BIBLE_AUDIT] 기록 실패: {} {} - {}", method, path, e.getMessage());
        }
    }
}
