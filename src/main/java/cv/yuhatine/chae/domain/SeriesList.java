package cv.yuhatine.chae.domain;

import java.util.List;

/** Catalog/search response. */
public record SeriesList(Filters filters, Pagination pagination, List<Series> items) {
}
