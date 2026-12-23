package cv.yuhatine.chae.config;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.application.ImageProxyService;
import cv.yuhatine.chae.infrastructure.cache.ResponseCache;
import cv.yuhatine.chae.infrastructure.images.ImageFetcher;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;
import cv.yuhatine.chae.infrastructure.images.ImageService;
import cv.yuhatine.chae.infrastructure.proxy.ProxyEndpoint;
import cv.yuhatine.chae.infrastructure.proxy.ProxyException;
import cv.yuhatine.chae.infrastructure.proxy.ProxyLoader;
import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import cv.yuhatine.chae.infrastructure.security.ClientIpResolver;
import cv.yuhatine.chae.infrastructure.security.RateLimiter;
import cv.yuhatine.chae.infrastructure.upstream.ShinigamiClient;
import jakarta.annotation.PreDestroy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/** Wires the shared services and background maintenance for the application. */
@Configuration
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    private final ChaeProperties properties;
    private ScheduledExecutorService scheduler;

    public AppConfig(ChaeProperties properties) {
        this.properties = properties;
    }

    @Bean
    public ProxyPool proxyPool() {
        ChaeProperties.Proxy proxyProps = properties.getProxy();
        List<ProxyEndpoint> endpoints = new ArrayList<>();
        Path proxyFile = Path.of(proxyProps.getFile() == null || proxyProps.getFile().isBlank()
                ? "proxies.txt" : proxyProps.getFile());
        if (Files.isRegularFile(proxyFile)) {
            ProxyLoader.LoadResult loaded = ProxyLoader.load(proxyFile, ProxyLoader.Policy.LENIENT);
            endpoints.addAll(loaded.endpoints());
            if (!loaded.diagnostics().isEmpty()) {
                log.warn("Some proxy entries were skipped count={} details={}",
                        loaded.diagnostics().size(),
                        ProxyLoader.redactedDiagnostics(loaded.diagnostics()));
            }
        } else if (!proxyProps.isDirect()) {
            throw new IllegalStateException(
                    "proxy file \"" + proxyFile + "\" is required but missing");
        }
        if (endpoints.isEmpty() && !proxyProps.isDirect()) {
            throw new ProxyException(cv.yuhatine.chae.infrastructure.proxy.ProxyError.PROXY_REQUIRED);
        }
        ProxyPool pool = new ProxyPool(endpoints, new ProxyPool.Config(
                properties.getUpstream().getTimeout(),
                proxyProps.getMaxIdleConnections(),
                proxyProps.getCooldown(),
                proxyProps.isDirect(),
                properties.getUpstream().getBackoff(),
                proxyProps.isTlsInsecureSkipVerify() || properties.getUpstream().isTlsInsecureSkipVerify()));
        log.info("Outbound proxy pool initialized proxies={} directMode={}",
                pool.size(), pool.isDirect());
        return pool;
    }

    @Bean
    public ImageRegistry imageRegistry() {
        ChaeProperties.Images imageProps = properties.getImages();
        byte[] key;
        String rawKey = imageProps.getHmacKey() == null ? "" : imageProps.getHmacKey().trim();
        if (rawKey.isEmpty()) {
            key = new byte[32];
            new SecureRandom().nextBytes(key);
            log.warn("IMAGE_HMAC_KEY is not set; generated an ephemeral key. "
                    + "Image proxy references will be invalid after restart.");
        } else {
            key = decodeKey(rawKey, "IMAGE_HMAC_KEY");
        }
        List<byte[]> previous = new ArrayList<>();
        for (String entry : properties.previousImageKeyList()) {
            previous.add(decodeKey(entry, "IMAGE_HMAC_PREVIOUS_KEYS"));
        }
        return new ImageRegistry(key, previous, imageProps.getRegistrySize(),
                imageProps.getRegistryTtl());
    }

    private static byte[] decodeKey(String raw, String name) {
        byte[] key;
        try {
            key = HexFormat.of().parseHex(raw);
        } catch (IllegalArgumentException ex) {
            key = raw.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        if (key.length < 32) {
            throw new IllegalStateException(
                    name + ": key must be at least 32 bytes (64 hex characters or 32 raw bytes)");
        }
        return key;
    }

    @Bean
    public ImageService imageService(ImageRegistry registry) {
        return new ImageService(registry, properties.cdnAllowedHostList());
    }

    @Bean
    public ShinigamiClient shinigamiClient(ObjectMapper mapper, ProxyPool proxyPool,
            ImageService imageService) {
        return new ShinigamiClient(mapper, properties, proxyPool, imageService);
    }

    @Bean
    public ResponseCache responseCache() {
        return new ResponseCache(properties.getCache().getMaxEntries(),
                properties.getCache().getMaxBytes());
    }

    @Bean
    public CatalogService catalogService(ShinigamiClient client, ResponseCache cache,
            ObjectMapper mapper) {
        return new CatalogService(client, cache, mapper, properties);
    }

    @Bean
    public ImageFetcher imageFetcher(ProxyPool proxyPool) {
        return new ImageFetcher(proxyPool,
                properties.getUpstream().getImageTimeout(),
                properties.getUpstream().getMaxImageBytes(),
                properties.getUpstream().getUserAgent(),
                stripTrailingSlash(properties.getUpstream().getSiteUrl()) + "/");
    }

    @Bean
    public ImageProxyService imageProxyService(ImageRegistry registry, ImageFetcher fetcher) {
        return new ImageProxyService(registry, fetcher);
    }

    @Bean
    public ClientIpResolver clientIpResolver() {
        return new ClientIpResolver(properties.trustedProxyCidrList());
    }

    @Bean
    public RateLimiter rateLimiter() {
        return new RateLimiter(properties.getRateLimit().getRequests(),
                properties.getRateLimit().getWindow(),
                properties.getRateLimit().getMaxIps());
    }

    @Bean
    public Maintenance maintenance(RateLimiter limiter, ImageRegistry registry,
            ResponseCache cache, ProxyPool pool) {
        Duration interval = properties.getRateLimit().getCleanupInterval();
        long millis = interval == null || interval.toMillis() <= 0 ? 30_000 : interval.toMillis();
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "chae-maintenance");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                limiter.cleanup();
                registry.purge();
                cache.purgeExpired();
            } catch (RuntimeException ex) {
                log.warn("maintenance task failed error={}", ex.getMessage());
            }
        }, millis, millis, TimeUnit.MILLISECONDS);
        return new Maintenance(scheduler, pool, cache);
    }

    private static String stripTrailingSlash(String value) {
        if (value == null) {
            return "";
        }
        String out = value;
        while (out.endsWith("/")) {
            out = out.substring(0, out.length() - 1);
        }
        return out;
    }

    /** Owns shutdown of background resources and outbound connections. */
    public static class Maintenance {
        private final ScheduledExecutorService scheduler;
        private final ProxyPool pool;
        private final ResponseCache cache;

        Maintenance(ScheduledExecutorService scheduler, ProxyPool pool, ResponseCache cache) {
            this.scheduler = scheduler;
            this.pool = pool;
            this.cache = cache;
        }

        @PreDestroy
        public void shutdown() {
            if (scheduler != null) {
                scheduler.shutdownNow();
            }
            if (pool != null) {
                pool.closeIdle();
            }
            if (cache != null) {
                cache.shutdown();
            }
        }
    }
}
