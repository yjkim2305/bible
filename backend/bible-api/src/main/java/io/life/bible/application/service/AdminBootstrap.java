package io.life.bible.application.service;

import io.life.bible.application.repository.UserRepository;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 관리자 계정을 보장한다({@code ADMIN_NAME}·{@code ADMIN_PASSWORD}).
 *
 * <p>{@code ADMIN_PASSWORD} 가 비어 있으면 아무것도 하지 않는다 — 이미 있는 관리자 비밀번호를
 * 기본값으로 덮어쓰는 사고를 막는다. 값이 있으면 그 이름의 관리자를 만들거나 비밀번호를 그 값으로 맞춘다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.name:관리자}")
    private String adminName;

    @Value("${admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminPassword)) {
            log.info("[ADMIN_BOOTSTRAP] ADMIN_PASSWORD 미설정 — 관리자 계정 확인 건너뜀");
            return;
        }
        String hash = passwordEncoder.encode(adminPassword);
        userRepository.findFirstByNameAndRole(adminName, UserRole.ADMIN).ifPresentOrElse(
                admin -> {
                    userRepository.save(admin.withPassword(hash));
                    log.info("[ADMIN_BOOTSTRAP] 관리자 비밀번호 갱신: {}", adminName);
                },
                () -> {
                    userRepository.save(new User(null, null, adminName, null, UserRole.ADMIN, hash, null));
                    log.info("[ADMIN_BOOTSTRAP] 관리자 계정 생성: {}", adminName);
                });
    }
}
