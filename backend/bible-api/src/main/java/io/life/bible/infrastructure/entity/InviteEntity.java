package io.life.bible.infrastructure.entity;

import io.life.bible.domain.InvitePurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 가입 초대·비밀번호 재설정 링크. 코드 원문은 저장하지 않고 SHA-256(hex)만. */
@Entity
@Table(name = "invite")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InviteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64, updatable = false)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private InvitePurpose purpose;

    @Column(updatable = false)
    private Long targetUserId;

    @Column(length = 100)
    private String memo;

    @Column(nullable = false)
    private int maxUses;

    @Column(nullable = false)
    private int usedCount;

    /** null = 무제한. */
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private boolean revoked;

    @Column(updatable = false)
    private Long createdBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static InviteEntity create(String tokenHash, InvitePurpose purpose, Long targetUserId, String memo,
                                      int maxUses, LocalDateTime expiresAt, Long createdBy, LocalDateTime createdAt) {
        InviteEntity e = new InviteEntity();
        e.tokenHash = tokenHash;
        e.purpose = purpose;
        e.targetUserId = targetUserId;
        e.memo = memo;
        e.maxUses = maxUses;
        e.expiresAt = expiresAt;
        e.createdBy = createdBy;
        e.createdAt = createdAt;
        return e;
    }

    public void update(int usedCount, boolean revoked) {
        this.usedCount = usedCount;
        this.revoked = revoked;
    }
}
