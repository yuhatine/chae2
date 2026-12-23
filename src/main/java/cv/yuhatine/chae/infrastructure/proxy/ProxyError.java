package cv.yuhatine.chae.infrastructure.proxy;

/** Typed outbound proxy failures. */
public enum ProxyError {
    NO_HEALTHY_PROXY("no healthy outbound proxy is available"),
    PROXY_REQUIRED("outbound proxy is required but none is configured");

    private final String message;

    ProxyError(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
