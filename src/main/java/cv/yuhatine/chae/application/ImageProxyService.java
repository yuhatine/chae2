package cv.yuhatine.chae.application;

import cv.yuhatine.chae.infrastructure.images.ImageFetcher;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;

/** Image proxy use case: resolve an opaque hash and fetch validated bytes. */
public class ImageProxyService {

    private final ImageRegistry registry;
    private final ImageFetcher fetcher;

    public ImageProxyService(ImageRegistry registry, ImageFetcher fetcher) {
        this.registry = registry;
        this.fetcher = fetcher;
    }

    public ImageRegistry.Resource resolve(String hash) {
        return registry.resolve(hash);
    }

    public ImageFetcher.ImageResponse fetch(ImageRegistry.Resource resource,
            String ifNoneMatch, String ifModifiedSince) {
        return fetcher.fetch(resource, ifNoneMatch, ifModifiedSince);
    }

    public long maxBytes() {
        return fetcher.maxBytes();
    }

    public ImageRegistry registry() {
        return registry;
    }
}
