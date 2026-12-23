package cv.yuhatine.chae.domain;

import java.util.List;

/** Aggregated home response. */
public record Home(
        List<Series> hero,
        List<Series> recommendations,
        List<Series> popularDaily,
        List<Series> projects,
        List<Series> latestUpdates) {
}
