package cv.yuhatine.chae.infrastructure.upstream;

/** Typed upstream failure categories with stable public message prefixes. */
public enum UpstreamError {
    INVALID_QUERY("invalid query"),
    INVALID_ID("invalid identifier"),
    UPSTREAM("upstream request failed"),
    NOT_FOUND("resource not found"),
    SCHEMA("unexpected upstream schema"),
    CIRCUIT_OPEN("upstream circuit is open");

    private final String label;

    UpstreamError(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
