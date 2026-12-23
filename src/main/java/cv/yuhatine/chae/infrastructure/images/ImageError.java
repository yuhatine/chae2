package cv.yuhatine.chae.infrastructure.images;

/** Typed image failure categories. */
public enum ImageError {
    INVALID_SOURCE,
    UNKNOWN_HASH,
    MALFORMED_HASH,
    UPSTREAM_STATUS,
    CONTENT_TYPE,
    TOO_LARGE
}
