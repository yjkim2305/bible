package io.life.bible;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 성경 읽기·검색 서비스 (:8089).
 *
 * <p>로그인·토큰 발급은 하지 않는다. 인증 서버가 발급한 액세스 토큰을 공유 시크릿으로
 * 그대로 검증하므로 로그인은 한 번만 하면 된다(공유 비밀 방식).
 * {@code JWT_SECRET} 이 인증 서버와 달라지면 성경 API 만 401 이 난다.
 *
 * <p>공통 모듈(bible-common)이 {@code io.life.bible.common} 아래라 별도 ComponentScan 없이 함께 스캔된다.
 */
@SpringBootApplication
public class BibleApplication {

    public static void main(String[] args) {
        SpringApplication.run(BibleApplication.class, args);
    }
}
