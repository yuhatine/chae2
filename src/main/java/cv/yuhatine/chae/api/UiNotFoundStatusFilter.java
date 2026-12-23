package cv.yuhatine.chae.api;

import cv.yuhatine.chae.ui.support.Locales;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Marks unknown UI document requests with HTTP 404 before Vaadin renders the
 * not-found view, so deep links to nonexistent routes report the correct
 * status while keeping the client-side error page.
 */
@Component
@Order(8)
public class UiNotFoundStatusFilter extends OncePerRequestFilter {

    private static final List<Pattern> KNOWN_UI_PATHS = List.of(
            Pattern.compile("^/$"),
            Pattern.compile("^/search$"),
            Pattern.compile("^/popular$"),
            Pattern.compile("^/recommendations$"),
            Pattern.compile("^/recommendations/[^/]+$"),
            Pattern.compile("^/series/[^/]+$"),
            Pattern.compile("^/library$"),
            Pattern.compile("^/settings$"),
            Pattern.compile("^/reader/[^/]+/[^/]+$"),
            Pattern.compile("^/not-found$"));

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String method = request.getMethod();
        String path = ApiPaths.path(request);
        boolean documentRequest = ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method))
                && ApiPaths.prefersHtml(request)
                && !ApiPaths.isVaadinRequest(request)
                && !ApiPaths.isApiSurface(request)
                && !path.startsWith("/actuator")
                && !path.startsWith("/error")
                && !path.contains(".");
        if (documentRequest && Locales.stripLocalePrefix(path).isEmpty() && !isKnown(path)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
        chain.doFilter(request, response);
    }

    private static boolean isKnown(String path) {
        for (Pattern pattern : KNOWN_UI_PATHS) {
            if (pattern.matcher(path).matches()) {
                return true;
            }
        }
        return false;
    }
}
