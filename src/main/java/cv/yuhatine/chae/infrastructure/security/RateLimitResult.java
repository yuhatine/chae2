package cv.yuhatine.chae.infrastructure.security;

import java.time.Duration;
import java.time.Instant;

/** Decision for one rate-limited request. */
public record RateLimitResult(
        boolean allowed,
        int limit,
        int remaining,
        Instant resetAt,
        Duration retryAfter) {
}
