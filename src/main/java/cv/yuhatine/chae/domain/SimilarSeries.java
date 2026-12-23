package cv.yuhatine.chae.domain;

import java.util.List;

/** Similar-series response. */
public record SimilarSeries(String mangaId, int count, List<Series> items) {
}
