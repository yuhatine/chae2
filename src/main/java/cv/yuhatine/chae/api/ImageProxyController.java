package cv.yuhatine.chae.api;

import cv.yuhatine.chae.application.ImageProxyService;
import cv.yuhatine.chae.infrastructure.images.ImageFetcher;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Streams validated CDN images. Never redirects, never reveals the upstream
 * host or path, and never buffers the complete image in memory.
 */
@RestController
public class ImageProxyController {

    private static final Logger log = LoggerFactory.getLogger(ImageProxyController.class);

    private final ImageProxyService images;

    public ImageProxyController(ImageProxyService images) {
        this.images = images;
    }

    @GetMapping("/cdn-img/proxy/{hash}")
    public void proxy(@PathVariable("hash") String hash, HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        ImageRegistry.Resource resource = images.resolve(hash);
        ImageFetcher.ImageResponse image = images.fetch(resource,
                request.getHeader("If-None-Match"),
                request.getHeader("If-Modified-Since"));
        try (image) {
            if (image.status() == 304) {
                setIfPresent(response, "ETag", sanitize(image.etag()));
                setIfPresent(response, "Last-Modified", sanitize(image.lastModified()));
                setIfPresent(response, "Cache-Control", sanitize(image.cacheControl()));
                response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
                return;
            }
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType(image.contentType());
            response.setHeader("Cache-Control", "public, max-age=86400");
            response.setHeader("X-Content-Type-Options", "nosniff");
            setIfPresent(response, "ETag", sanitize(image.etag()));
            setIfPresent(response, "Last-Modified", sanitize(image.lastModified()));
            long maxBytes = images.maxBytes();
            if (image.contentLength() >= 0 && image.contentLength() <= maxBytes) {
                response.setContentLengthLong(image.contentLength());
            }
            if (image.body() == null) {
                return;
            }
            long written = 0;
            byte[] buffer = new byte[16 * 1024];
            try (InputStream input = image.body().byteStream()) {
                OutputStream output = response.getOutputStream();
                int read;
                while ((read = input.read(buffer)) != -1) {
                    written += read;
                    if (written > maxBytes) {
                        log.warn("image stream exceeded configured limit hash={}", hash);
                        throw new IOException("image stream exceeded configured limit");
                    }
                    output.write(buffer, 0, read);
                }
                output.flush();
            }
        }
    }

    private static void setIfPresent(HttpServletResponse response, String name, String value) {
        if (value != null && !value.isEmpty()) {
            response.setHeader(name, value);
        }
    }

    private static String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.replace("\r", "").replace("\n", "");
        return cleaned.length() > 512 ? cleaned.substring(0, 512) : cleaned;
    }
}
