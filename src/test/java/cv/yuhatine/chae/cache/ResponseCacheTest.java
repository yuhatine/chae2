package cv.yuhatine.chae.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cv.yuhatine.chae.infrastructure.cache.ResponseCache;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamError;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ResponseCacheTest {

    @Test
    void coalescesConcurrentLoads() throws Exception {
        ResponseCache cache = new ResponseCache(100, 1 << 20);
        AtomicInteger loads = new AtomicInteger();
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<byte[]>> futures = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            futures.add(executor.submit(() -> cache.getOrLoad("key", Duration.ofMinutes(1),
                    Duration.ofSeconds(5), () -> {
                        loads.incrementAndGet();
                        started.countDown();
                        Thread.sleep(150);
                        return "value".getBytes(StandardCharsets.UTF_8);
                    })));
        }
        started.await(5, TimeUnit.SECONDS);
        for (Future<byte[]> future : futures) {
            assertThat(new String(future.get(5, TimeUnit.SECONDS), StandardCharsets.UTF_8)).isEqualTo("value");
        }
        executor.shutdownNow();
        assertThat(loads.get()).isEqualTo(1);
        assertThat(cache.stats().coalesced()).isGreaterThanOrEqualTo(1);
        assertThat(new String(cache.get("key"), StandardCharsets.UTF_8)).isEqualTo("value");
        assertThat(cache.stats().hits()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void propagatesLoaderFailures() {
        ResponseCache cache = new ResponseCache(10, 1024);
        assertThatThrownBy(() -> cache.getOrLoad("fail", Duration.ofMinutes(1), Duration.ofSeconds(5), () -> {
            throw new UpstreamException(UpstreamError.UPSTREAM, "retcode 5");
        }))
                .isInstanceOf(UpstreamException.class)
                .hasMessageContaining("retcode 5");
        assertThat(cache.get("fail")).isNull();
        assertThat(cache.size()).isZero();
    }

    @Test
    void evictsByEntryCount() {
        ResponseCache cache = new ResponseCache(2, 1024);
        cache.put("a", new byte[]{1}, Duration.ofMinutes(1), Duration.ZERO);
        cache.put("b", new byte[]{2}, Duration.ofMinutes(1), Duration.ZERO);
        cache.put("c", new byte[]{3}, Duration.ofMinutes(1), Duration.ZERO);
        assertThat(cache.size()).isEqualTo(2);
        assertThat(cache.get("a")).isNull();
        assertThat(cache.get("c")).isNotNull();
    }
}
