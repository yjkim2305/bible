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
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 회원. 로그인 키는 유니크 (name, cohort). 관리자는 cohort null.
 *
 * <p>{@code id} 는 개인화 테이블의 {@code user_id} 와 같은 값이다. 기존 회원을 옮길 때 id 를 그대로 넣고
 * 시퀀스를 max(id) 뒤로 맞춰야 한다(scripts/migrate-legacy-db.sh).
 */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = {"name", "cohort"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String publicId;

    @Column(nullable = false)
    private String name;

    private String cohort;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    /** 관리자만 보유(BCrypt). 회원은 null. */
    private String password;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdDate;

    private LocalDateTime updatedDate;

    public static UserEntity create(String name, String cohort, UserRole role, String password) {
        UserEntity e = new UserEntity();
        e.name = name;
        e.cohort = cohort;
        e.role = role;
        e.password = password;
        return e;
    }

    /** 바꿀 수 있는 건 등급·비밀번호뿐 — 이름·소속은 로그인 키라 여기서 바꾸지 않는다. */
    public void update(UserRole role, String password) {
        this.role = role;
        this.password = password;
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
