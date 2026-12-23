package cv.yuhatine.chae.security;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.infrastructure.security.RateLimitResult;
import cv.yuhatine.chae.infrastructure.security.RateLimiter;
import cv.yuhatine.chae.support.TestClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    @Test
    void enforcesFixedWindowQuota() {
        TestClock clock = new TestClock(Instant.parse("2026-01-01T00:00:00Z"));
        RateLimiter limiter = new RateLimiter(3, Duration.ofSeconds(60), 100, clock);
        assertThat(limiter.allow("203.0.113.5").allowed()).isTrue();
        assertThat(limiter.allow("203.0.113.5").remaining()).isEqualTo(1);
        assertThat(limiter.allow("203.0.113.5").allowed()).isTrue();
        RateLimitResult denied = limiter.allow("203.0.113.5");
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.remaining()).isZero();
        assertThat(denied.retryAfter()).isEqualTo(Duration.ofSeconds(60));
        assertThat(limiter.allow("203.0.113.6").allowed()).isTrue();
        clock.advance(Duration.ofSeconds(61));
        assertThat(limiter.allow("203.0.113.5").allowed()).isTrue();
    }

    @Test
    void boundsStateByMaxIps() {
        TestClock clock = new TestClock(Instant.parse("2026-01-01T00:00:00Z"));
        RateLimiter limiter = new RateLimiter(5, Duration.ofSeconds(60), 2, clock);
        limiter.allow("a");
        clock.advance(Duration.ofMillis(10));
        limiter.allow("b");
        clock.advance(Duration.ofMillis(10));
        limiter.allow("c");
        assertThat(limiter.size()).isEqualTo(2);
    }

    @Test
    void cleanupDropsExpiredEntries() {
        TestClock clock = new TestClock(Instant.parse("2026-01-01T00:00:00Z"));
        RateLimiter limiter = new RateLimiter(5, Duration.ofSeconds(60), 100, clock);
        limiter.allow("a");
        clock.advance(Duration.ofMinutes(3));
        assertThat(limiter.cleanup()).isEqualTo(1);
        assertThat(limiter.size()).isZero();
    }
}
