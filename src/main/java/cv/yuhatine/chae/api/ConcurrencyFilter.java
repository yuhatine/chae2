package cv.yuhatine.chae.api;

import cv.yuhatine.chae.config.ChaeProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.Semaphore;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Bounds concurrent inbound API requests, returning 503 overloaded beyond the limit. */
@Component
@Order(5)
public class ConcurrencyFilter extends OncePerRequestFilter {

    private final Semaphore inbound;
    private final ErrorWriter errors;

    public ConcurrencyFilter(ChaeProperties properties, ErrorWriter errors) {
        this.inbound = new Semaphore(Math.max(1, properties.getLimits().getInboundConcurrency()));
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!ApiPaths.isApiSurface(request)) {
            chain.doFilter(request, response);
            return;
        }
        if (!inbound.tryAcquire()) {
            response.setHeader("Retry-After", "1");
            errors.write(request, response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "overloaded", "The service is handling too many concurrent requests.");
            return;
        }
        try {
            chain.doFilter(request, response);
        } finally {
            inbound.release();
        }
    }
}
