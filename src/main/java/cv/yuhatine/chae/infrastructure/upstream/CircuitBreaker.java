package cv.yuhatine.chae.infrastructure.upstream;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Bounded failure circuit for the upstream API. */
public class CircuitBreaker {

    public enum State {
        CLOSED, OPEN, HALF_OPEN
    }

    private final int threshold;
    private final Duration cooldown;
    private final Clock clock;
    private State state = State.CLOSED;
    private boolean probeInFlight;
    private int failures;
    private Instant openedUntil = Instant.EPOCH;

    public CircuitBreaker(int threshold, Duration cooldown, Clock clock) {
        this.threshold = Math.max(1, threshold);
        this.cooldown = cooldown == null || cooldown.isNegative() || cooldown.isZero()
                ? Duration.ofSeconds(20)
                : cooldown;
        this.clock = clock;
    }

    public CircuitBreaker(int threshold, Duration cooldown) {
        this(threshold, cooldown, Clock.systemUTC());
    }

    public synchronized boolean allow() {
        Instant now = clock.instant();
        return switch (state) {
            case CLOSED -> true;
            case OPEN -> {
                if (now.isAfter(openedUntil)) {
                    state = State.HALF_OPEN;
                    if (!probeInFlight) {
                        probeInFlight = true;
                        yield true;
                    }
                }
                yield false;
            }
            case HALF_OPEN -> {
                if (!probeInFlight) {
                    probeInFlight = true;
                    yield true;
                }
                yield false;
            }
        };
    }

    public synchronized void success() {
        state = State.CLOSED;
        probeInFlight = false;
        failures = 0;
    }

    public synchronized void failure() {
        if (state == State.HALF_OPEN) {
            state = State.OPEN;
            probeInFlight = false;
            openedUntil = clock.instant().plus(cooldown);
            return;
        }
        failures++;
        if (failures >= threshold) {
            state = State.OPEN;
            openedUntil = clock.instant().plus(cooldown);
        }
    }

    public synchronized boolean ready() {
        return state != State.OPEN;
    }

    public synchronized State state() {
        return state;
    }

    public synchronized void reset() {
        state = State.CLOSED;
        probeInFlight = false;
        failures = 0;
        openedUntil = Instant.EPOCH;
    }
}
