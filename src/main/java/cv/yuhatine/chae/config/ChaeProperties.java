package cv.yuhatine.chae.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed application configuration. Defaults mirror the legacy service so the
 * documented environment variables keep working.
 */
@ConfigurationProperties(prefix = "chae")
public class ChaeProperties {

    private final Limits limits = new Limits();
    private final Proxy proxy = new Proxy();
    private final Upstream upstream = new Upstream();
    private final Images images = new Images();
    private final RateLimit rateLimit = new RateLimit();
    private final Cache cache = new Cache();
    private final Cors cors = new Cors();

    public Limits getLimits() { return limits; }
    public Proxy getProxy() { return proxy; }
    public Upstream getUpstream() { return upstream; }
    public Images getImages() { return images; }
    public RateLimit getRateLimit() { return rateLimit; }
    public Cache getCache() { return cache; }
    public Cors getCors() { return cors; }

    public static class Limits {
        private int maxRequestBodyBytes = 4096;
        private int maxQueryLength = 2048;
        private int inboundConcurrency = 256;
        private int upstreamConcurrency = 32;
        private int imageConcurrency = 24;

        public int getMaxRequestBodyBytes() { return maxRequestBodyBytes; }
        public void setMaxRequestBodyBytes(int value) { this.maxRequestBodyBytes = value; }
        public int getMaxQueryLength() { return maxQueryLength; }
        public void setMaxQueryLength(int value) { this.maxQueryLength = value; }
        public int getInboundConcurrency() { return inboundConcurrency; }
        public void setInboundConcurrency(int value) { this.inboundConcurrency = value; }
        public int getUpstreamConcurrency() { return upstreamConcurrency; }
        public void setUpstreamConcurrency(int value) { this.upstreamConcurrency = value; }
        public int getImageConcurrency() { return imageConcurrency; }
        public void setImageConcurrency(int value) { this.imageConcurrency = value; }
    }

    public static class Proxy {
        private String file = "proxies.txt";
        private boolean direct = true;
        private Duration cooldown = Duration.ofSeconds(30);
        private int maxIdleConnections = 16;
        private boolean tlsInsecureSkipVerify = false;

        public String getFile() { return file; }
        public void setFile(String value) { this.file = value; }
        public boolean isDirect() { return direct; }
        public void setDirect(boolean value) { this.direct = value; }
        public Duration getCooldown() { return cooldown; }
        public void setCooldown(Duration value) { this.cooldown = value; }
        public int getMaxIdleConnections() { return maxIdleConnections; }
        public void setMaxIdleConnections(int value) { this.maxIdleConnections = value; }
        public boolean isTlsInsecureSkipVerify() { return tlsInsecureSkipVerify; }
        public void setTlsInsecureSkipVerify(boolean value) { this.tlsInsecureSkipVerify = value; }
    }

    public static class Upstream {
        private String siteUrl = "https://s1.shinigami.mx";
        private String apiBase = "https://api.shinigami.io/v1";
        private String cdnBase = "https://cdn.shinigami.gg";
        private String apiAllowedHosts = "api.shinigami.io";
        private String cdnAllowedHosts = "cdn.shinigami.gg";
        private Duration timeout = Duration.ofSeconds(15);
        private Duration imageTimeout = Duration.ofSeconds(30);
        private long maxBodyBytes = 4L * 1024 * 1024;
        private long maxImageBytes = 25L * 1024 * 1024;
        private int maxImageStreams = 24;
        private int attempts = 3;
        private Duration backoff = Duration.ofMillis(150);
        private int circuitFailureThreshold = 5;
        private Duration circuitCooldown = Duration.ofSeconds(20);
        private String userAgent = "Mozilla/5.0 (compatible; ComicMetadataService/1.0; +https://example.invalid)";
        private boolean tlsInsecureSkipVerify = false;

        public String getSiteUrl() { return siteUrl; }
        public void setSiteUrl(String value) { this.siteUrl = value; }
        public String getApiBase() { return apiBase; }
        public void setApiBase(String value) { this.apiBase = value; }
        public String getCdnBase() { return cdnBase; }
        public void setCdnBase(String value) { this.cdnBase = value; }
        public String getApiAllowedHosts() { return apiAllowedHosts; }
        public void setApiAllowedHosts(String value) { this.apiAllowedHosts = value; }
        public String getCdnAllowedHosts() { return cdnAllowedHosts; }
        public void setCdnAllowedHosts(String value) { this.cdnAllowedHosts = value; }
        public Duration getTimeout() { return timeout; }
        public void setTimeout(Duration value) { this.timeout = value; }
        public Duration getImageTimeout() { return imageTimeout; }
        public void setImageTimeout(Duration value) { this.imageTimeout = value; }
        public long getMaxBodyBytes() { return maxBodyBytes; }
        public void setMaxBodyBytes(long value) { this.maxBodyBytes = value; }
        public long getMaxImageBytes() { return maxImageBytes; }
        public void setMaxImageBytes(long value) { this.maxImageBytes = value; }
        public int getMaxImageStreams() { return maxImageStreams; }
        public void setMaxImageStreams(int value) { this.maxImageStreams = value; }
        public int getAttempts() { return attempts; }
        public void setAttempts(int value) { this.attempts = value; }
        public Duration getBackoff() { return backoff; }
        public void setBackoff(Duration value) { this.backoff = value; }
        public int getCircuitFailureThreshold() { return circuitFailureThreshold; }
        public void setCircuitFailureThreshold(int value) { this.circuitFailureThreshold = value; }
        public Duration getCircuitCooldown() { return circuitCooldown; }
        public void setCircuitCooldown(Duration value) { this.circuitCooldown = value; }
        public String getUserAgent() { return userAgent; }
        public void setUserAgent(String value) { this.userAgent = value; }
        public boolean isTlsInsecureSkipVerify() { return tlsInsecureSkipVerify; }
        public void setTlsInsecureSkipVerify(boolean value) { this.tlsInsecureSkipVerify = value; }
    }

