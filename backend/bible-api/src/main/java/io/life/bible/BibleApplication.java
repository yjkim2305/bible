package io.life.bible;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 성경 읽기·검색 서비스 (:8089).
 *
 * <p>로그인은 아이디+비밀번호, 인증은 DB 에 두는 서버 세션(HttpOnly 쿠키) — {@code SessionService}.
 *
 * <p>공통 모듈(bible-common)이 {@code io.life.bible.common} 아래라 별도 ComponentScan 없이 함께 스캔된다.
 */
@SpringBootApplication
public class BibleApplication {

    public static void main(String[] args) {
        SpringApplication.run(BibleApplication.class, args);
    }
}
