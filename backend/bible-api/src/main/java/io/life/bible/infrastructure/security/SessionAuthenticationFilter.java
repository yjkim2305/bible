package io.life.bible.infrastructure.security;

import io.life.bible.application.service.SessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 세션 쿠키 → SecurityContext. principal 은 회원 내부 id(Long) — 컨트롤러들이 그대로 꺼내 쓴다.
 * 등급은 요청마다 DB 에서 읽은 값이라 변경이 바로 반영된다.
 * 현재 세션 id(해시)는 request attribute {@link #SESSION_ID_ATTR} 로 남긴다(비밀번호 변경 때 이 기기 유지용).
 *
 * <p>@Component 로 두지 않는다 — 서블릿 필터로 자동 등록되면 보안 체인 밖에서 한 번 더 돈다.
 */
@RequiredArgsConstructor
public class SessionAuthenticationFilter extends OncePerRequestFilter {

    public static final String SESSION_ID_ATTR = "bible.sessionId";

    private final SessionService sessionService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = readCookie(request);
        if (token != null) {
            sessionService.authenticate(token).ifPresent(a -> {
                var auth = new UsernamePasswordAuthenticationToken(a.user().id(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + a.user().role().name())));
                SecurityContextHolder.getContext().setAuthentication(auth);
                request.setAttribute(SESSION_ID_ATTR, a.sessionId());
            });
        }
        chain.doFilter(request, response);
    }

    static String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (SessionCookieFactory.COOKIE_NAME.equals(c.getName()) && !c.getValue().isEmpty()) {
                return c.getValue();
            }
        }
        return null;
    }
}
