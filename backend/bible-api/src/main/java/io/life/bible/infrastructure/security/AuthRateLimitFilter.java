package io.life.bible.infrastructure.security;

import io.life.bible.common.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 인증 엔드포인트 IP 기반 속도 제한 — 로그인·가입·재설정·링크 조회.
 *
 * <p>인메모리 고정 윈도우(1분 / IP·엔드포인트당 {@value MAX_ATTEMPTS}회). 단일 인스턴스 전제.
 * 계정 단위 보호(연속 실패 잠금)는 AuthService 가 맡고, 이건 여러 아이디를 훑는 대입을 늦춘다.
 *
 * <p>보안 필터 체인 이후(LOWEST_PRECEDENCE)에 돌아 CORS 헤더가 붙은 상태에서 429 를 낸다.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_ATTEMPTS = 10;
    private static final int MAX_TRACKED_KEYS = 10_000;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String bucket = bucketOf(request);
        if (bucket != null && exceedsLimit(bucket + "|" + ClientIp.of(request))) {
            writeTooManyRequests(response);
            return;
        }
        chain.doFilter(request, response);
    }

    /** 제한 대상이면 묶음 이름, 아니면 null. */
    static String bucketOf(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        if ("POST".equals(method)) {
            return switch (uri) {
                case "/api/auth/login" -> "login";
                case "/api/auth/signup" -> "signup";
                case "/api/auth/password-reset" -> "reset";
                default -> null;
            };
        }
        if ("GET".equals(method) && uri.startsWith("/api/auth/invites/")) {
            return "invite";
        }
        return null;
    }

    private boolean exceedsLimit(String key) {
        long now = System.currentTimeMillis();
        if (windows.size() > MAX_TRACKED_KEYS) {
            windows.entrySet().removeIf(e -> now - e.getValue().start > WINDOW_MS);
        }
        Window window = windows.compute(key, (k, cur) ->
                (cur == null || now - cur.start > WINDOW_MS) ? new Window(now) : cur);
        return window.count.incrementAndGet() > MAX_ATTEMPTS;
    }

    private void writeTooManyRequests(HttpServletResponse response) throws IOException {
        response.setStatus(ErrorCode.TOO_MANY_REQUESTS.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"code\":\"" + ErrorCode.TOO_MANY_REQUESTS.getCode()
                        + "\",\"message\":\"" + ErrorCode.TOO_MANY_REQUESTS.getDefaultMessage() + "\"}");
    }

    private static final class Window {
        final long start;
        final AtomicInteger count = new AtomicInteger();

        Window(long start) {
            this.start = start;
        }
    }
}
