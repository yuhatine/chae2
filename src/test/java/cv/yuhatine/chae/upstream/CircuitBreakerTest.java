package cv.yuhatine.chae.upstream;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.infrastructure.upstream.CircuitBreaker;
import cv.yuhatine.chae.support.TestClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CircuitBreakerTest {

    @Test
    void opensAfterThresholdAndProbesAfterCooldown() {
        TestClock clock = new TestClock(Instant.parse("2026-01-01T00:00:00Z"));
        CircuitBreaker breaker = new CircuitBreaker(2, Duration.ofSeconds(20), clock);
        assertThat(breaker.allow()).isTrue();
        breaker.failure();
        breaker.failure();
        assertThat(breaker.state()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(breaker.ready()).isFalse();
        assertThat(breaker.allow()).isFalse();

        clock.advance(Duration.ofSeconds(21));
        assertThat(breaker.allow()).isTrue();
        assertThat(breaker.state()).isEqualTo(CircuitBreaker.State.HALF_OPEN);
        assertThat(breaker.allow()).isFalse();
        breaker.failure();
        assertThat(breaker.state()).isEqualTo(CircuitBreaker.State.OPEN);

        clock.advance(Duration.ofSeconds(21));
        assertThat(breaker.allow()).isTrue();
        breaker.success();
        assertThat(breaker.state()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(breaker.ready()).isTrue();
    }
}
