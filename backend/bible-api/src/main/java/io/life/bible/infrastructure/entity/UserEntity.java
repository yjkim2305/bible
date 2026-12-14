package io.life.bible.infrastructure.entity;

import io.life.bible.domain.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/** 회원. 로그인 키는 유니크 {@code login_id}. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String publicId;

    @Column(nullable = false, unique = true, updatable = false, length = 20)
    private String loginId;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(length = 20)
    private String cohort;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    /** BCrypt. */
    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private int failedLoginCount;

    private LocalDateTime lockedUntil;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdDate;

    private LocalDateTime updatedDate;

    public static UserEntity create(String loginId, String name, String cohort, UserRole role, String passwordHash) {
        UserEntity e = new UserEntity();
        e.loginId = loginId;
        e.name = name;
        e.cohort = cohort;
        e.role = role;
        e.passwordHash = passwordHash;
        return e;
    }

    /** loginId·이름·소속은 바꾸지 않는다. 등급·비밀번호·잠금 상태만. */
    public void update(UserRole role, String passwordHash, int failedLoginCount, LocalDateTime lockedUntil) {
        this.role = role;
        this.passwordHash = passwordHash;
        this.failedLoginCount = failedLoginCount;
        this.lockedUntil = lockedUntil;
    }

    @PrePersist
    protected void onCreate() {
        if (publicId == null) {
            publicId = UUID.randomUUID().toString();
        }
        createdDate = LocalDateTime.now();
        updatedDate = createdDate;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedDate = LocalDateTime.now();
    }
}
