package cv.yuhatine.chae.domain;

import java.util.List;

/** Taxonomy listing response. */
public record TaxonomyList(String type, int count, boolean hasNext, List<TaxonomyEntry> items) {
}
