package cv.yuhatine.chae.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Structured access log for the REST API surface without credentials or bodies. */
@Component
@Order(6)
public class AccessLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("chae.access");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            if (ApiPaths.isApiSurface(request)) {
                long durationMs = (System.nanoTime() - start) / 1_000_000;
                int status = response.getStatus();
                String clientIp = request.getAttribute("chae.clientIp") instanceof String value ? value : "";
                String line = "request completed requestId=" + RequestIds.of(request)
                        + " method=" + request.getMethod()
                        + " route=" + safeRoute(request)
                        + " status=" + status
                        + " durationMs=" + durationMs
                        + " clientIp=" + clientIp;
                if (status >= 500) {
                    log.warn(line);
                } else {
                    log.info(line);
                }
            }
        }
    }

    private static String safeRoute(HttpServletRequest request) {
        String path = ApiPaths.path(request);
        return path.replaceAll("[\\r\\n\\t]", "");
    }
}
