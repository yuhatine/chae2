package cv.yuhatine.chae.infrastructure.upstream;

/** Safe upstream error carrying a typed category; never contains raw upstream bodies or secrets. */
public class UpstreamException extends RuntimeException {

    private final UpstreamError kind;

    public UpstreamException(UpstreamError kind, String detail) {
        super(detail == null || detail.isEmpty() ? kind.label() : kind.label() + ": " + detail);
        this.kind = kind;
    }

    public UpstreamException(UpstreamError kind, String detail, Throwable cause) {
        super(detail == null || detail.isEmpty() ? kind.label() : kind.label() + ": " + detail, cause);
        this.kind = kind;
    }

    public UpstreamError kind() {
        return kind;
    }
}
