package cv.yuhatine.chae.domain;

import java.util.List;

/** Normalized comic summary returned by list and detail endpoints. */
public record Series(
        String id,
        String title,
        String alternativeTitle,
        String url,
        String format,
        String type,
        Object country,
        String status,
        Object releaseYear,
        Double rating,
        Double weightedScore,
        Integer ratingCount,
        Long views,
        Long bookmarks,
        Integer totalChapters,
        ChapterLink latestChapter,
        String cover,
        String coverPortrait,
        String badge,
        String description,
        List<TaxonomyEntry> genres,
        List<TaxonomyEntry> themes,
        List<TaxonomyEntry> subformats,
        List<TaxonomyEntry> authors,
        List<TaxonomyEntry> artists,
        String updatedAt,
        Integer position) {
}
