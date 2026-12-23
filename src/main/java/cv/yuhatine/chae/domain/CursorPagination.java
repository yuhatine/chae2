package cv.yuhatine.chae.domain;

/** Cursor-based pagination. */
public record CursorPagination(int limit, int count, boolean hasNext, String nextCursor) {
}
