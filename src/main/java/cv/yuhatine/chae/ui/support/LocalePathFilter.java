package cv.yuhatine.chae.ui.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Keeps legacy locale-prefixed deep links working (/en-US/series/...): the
 * segment is applied to the session and cookie, then the request is redirected
 * to the canonical route. Unprefixed requests negotiate once per session.
 */
@Component
@Order(-100)
public class LocalePathFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        Optional<String> stripped = Locales.stripLocalePrefix(path);
        if (stripped.isPresent() && ("GET".equalsIgnoreCase(request.getMethod())
                || "HEAD".equalsIgnoreCase(request.getMethod()))) {
            String tag = path.substring(1, path.indexOf('/', 1) > 0 ? path.indexOf('/', 1) : path.length());
            Locales.storeHttpSessionLocale(request, tag);
            Cookie cookie = new Cookie(Locales.COOKIE, Locales.normalize(tag));
            cookie.setPath("/");
            cookie.setMaxAge(60 * 60 * 24 * 365);
            cookie.setAttribute("SameSite", "Lax");
            response.addCookie(cookie);
            String target = stripped.get();
            if (request.getQueryString() != null && !request.getQueryString().isEmpty()) {
                target += "?" + request.getQueryString();
            }
            response.setStatus(HttpServletResponse.SC_FOUND);
            response.setHeader("Location", target);
            return;
        }
        if (Locales.sessionLocale() == null) {
            String cookieValue = null;
            if (request.getCookies() != null) {
                for (Cookie cookie : request.getCookies()) {
                    if (Locales.COOKIE.equals(cookie.getName())) {
                        cookieValue = cookie.getValue();
                        break;
                    }
                }
            }
            Locales.storeHttpSessionLocale(request,
                    Locales.negotiate(cookieValue, request.getHeader("Accept-Language")));
        }
        chain.doFilter(request, response);
    }
}
