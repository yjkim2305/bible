package io.life.bible.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 서버 세션. PK 는 쿠키 토큰의 SHA-256(hex) — 원문은 저장하지 않는다. */
@Entity
@Table(name = "auth_session", indexes = @Index(name = "idx_auth_session_user", columnList = "userId"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthSessionEntity {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private boolean rememberMe;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime lastSeenAt;

    @Column(nullable = false)
    private LocalDateTime idleExpiresAt;

    @Column(nullable = false)
    private LocalDateTime absoluteExpiresAt;

    @Column(length = 64)
    private String ip;

    @Column(length = 255)
    private String userAgent;

    public static AuthSessionEntity of(String id, Long userId, boolean rememberMe, LocalDateTime createdAt,
                                       LocalDateTime lastSeenAt, LocalDateTime idleExpiresAt,
                                       LocalDateTime absoluteExpiresAt, String ip, String userAgent) {
        AuthSessionEntity e = new AuthSessionEntity();
        e.id = id;
        e.userId = userId;
        e.rememberMe = rememberMe;
        e.createdAt = createdAt;
        e.lastSeenAt = lastSeenAt;
        e.idleExpiresAt = idleExpiresAt;
        e.absoluteExpiresAt = absoluteExpiresAt;
        e.ip = ip;
        e.userAgent = userAgent;
        return e;
    }

    public void touch(LocalDateTime lastSeenAt, LocalDateTime idleExpiresAt) {
        this.lastSeenAt = lastSeenAt;
        this.idleExpiresAt = idleExpiresAt;
    }
}
