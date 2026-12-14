package io.life.bible.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** 테스트에서 시간을 앞으로 돌리는 시계. */
final class MutableClock extends Clock {

    private Instant now = Instant.parse("2026-12-14T00:00:00Z");
    private final ZoneId zone = ZoneId.of("Asia/Seoul");

    void advance(Duration d) {
        now = now.plus(d);
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return now;
    }
}
