package cv.yuhatine.chae.domain;

import java.util.List;

/** A recommendation collection with its series. */
public record Recommendation(RecommendationList list, List<Series> items) {
}
