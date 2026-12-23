package cv.yuhatine.chae.api;

import cv.yuhatine.chae.infrastructure.security.ClientIpResolver;
import cv.yuhatine.chae.infrastructure.security.InvalidClientAddressException;
import cv.yuhatine.chae.infrastructure.security.RateLimitResult;
import cv.yuhatine.chae.infrastructure.security.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.InetAddress;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Enforces the per-client-IP quota on the REST API surface. Forwarding
 * headers are trusted only from configured proxy CIDRs.
 */
@Component
@Order(4)
public class RateLimitFilter extends OncePerRequestFilter {

    private final ClientIpResolver resolver;
    private final RateLimiter limiter;
    private final RateLimiter imageLimiter;
    private final ErrorWriter errors;

    @org.springframework.beans.factory.annotation.Autowired
    public RateLimitFilter(ClientIpResolver resolver, RateLimiter limiter,
            cv.yuhatine.chae.config.ChaeProperties properties, ErrorWriter errors) {
        this(resolver, limiter, new RateLimiter(properties.getRateLimit().getImageRequests(),
                properties.getRateLimit().getWindow(), properties.getRateLimit().getMaxIps()), errors);
    }

    public RateLimitFilter(ClientIpResolver resolver, RateLimiter limiter, RateLimiter imageLimiter,
            ErrorWriter errors) {
        this.resolver = resolver;
        this.limiter = limiter;
        this.imageLimiter = imageLimiter;
        this.errors = errors;
    }

    public RateLimitFilter(ClientIpResolver resolver, RateLimiter limiter, ErrorWriter errors) {
        this(resolver, limiter, limiter, errors);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!ApiPaths.isApiSurface(request)) {
            chain.doFilter(request, response);
            return;
        }
        InetAddress address;
        try {
            address = resolver.resolve(request.getRemoteAddr(), request::getHeader);
        } catch (InvalidClientAddressException ex) {
            errors.write(request, response, HttpServletResponse.SC_BAD_REQUEST,
                    "invalid_client_address", "The client address could not be determined.");
            return;
        }
        String clientIp = ClientIpResolver.display(address);
        RateLimiter active = ApiPaths.path(request).startsWith("/cdn-img/") ? imageLimiter : limiter;
        RateLimitResult result = active.allow(clientIp);
        response.setHeader("X-RateLimit-Limit", Integer.toString(result.limit()));
        response.setHeader("X-RateLimit-Remaining", Integer.toString(result.remaining()));
        response.setHeader("X-RateLimit-Reset", Long.toString(result.resetAt().getEpochSecond()));
        request.setAttribute("chae.clientIp", clientIp);
        if (!result.allowed()) {
            long retrySeconds = Math.max(1, (result.retryAfter().toMillis() + 999) / 1000);
            response.setHeader("Retry-After", Long.toString(retrySeconds));
            errors.write(request, response, 429, "rate_limited", "Too many requests. Try again later.");
            return;
        }
        chain.doFilter(request, response);
    }
}
