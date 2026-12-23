package cv.yuhatine.chae.domain;

/** Offset-based pagination. */
public record Pagination(int page, int offset, int limit, int count, boolean hasNext) {
}
