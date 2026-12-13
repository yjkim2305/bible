package io.life.bible.application.service;

import io.life.bible.application.repository.UserRepository;
import io.life.bible.domain.User;
import io.life.bible.domain.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 로스터(resources/members.csv, {@code name,cohort,role})를 회원으로 시드한다.
 *
 * <p>(이름, 소속) 기준 upsert — 없으면 만들고, 있으면 <b>등급만</b> CSV 값으로 맞춘다(id·publicId 보존).
 * CSV 가 로스터의 정본이라 회원 추가·책임자 교체는 CSV 수정 + 재기동으로 반영한다.
 * ADMIN 계정은 건드리지 않는다 — CSV 에 MEMBER 로 남아 있다고 관리자를 강등하면 재기동마다 권한이 사라진다.
 *
 * <p>CSV 에서 빠진 회원을 지우지는 않는다 — 지우면 그 사람의 읽기표·형광펜이 주인을 잃는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemberBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        ClassPathResource csv = new ClassPathResource("members.csv");
        if (!csv.exists()) {
            log.warn("[MEMBER_BOOTSTRAP] members.csv 없음 — 로스터 시드 건너뜀");
            return;
        }
        int created = 0, updated = 0, kept = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(csv.getInputStream(), StandardCharsets.UTF_8))) {
            br.readLine(); // 헤더
            String line;
            while ((line = br.readLine()) != null) {
                String[] c = line.split(",", -1);
                if (c.length < 3) continue;
                String name = c[0].trim();
                String cohort = c[1].trim();
                if (name.isEmpty() || cohort.isEmpty()) continue;
                UserRole role = "RESPONSIBLE".equals(c[2].trim()) ? UserRole.RESPONSIBLE : UserRole.MEMBER;

                User existing = userRepository.findByNameAndCohort(name, cohort).orElse(null);
                if (existing == null) {
                    userRepository.save(new User(null, null, name, cohort, role, null, null));
                    created++;
                } else if (existing.isAdmin() || existing.role() == role) {
                    kept++;
                } else {
                    userRepository.save(existing.withRole(role));
                    log.info("[MEMBER_BOOTSTRAP] 등급 변경 {}({}) {} → {}", name, cohort, existing.role(), role);
                    updated++;
                }
            }
        }
        log.info("[MEMBER_BOOTSTRAP] 로스터 시드 완료 — 신규 {}명, 등급변경 {}명, 유지 {}명", created, updated, kept);
    }
}
