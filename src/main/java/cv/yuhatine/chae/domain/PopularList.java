package cv.yuhatine.chae.domain;

import java.util.List;

/** Popular series response. */
public record PopularList(String period, CursorPagination pagination, List<Series> items) {
}
