package cv.yuhatine.chae.infrastructure.images;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Owns canonical CDN image identity, opaque HMAC hashing, and the bounded
 * trusted hash-to-resource registry used by the image proxy.
 */
public class ImageRegistry {

    /** Canonical, validated CDN identity. */
    public record Resource(String host, String path) {
        public String url() {
            return "https://" + host + path;
        }
    }

    private static final class Registration {
        Resource resource;
        Instant expiresAt;

        Registration(Resource resource, Instant expiresAt) {
            this.resource = resource;
            this.expiresAt = expiresAt;
        }
    }

    private final byte[] key;
    private final List<byte[]> previous;
    private final int maxEntries;
    private final Duration ttl;
    private final Clock clock;
    private final LinkedHashMap<String, Registration> entries;

    public ImageRegistry(byte[] key, List<byte[]> previous, int maxEntries, Duration ttl, Clock clock) {
        if (key == null || key.length < 32) {
            throw new IllegalArgumentException("image HMAC key must contain at least 32 bytes");
        }
        this.key = key.clone();
        this.previous = previous == null ? List.of() : List.copyOf(previous);
        this.maxEntries = Math.max(1, maxEntries);
        this.ttl = ttl == null || ttl.isNegative() || ttl.isZero() ? Duration.ofHours(168) : ttl;
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.entries = new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Registration> eldest) {
                return size() > ImageRegistry.this.maxEntries;
            }
        };
    }

    public ImageRegistry(byte[] key, List<byte[]> previous, int maxEntries, Duration ttl) {
        this(key, previous, maxEntries, ttl, Clock.systemUTC());
    }

    /**
     * Canonicalizes rawUrl and returns its opaque hash. The URL must be HTTPS,
     * use an allowed host, contain no query or fragment, and have a clean path
     * with no traversal or encoded separators.
     */
    public synchronized String register(String rawUrl, List<String> allowedHosts) {
        Resource resource = canonicalize(rawUrl, allowedHosts);
        String hash = hash(resource, key);
        store(hash, resource);
        return hash;
    }

    public synchronized String registerResource(Resource resource, List<String> allowedHosts) {
        if (!hostAllowed(resource.host(), allowedHosts)) {
            throw new ImageException(ImageError.INVALID_SOURCE, "invalid upstream image source: host not allowlisted");
        }
        String clean = cleanPath(resource.path());
        Resource normalized = new Resource(resource.host().toLowerCase(Locale.ROOT), clean);
        String hash = hash(normalized, key);
        store(hash, normalized);
        return hash;
    }

    public synchronized Resource resolve(String hash) {
        if (!validHash(hash)) {
            throw new ImageException(ImageError.MALFORMED_HASH, "malformed image reference");
        }
        Registration entry = entries.get(hash);
        if (entry == null) {
            throw new ImageException(ImageError.UNKNOWN_HASH, "unknown image reference");
        }
        if (clock.instant().isAfter(entry.expiresAt)) {
            entries.remove(hash);
            throw new ImageException(ImageError.UNKNOWN_HASH, "unknown image reference");
        }
        if (!verify(entry.resource, hash)) {
            throw new ImageException(ImageError.UNKNOWN_HASH, "unknown image reference");
        }
        return entry.resource;
    }

    public synchronized void delete(String hash) {
        entries.remove(hash);
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized int purge() {
        Instant now = clock.instant();
        int removed = 0;
        var iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Registration> next = iterator.next();
            if (now.isAfter(next.getValue().expiresAt)) {
                iterator.remove();
                removed++;
            }
        }
        return removed;
    }

    private void store(String hash, Resource resource) {
        Instant expires = clock.instant().plus(ttl);
        Registration existing = entries.get(hash);
        if (existing != null) {
            existing.resource = resource;
            existing.expiresAt = expires;
            return;
        }
        entries.put(hash, new Registration(resource, expires));
    }

    private String hash(Resource resource, byte[] secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            mac.update(resource.host().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
            mac.update((byte) 0);
            mac.update(resource.path().getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal());
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC unavailable", ex);
        }
    }

    private boolean verify(Resource resource, String hash) {
        if (constantTimeEquals(hash(resource, key), hash)) {
            return true;
        }
        for (byte[] old : previous) {
            if (constantTimeEquals(hash(resource, old), hash)) {
                return true;
            }
        }
        return false;
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean validHash(String hash) {
        if (hash == null || hash.length() != 43) {
            return false;
        }
        for (int i = 0; i < hash.length(); i++) {
            char c = hash.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** Validates a CDN URL and returns its canonical resource. */
    public static Resource canonicalize(String rawUrl, List<String> allowedHosts) {
        if (rawUrl == null || rawUrl.isEmpty() || rawUrl.length() > 4096) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: empty or oversized URL");
        }
        URI uri;
        try {
            uri = new URI(rawUrl);
        } catch (Exception ex) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: parse failure");
        }
        if (uri.getScheme() == null || !uri.getScheme().equalsIgnoreCase("https")) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: HTTPS required");
        }
        if (uri.getRawUserInfo() != null) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: userinfo is not allowed");
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: missing host");
        }
        host = host.toLowerCase(Locale.ROOT);
        int port = uri.getPort();
        if (port != -1 && port != 443) {
            host = host + ":" + port;
        }
        if (!hostAllowed(host, allowedHosts)) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: host not allowlisted");
        }
        if (uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: query and fragment are not allowed");
        }
        String clean = cleanPath(uri.getRawPath());
        return new Resource(host, clean);
    }

    public static String cleanPath(String escaped) {
        if (escaped == null || escaped.isEmpty()) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: empty path");
        }
        String lower = escaped.toLowerCase(Locale.ROOT);
        for (String bad : List.of("%2f", "%5c", "%00", "\\", "\0")) {
            if (lower.contains(bad)) {
                throw new ImageException(ImageError.INVALID_SOURCE,
                        "invalid upstream image source: encoded separator or control character");
            }
        }
        String decoded = percentDecode(escaped);
        if (decoded.isEmpty() || decoded.charAt(0) != '/') {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: path must be absolute");
        }
        for (String segment : decoded.split("/", -1)) {
            if (segment.equals(".") || segment.equals("..")) {
                throw new ImageException(ImageError.INVALID_SOURCE,
                        "invalid upstream image source: path traversal");
            }
        }
        String cleaned = cleanPathLexically(decoded);
        if (!cleaned.equals(decoded)) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: non-canonical path");
        }
        if (countSlashes(cleaned) < 2) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: path is too shallow");
        }
        return cleaned;
    }

    private static int countSlashes(String value) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) == '/') {
                count++;
            }
        }
        return count;
    }

    /** Equivalent to Go's path.Clean for absolute paths. */
    private static String cleanPathLexically(String path) {
        List<String> parts = new ArrayList<>();
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                if (!parts.isEmpty()) {
                    parts.remove(parts.size() - 1);
                }
                continue;
            }
            parts.add(part);
        }
        if (parts.isEmpty()) {
            return "/";
        }
        return "/" + String.join("/", parts);
    }

    public static boolean hostAllowed(String host, List<String> allowedHosts) {
        if (host == null || allowedHosts == null) {
            return false;
        }
        String normalized = host.toLowerCase(Locale.ROOT);
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        for (String allowed : allowedHosts) {
            if (allowed == null) {
                continue;
            }
            String candidate = allowed.trim().toLowerCase(Locale.ROOT);
            if (!candidate.isEmpty() && normalized.equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Composes a CDN image URL from trusted API metadata using the scraper path
     * rule, then validates it through canonicalize.
     */
    public static Resource buildChapterImageUrl(String baseUrl, String chapterPath, String filename,
            List<String> allowedHosts) {
        URI base;
        try {
            base = new URI(baseUrl == null ? "" : baseUrl);
        } catch (Exception ex) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: invalid base URL");
        }
        if (base.getScheme() == null || !base.getScheme().equalsIgnoreCase("https")
                || base.getHost() == null || base.getHost().isEmpty()) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: invalid base URL");
        }
        String baseHost = base.getHost().toLowerCase(Locale.ROOT);
        if (base.getPort() != -1 && base.getPort() != 443) {
            baseHost = baseHost + ":" + base.getPort();
        }
        if (!hostAllowed(baseHost, allowedHosts)) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: base host not allowlisted");
        }
        if (filename == null || filename.isEmpty() || filename.equals(".") || filename.equals("..")
                || filename.indexOf('/') >= 0 || filename.indexOf('\\') >= 0
                || filename.indexOf('\0') >= 0 || filename.indexOf('\r') >= 0
                || filename.indexOf('\n') >= 0) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: invalid filename");
        }
        if (chapterPath != null && (chapterPath.contains("..") || chapterPath.indexOf('\\') >= 0
                || chapterPath.indexOf('\0') >= 0 || chapterPath.indexOf('\r') >= 0
                || chapterPath.indexOf('\n') >= 0)) {
            throw new ImageException(ImageError.INVALID_SOURCE,
                    "invalid upstream image source: invalid chapter path");
        }
        String cleanChapter = chapterPath == null || chapterPath.isEmpty() ? "/" : chapterPath;
        if (!cleanChapter.startsWith("/")) {
            cleanChapter = "/" + cleanChapter;
        }
        String basePath = base.getRawPath() == null ? "" : base.getRawPath();
        String joined = cleanPathLexically(basePath + "/" + cleanChapter + "/" + filename);
        return canonicalize("https://" + baseHost + joined, allowedHosts);
    }

    private static String percentDecode(String raw) {
        byte[] bytes = raw.getBytes(StandardCharsets.UTF_8);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(bytes.length);
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] == '%' && i + 2 < bytes.length) {
                int hi = Character.digit((char) bytes[i + 1], 16);
                int lo = Character.digit((char) bytes[i + 2], 16);
                if (hi >= 0 && lo >= 0) {
                    out.write((hi << 4) + lo);
                    i += 2;
                    continue;
                }
            }
            if (bytes[i] == '%') {
                throw new ImageException(ImageError.INVALID_SOURCE,
                        "invalid upstream image source: malformed path escaping");
            }
            out.write(bytes[i]);
        }
        return out.toString(StandardCharsets.UTF_8);
    }
}
