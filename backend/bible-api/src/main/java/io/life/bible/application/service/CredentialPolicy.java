package io.life.bible.application.service;

import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 아이디·비밀번호 규칙. NIST SP 800-63B 를 따라 길이와 흔한 비밀번호 차단만 본다
 * (대소문자·특수문자 조합 강제는 오히려 예측 가능한 비밀번호를 만든다).
 */
public final class CredentialPolicy {

    public static final int PASSWORD_MIN = 10;
    public static final int PASSWORD_MAX = 64;
    /** BCrypt 는 72바이트 이후를 버린다 — 그 너머는 검증에 반영되지 않으므로 아예 받지 않는다. */
    private static final int BCRYPT_MAX_BYTES = 72;

    /** 영문 소문자로 시작, 소문자·숫자·._- 로 4~20자. */
    private static final Pattern LOGIN_ID = Pattern.compile("^[a-z][a-z0-9._-]{3,19}$");

    private static final Set<String> COMMON = Set.of(
            "1234567890", "0123456789", "12345678910", "1q2w3e4r5t", "1q2w3e4r5t6y", "qwertyuiop",
            "qwerty1234", "asdfghjkl;", "password12", "password123", "password1!", "iloveyou12",
            "abcd123456", "abc1234567", "a123456789", "qwer123456", "zxcvbnm123", "1qaz2wsx3edc",
            "11111111111", "0000000000", "1111111111", "aaaaaaaaaa", "passw0rd12", "admin12345",
            "admin1234!", "jesus12345", "jesuschrist", "hallelujah", "gracegrace", "bible12345");

    private CredentialPolicy() {
    }

    /** 앞뒤 공백 제거 + 소문자. 저장·조회 모두 이 값으로. */
    public static String normalizeLoginId(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    public static void checkLoginId(String normalized) {
        if (!LOGIN_ID.matcher(normalized).matches()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "아이디는 영문 소문자로 시작하고, 영문 소문자·숫자·. _ - 로 4~20자여야 해요.");
        }
    }

    public static void checkPassword(String password, String loginId) {
        if (password == null || password.length() < PASSWORD_MIN) {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, "비밀번호는 " + PASSWORD_MIN + "자 이상이어야 해요.");
        }
        if (password.length() > PASSWORD_MAX || password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, "비밀번호가 너무 길어요(최대 " + PASSWORD_MAX + "자, 한글은 24자).");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (loginId != null && !loginId.isEmpty() && lower.contains(loginId)) {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, "비밀번호에 아이디를 넣을 수 없어요.");
        }
        if (COMMON.contains(lower) || password.chars().distinct().count() < 4) {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, "너무 흔하거나 단순한 비밀번호예요. 다른 비밀번호를 써 주세요.");
        }
    }
}
