package cv.yuhatine.chae.infrastructure.images;

import java.util.List;

/** Maps trusted upstream CDN URLs to opaque public references. */
public class ImageService {

    public static final String PROXY_PATH = "/cdn-img/proxy/";

    private final ImageRegistry registry;
    private final List<String> allowedHosts;

    public ImageService(ImageRegistry registry, List<String> allowedHosts) {
        this.registry = registry;
        this.allowedHosts = allowedHosts == null ? List.of() : List.copyOf(allowedHosts);
    }

    /**
     * Validates and hashes a canonical CDN URL. An empty input yields an empty
     * output so callers can map optional fields directly.
     */
    public String proxyUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return "";
        }
        String hash = registry.register(rawUrl, allowedHosts);
        return PROXY_PATH + hash;
    }

    /** Returns the proxy path or an empty string when the source is invalid. */
    public String proxyUrlBestEffort(String rawUrl) {
        try {
            return proxyUrl(rawUrl);
        } catch (ImageException ex) {
            return "";
        }
    }

    public ImageRegistry registry() {
        return registry;
    }

    public List<String> allowedHosts() {
        return allowedHosts;
    }
}