    public static class Images {
        private String hmacKey = "";
        private String previousKeys = "";
        private int registrySize = 200000;
        private Duration registryTtl = Duration.ofHours(168);

        public String getHmacKey() { return hmacKey; }
        public void setHmacKey(String value) { this.hmacKey = value; }
        public String getPreviousKeys() { return previousKeys; }
        public void setPreviousKeys(String value) { this.previousKeys = value; }
        public int getRegistrySize() { return registrySize; }
        public void setRegistrySize(int value) { this.registrySize = value; }
        public Duration getRegistryTtl() { return registryTtl; }
        public void setRegistryTtl(Duration value) { this.registryTtl = value; }
    }

    public static class RateLimit {
        private int requests = 60;
        private int imageRequests = 1200;
        private Duration window = Duration.ofMinutes(1);
        private int maxIps = 100000;
        private Duration cleanupInterval = Duration.ofSeconds(30);
        private String trustedProxyCidrs = "";

        public int getRequests() { return requests; }
        public void setRequests(int value) { this.requests = value; }
        public int getImageRequests() { return imageRequests; }
        public void setImageRequests(int value) { this.imageRequests = value; }
        public Duration getWindow() { return window; }
        public void setWindow(Duration value) { this.window = value; }
        public int getMaxIps() { return maxIps; }
        public void setMaxIps(int value) { this.maxIps = value; }
        public Duration getCleanupInterval() { return cleanupInterval; }
        public void setCleanupInterval(Duration value) { this.cleanupInterval = value; }
        public String getTrustedProxyCidrs() { return trustedProxyCidrs; }
        public void setTrustedProxyCidrs(String value) { this.trustedProxyCidrs = value; }
    }

    public static class Cache {
        private int maxEntries = 5000;
        private long maxBytes = 64L * 1024 * 1024;
        private Duration ttlHome = Duration.ofSeconds(60);
        private Duration ttlList = Duration.ofSeconds(45);
        private Duration ttlPopular = Duration.ofSeconds(120);
        private Duration ttlTaxonomy = Duration.ofSeconds(300);
        private Duration ttlDetail = Duration.ofSeconds(120);
        private Duration ttlReviews = Duration.ofSeconds(90);
        private Duration ttlChapters = Duration.ofSeconds(60);
        private Duration ttlChapter = Duration.ofSeconds(90);
        private Duration ttlImageMetadata = Duration.ofSeconds(120);

        public int getMaxEntries() { return maxEntries; }
        public void setMaxEntries(int value) { this.maxEntries = value; }
        public long getMaxBytes() { return maxBytes; }
        public void setMaxBytes(long value) { this.maxBytes = value; }
        public Duration getTtlHome() { return ttlHome; }
        public void setTtlHome(Duration value) { this.ttlHome = value; }
        public Duration getTtlList() { return ttlList; }
        public void setTtlList(Duration value) { this.ttlList = value; }
        public Duration getTtlPopular() { return ttlPopular; }
        public void setTtlPopular(Duration value) { this.ttlPopular = value; }
        public Duration getTtlTaxonomy() { return ttlTaxonomy; }
        public void setTtlTaxonomy(Duration value) { this.ttlTaxonomy = value; }
        public Duration getTtlDetail() { return ttlDetail; }
        public void setTtlDetail(Duration value) { this.ttlDetail = value; }
        public Duration getTtlReviews() { return ttlReviews; }
        public void setTtlReviews(Duration value) { this.ttlReviews = value; }
        public Duration getTtlChapters() { return ttlChapters; }
        public void setTtlChapters(Duration value) { this.ttlChapters = value; }
        public Duration getTtlChapter() { return ttlChapter; }
        public void setTtlChapter(Duration value) { this.ttlChapter = value; }
        public Duration getTtlImageMetadata() { return ttlImageMetadata; }
        public void setTtlImageMetadata(Duration value) { this.ttlImageMetadata = value; }
    }

    public static class Cors {
        private String allowedOrigins = "";

        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String value) { this.allowedOrigins = value; }

        public List<String> originList() {
            return csv(allowedOrigins);
        }
    }

    public List<String> apiAllowedHostList() {
        return csv(upstream.getApiAllowedHosts());
    }

    public List<String> cdnAllowedHostList() {
        return csv(upstream.getCdnAllowedHosts());
    }

    public List<String> trustedProxyCidrList() {
        return csv(rateLimit.getTrustedProxyCidrs());
    }

    public List<String> previousImageKeyList() {
        return csv(images.getPreviousKeys());
    }

    public static List<String> csv(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        LinkedHashSet<String> values = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return new ArrayList<>(values);
    }
}
