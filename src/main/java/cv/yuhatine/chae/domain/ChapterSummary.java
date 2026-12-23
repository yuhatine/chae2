package cv.yuhatine.chae.domain;

/** Chapter row returned by chapter listing endpoints. */
public record ChapterSummary(
        String id,
        String mangaId,
        Object number,
        String title,
        String url,
        String thumbnail,
        Long views,
        String releasedAt) {
}
