package cv.yuhatine.chae.domain;

import java.util.List;

/** Series review response. */
public record Reviews(String mangaId, CursorPagination pagination, List<ReviewEntry> items) {
}
