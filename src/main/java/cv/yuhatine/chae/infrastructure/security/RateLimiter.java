package cv.yuhatine.chae.infrastructure.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fixed-window request quota per client address. State is bounded by an entry
 * cap with least-recently-used eviction and periodic expiry cleanup, so a
 * spoofing flood cannot grow memory without bound.
 */
public class RateLimiter {

    private static final class Bucket {
        int count;
        Instant resetAt;
        Instant lastSeen;

        Bucket(int count, Instant resetAt, Instant lastSeen) {
            this.count = count;
            this.resetAt = resetAt;
            this.lastSeen = lastSeen;
        }
    }

    private final int requests;
    private final Duration window;
    private final int maxIps;
    private final Clock clock;
    private final LinkedHashMap<String, Bucket> buckets =
            new LinkedHashMap<>(256, 0.75f, true);

    public RateLimiter(int requests, Duration window, int maxIps) {
        this(requests, window, maxIps, Clock.systemUTC());
    }

    public RateLimiter(int requests, Duration window, int maxIps, Clock clock) {
        this.requests = Math.max(1, requests);
        this.window = window == null || window.toMillis() < 1000 ? Duration.ofMinutes(1) : window;
        this.maxIps = Math.max(1, maxIps);
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    public synchronized RateLimitResult allow(String key) {
        Instant now = clock.instant();
        cleanupExpired(now);
        Bucket bucket = buckets.get(key);
        if (bucket == null) {
            if (buckets.size() >= maxIps) {
                Iterator<String> oldest = buckets.keySet().iterator();
                if (oldest.hasNext()) {
                    oldest.next();
                    oldest.remove();
                }
            }
            bucket = new Bucket(0, now.plus(window), now);
            buckets.put(key, bucket);
        }
        bucket.lastSeen = now;
        if (!now.isBefore(bucket.resetAt)) {
            bucket.count = 0;
            bucket.resetAt = now.plus(window);
        }
        if (bucket.count < requests) {
            bucket.count++;
            return new RateLimitResult(true, requests, requests - bucket.count, bucket.resetAt, Duration.ZERO);
        }
        Duration retry = Duration.between(now, bucket.resetAt);
        if (retry.isNegative()) {
            retry = Duration.ZERO;
        }
        return new RateLimitResult(false, requests, 0, bucket.resetAt, retry);
    }

    public synchronized int cleanup() {
        return cleanupExpired(clock.instant());
    }

    public synchronized int size() {
        return buckets.size();
    }

    private int cleanupExpired(Instant now) {
        int removed = 0;
        Iterator<Map.Entry<String, Bucket>> iterator = buckets.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Bucket> next = iterator.next();
            Bucket bucket = next.getValue();
            if (now.isAfter(bucket.resetAt)
                    && Duration.between(bucket.lastSeen, now).compareTo(window) > 0) {
                iterator.remove();
                removed++;
            }
        }
        return removed;
    }
}
