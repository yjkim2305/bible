package io.life.bible.infrastructure.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 성경 요청을 감사 로그로 남긴다. 기록 규칙은 {@link BibleAuditRecorder} 참고
 * (열람은 사용자·영역별로 묶고, 변경은 전부 남긴다).
 */
@Component
@RequiredArgsConstructor
public class BibleAuditInterceptor implements HandlerInterceptor {

    private final BibleAuditRecorder recorder;

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Long actorUserId = null;
        String role = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)
                && auth.getPrincipal() instanceof Long uid) {
            actorUserId = uid;
            role = auth.getAuthorities().stream().findFirst()
                    .map(GrantedAuthority::getAuthority)
                    .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                    .orElse(null);
        }

        String path = request.getRequestURI();
        recorder.record(actorUserId, role, request.getMethod(), path,
                areaOf(path), response.getStatus(), clientIp(request));
    }

    /**
     * 열람 묶음의 기준. 같은 영역을 계속 오가는 건 한 번의 사용으로 본다 —
     * 장을 넘길 때마다 새 기록을 남기면 감사 화면이 성경으로 뒤덮인다.
     */
    private String areaOf(String path) {
        if (path.startsWith("/api/bible/reading")) return "reading";
        if (path.startsWith("/api/bible/highlights")) return "highlights";
        if (path.startsWith("/api/bible/plan")) return "plan";
        if (path.startsWith("/api/bible/search") || path.startsWith("/api/bible/refs")) return "search";
        return "read";
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
