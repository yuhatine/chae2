package cv.yuhatine.chae.domain;

import java.util.List;

/** Normalized chapter detail payload. */
public record ChapterDetail(
        String id,
        String mangaId,
        Object number,
        String title,
        String url,
        String thumbnail,
        Long views,
        String releasedAt,
        int pageCount,
        ChapterLink previous,
        ChapterLink next,
        List<ChapterImage> images) {
}
