package cv.yuhatine.chae.domain;

import java.util.List;

/** Normalized catalog query echoed with catalog responses. */
public record Filters(
        String q,
        String type,
        String status,
        String format,
        List<String> subformat,
        Integer minChapters,
        List<String> genre,
        List<String> theme,
        List<String> author,
        List<String> artist,
        String sort,
        String sortOrder,
        String sortLabel) {
}
