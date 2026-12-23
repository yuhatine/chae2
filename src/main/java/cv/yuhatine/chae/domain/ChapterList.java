package cv.yuhatine.chae.domain;

import java.util.List;

/** Chapter listing response. */
public record ChapterList(
        String mangaId,
        String sortOrder,
        int count,
        boolean hasNext,
        String nextCursor,
        boolean truncated,
        List<ChapterSummary> items) {
}
