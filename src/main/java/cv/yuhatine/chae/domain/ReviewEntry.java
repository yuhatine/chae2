package cv.yuhatine.chae.domain;

/** Public review entry. */
public record ReviewEntry(
        String id,
        String mangaId,
        Double score,
        String text,
        boolean isSpoiler,
        ReviewAuthor author,
        String createdAt) {
}
