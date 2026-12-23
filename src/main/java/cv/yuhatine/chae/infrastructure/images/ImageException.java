package cv.yuhatine.chae.infrastructure.images;

/** Safe image proxy error; never reveals upstream hosts, URLs, or raw responses. */
public class ImageException extends RuntimeException {

    private final ImageError kind;

    public ImageException(ImageError kind, String message) {
        super(message);
        this.kind = kind;
    }

    public ImageException(ImageError kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public ImageError kind() {
        return kind;
    }
}
