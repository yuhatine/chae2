package cv.yuhatine.chae.infrastructure.cache;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded in-memory TTL cache with request coalescing. Values are immutable
 * byte arrays so callers never share mutable structures.
 */
public class ResponseCache {

    public static class CacheTimeoutException extends RuntimeException {
        public CacheTimeoutException() {
            super("cache load timed out");
        }
    }

    public static class CacheLoadException extends RuntimeException {
        public CacheLoadException(Throwable cause) {
            super(cause == null ? "cache load failed" : cause.getMessage(), cause);
        }
    }

    @FunctionalInterface
    public interface Loader {
        byte[] load() throws Exception;
    }

    public record Stats(long entries, long bytes, long hits, long misses, long evictions, long coalesced) {
    }

    private static final class Entry {
        byte[] value;
        Instant expires;
        Instant stale;

        Entry(byte[] value, Instant expires, Instant stale) {
            this.value = value;
            this.expires = expires;
            this.stale = stale;
        }
    }

    private final int maxEntries;
    private final long maxBytes;
    private final Clock clock;
    private final LinkedHashMap<String, Entry> entries;
    private final ConcurrentHashMap<String, CompletableFuture<byte[]>> flights = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();
    private final AtomicLong coalesced = new AtomicLong();
    private long usedBytes;

    public ResponseCache(int maxEntries, long maxBytes) {
        this(maxEntries, maxBytes, Clock.systemUTC());
    }

    public ResponseCache(int maxEntries, long maxBytes, Clock clock) {
        this.maxEntries = Math.max(1, maxEntries);
        this.maxBytes = Math.max(1, maxBytes);
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.entries = new LinkedHashMap<>(256, 0.75f, true);
    }

    public synchronized byte[] get(String key) {
        Entry entry = entries.get(key);
        if (entry == null || clock.instant().isAfter(entry.expires)) {
            misses.incrementAndGet();
            return null;
        }
        hits.incrementAndGet();
        return entry.value;
    }

    public synchronized void put(String key, byte[] value, Duration ttl, Duration stale) {
        if (value == null || value.length > maxBytes) {
            return;
        }
        Instant now = clock.instant();
        Duration staleWindow = stale == null ? Duration.ZERO : stale;
        Entry entry = new Entry(value, now.plus(ttl), now.plus(ttl).plus(staleWindow));
        Entry existing = entries.remove(key);
        if (existing != null) {
            usedBytes -= existing.value.length;
        }
        entries.put(key, entry);
        usedBytes += value.length;
        evict();
    }

    private void evict() {
        var iterator = entries.entrySet().iterator();
        while ((entries.size() > maxEntries || usedBytes > maxBytes) && iterator.hasNext()) {
            Map.Entry<String, Entry> eldest = iterator.next();
            usedBytes -= eldest.getValue().value.length;
            iterator.remove();
            evictions.incrementAndGet();
        }
    }

    /**
     * Returns a cached value or executes the loader once for concurrent callers
     * with the same key. The shared load runs on a detached virtual thread
     * bounded by loadTimeout, so one canceled waiter cannot cancel work other
     * callers need. Exceptions are unwrapped and rethrown to the caller.
     */
    public byte[] getOrLoad(String key, Duration ttl, Duration loadTimeout, Loader loader) {
        byte[] cached = get(key);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<byte[]> flight = flights.get(key);
        if (flight == null) {
            if (flights.size() >= maxEntries) {
                return runUncoalesced(key, ttl, loadTimeout, loader);
            }
            CompletableFuture<byte[]> created = new CompletableFuture<>();
            CompletableFuture<byte[]> existing = flights.putIfAbsent(key, created);
            if (existing == null) {
                flight = created;
                executor.submit(() -> {
                    try {
                        byte[] value = loader.load();
                        synchronized (this) {
                            put(key, value, ttl, Duration.ZERO);
                        }
                        created.complete(value);
                    } catch (Throwable ex) {
                        created.completeExceptionally(ex);
                    } finally {
                        flights.remove(key);
                    }
                });
            } else {
                flight = existing;
            }
        } else {
            coalesced.incrementAndGet();
        }
        return await(flight, loadTimeout);
    }

    private byte[] runUncoalesced(String key, Duration ttl, Duration loadTimeout, Loader loader) {
        CompletableFuture<byte[]> future = new CompletableFuture<>();
        executor.submit(() -> {
            try {
                byte[] value = loader.load();
                synchronized (this) {
                    put(key, value, ttl, Duration.ZERO);
                }
                future.complete(value);
            } catch (Throwable ex) {
                future.completeExceptionally(ex);
            }
        });
        return await(future, loadTimeout);
    }

    private byte[] await(CompletableFuture<byte[]> future, Duration loadTimeout) {
        try {
            return future.get(loadTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(false);
            throw new CacheTimeoutException();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new CacheLoadException(ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new CacheLoadException(cause);
        }
    }

    public synchronized void delete(String key) {
        Entry removed = entries.remove(key);
        if (removed != null) {
            usedBytes -= removed.value.length;
        }
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized long bytes() {
        return usedBytes;
    }

    public synchronized int purgeExpired() {
        Instant now = clock.instant();
        int removed = 0;
        var iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Entry> next = iterator.next();
            if (now.isAfter(next.getValue().stale)) {
                usedBytes -= next.getValue().value.length;
                iterator.remove();
                removed++;
            }
        }
        return removed;
    }

    public synchronized Stats stats() {
        return new Stats(entries.size(), usedBytes, hits.get(), misses.get(),
                evictions.get(), coalesced.get());
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
