package io.life.bible.application.service;

import io.life.bible.application.repository.UserRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 관리자 계정을 보장한다({@code ADMIN_LOGIN_ID}·{@code ADMIN_PASSWORD}·{@code ADMIN_NAME}).
 *
 * <p>{@code ADMIN_PASSWORD} 가 비어 있으면 아무것도 하지 않는다 — 이미 있는 관리자 비밀번호를
 * 덮어쓰는 사고를 막는다. 값이 있으면 그 아이디로 관리자를 만들거나, 있으면 비밀번호를 그 값으로 맞추고
 * 잠금을 푼다(관리자가 잠겼을 때의 탈출구). 비밀번호 규칙에 안 맞으면 기동은 하되 손대지 않는다.
 */
@Slf4j
@Component
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String loginId;
    private final String name;
    private final String password;

    public AdminBootstrap(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${admin.login-id:admin}") String loginId,
                          @Value("${admin.name:관리자}") String name,
                          @Value("${admin.password:}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginId = CredentialPolicy.normalizeLoginId(loginId);
        this.name = name;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(password)) {
            log.info("[ADMIN_BOOTSTRAP] ADMIN_PASSWORD 미설정 — 관리자 계정 확인 건너뜀");
            return;
        }
        try {
            CredentialPolicy.checkLoginId(loginId);
            CredentialPolicy.checkPassword(password, loginId);
        } catch (BusinessException e) {
            log.error("[ADMIN_BOOTSTRAP] 관리자 계정 설정 거부 — {} (ADMIN_LOGIN_ID/ADMIN_PASSWORD 확인)", e.getMessage());
            return;
        }
        String hash = passwordEncoder.encode(password);
        userRepository.findByLoginId(loginId).ifPresentOrElse(
                existing -> {
                    if (!existing.isAdmin()) {
                        log.error("[ADMIN_BOOTSTRAP] '{}' 는 일반 회원 아이디라 관리자로 바꾸지 않는다", loginId);
                        return;
                    }
                    userRepository.save(existing.withPassword(hash));
                    log.info("[ADMIN_BOOTSTRAP] 관리자 비밀번호 갱신: {}", loginId);
                },
                () -> {
                    userRepository.save(new User(null, null, loginId, name, null, UserRole.ADMIN, hash, 0, null, null));
                    log.info("[ADMIN_BOOTSTRAP] 관리자 계정 생성: {}", loginId);
                });
    }
}
