package io.life.bible.infrastructure.web;

import io.life.bible.common.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 로그인 엔드포인트(POST /api/auth/login) IP 기반 속도 제한.
 *
 * <p>관리자 비밀번호 무차별 대입과 로스터 이름 대입을 둔화한다.
 * 인메모리 고정 윈도우(1분 / IP당 {@value MAX_ATTEMPTS}회). 단일 인스턴스 전제.
 * 다중 인스턴스/영구 제한이 필요하면 Redis 등 외부 저장소로 교체.
 *
 * <p>보안 필터 체인 이후에 실행(LOWEST_PRECEDENCE)되어 CORS 헤더가 응답에 반영된 상태에서
 * 429를 내려준다. Cloudflare 터널·nginx 등 프록시 뒤를 고려해 X-Forwarded-For 의 첫 IP를 우선 사용
 * (Cloudflare 가 실제 클라이언트 IP를 X-Forwarded-For 에 넣고 nginx 가 뒤에 덧붙이므로 첫 값이 원 클라이언트).
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private static final String LOGIN_PATH = "/api/auth/login";
    private static final long WINDOW_MS = 60_000L;     // 1분 고정 윈도우
    private static final int MAX_ATTEMPTS = 10;        // IP당 윈도우 내 허용 횟수
    private static final int MAX_TRACKED_IPS = 10_000; // 메모리 폭주 가드

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!LOGIN_PATH.equals(request.getRequestURI()) || !HttpMethod.POST.matches(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        if (exceedsLimit(clientIp(request))) {
            writeTooManyRequests(response);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean exceedsLimit(String ip) {
        long now = System.currentTimeMillis();
        if (windows.size() > MAX_TRACKED_IPS) {
            windows.entrySet().removeIf(e -> now - e.getValue().start > WINDOW_MS);
        }
        Window window = windows.compute(ip, (key, cur) ->
                (cur == null || now - cur.start > WINDOW_MS) ? new Window(now) : cur);
        return window.count.incrementAndGet() > MAX_ATTEMPTS;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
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
