package cv.yuhatine.chae.infrastructure.images;

import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Retrieves validated CDN images through the configured proxy pool.
 * Redirects are disabled at the transport layer, so a 3xx response is a
 * failure rather than a hop to an unvalidated host.
 */
public class ImageFetcher {

    /** Started image response; the caller must close it. */
    public record ImageResponse(
            int status,
            String contentType,
            String etag,
            String lastModified,
            String cacheControl,
            long contentLength,
            ResponseBody body) implements AutoCloseable {

        @Override
        public void close() {
            if (body != null) {
                body.close();
            }
        }
    }

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/jpg", "image/png", "image/webp", "image/avif", "image/gif");

    private final ProxyPool pool;
    private final Duration timeout;
    private final long maxBytes;
    private final String userAgent;
    private final String referer;

    public ImageFetcher(ProxyPool pool, Duration timeout, long maxBytes, String userAgent, String referer) {
        this.pool = pool;
        this.timeout = timeout;
        this.maxBytes = maxBytes;
        this.userAgent = userAgent;
        this.referer = referer;
    }

    public ImageResponse fetch(ImageRegistry.Resource resource, String ifNoneMatch, String ifModifiedSince) {
        Request.Builder builder = new Request.Builder().url(resource.url()).get();
        if (userAgent != null && !userAgent.isEmpty()) {
            builder.header("User-Agent", userAgent);
        }
        if (referer != null && !referer.isEmpty()) {
            builder.header("Referer", referer);
        }
        if (ifNoneMatch != null && !ifNoneMatch.isEmpty()) {
            builder.header("If-None-Match", ifNoneMatch);
        }
        if (ifModifiedSince != null && !ifModifiedSince.isEmpty()) {
            builder.header("If-Modified-Since", ifModifiedSince);
        }
        Response response;
        try {
            response = pool.execute(builder.build(), 1, timeout);
        } catch (IOException ex) {
            throw new ImageException(ImageError.UPSTREAM_STATUS,
                    "upstream image request failed: transport failure");
        }
        if (response.code() == 304) {
            ImageResponse notModified = new ImageResponse(304,
                    response.header("Content-Type"),
                    response.header("ETag"),
                    response.header("Last-Modified"),
                    response.header("Cache-Control"),
                    -1,
                    null);
            response.close();
            return notModified;
        }
        if (response.code() != 200) {
            int status = response.code();
            response.close();
            throw new ImageException(ImageError.UPSTREAM_STATUS, "upstream image request failed: status " + status);
        }
        long contentLength = response.body() == null ? -1 : response.body().contentLength();
        if (contentLength > maxBytes) {
            response.close();
            throw new ImageException(ImageError.TOO_LARGE, "image exceeds size limit");
        }
        String contentType = response.header("Content-Type");
        if (!supportedContentType(contentType)) {
            response.close();
            throw new ImageException(ImageError.CONTENT_TYPE, "unsupported image content type");
        }
        return new ImageResponse(200, contentType, response.header("ETag"),
                response.header("Last-Modified"), response.header("Cache-Control"),
                contentLength, response.body());
    }

    public long maxBytes() {
        return maxBytes;
    }

    /** Validates the MIME type. SVG and non-image types are rejected. */
    public static boolean supportedContentType(String raw) {
        if (raw == null) {
            return false;
        }
        int semicolon = raw.indexOf(';');
        String mediaType = (semicolon >= 0 ? raw.substring(0, semicolon) : raw)
                .trim().toLowerCase(Locale.ROOT);
        return ALLOWED_CONTENT_TYPES.contains(mediaType);
    }
}
