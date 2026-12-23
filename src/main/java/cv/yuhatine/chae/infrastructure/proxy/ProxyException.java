package cv.yuhatine.chae.infrastructure.proxy;

/** Safe proxy pool failure; never contains proxy credentials. */
public class ProxyException extends RuntimeException {

    private final ProxyError kind;

    public ProxyException(ProxyError kind) {
        super(kind.message());
        this.kind = kind;
    }

    public ProxyException(ProxyError kind, Throwable cause) {
        super(kind.message(), cause);
        this.kind = kind;
    }

    public ProxyError kind() {
        return kind;
    }
}
