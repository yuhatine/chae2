package cv.yuhatine.chae.domain;

import java.util.List;

/** Complete filter discovery document. */
public record FilterOptions(
        List<String> types,
        List<String> statuses,
        List<String> formats,
        List<Integer> minChapters,
        List<SortOption> sorts,
        List<String> popularPeriods,
        List<TaxonomyEntry> genre,
        List<TaxonomyEntry> theme,
        List<TaxonomyEntry> format,
        List<TaxonomyEntry> subformat) {
}
