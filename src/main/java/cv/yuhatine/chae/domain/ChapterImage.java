package cv.yuhatine.chae.domain;

import java.util.List;

/** One page of a chapter. The URL points at this service's image proxy. */
public record ChapterImage(int page, String url, String lowResUrl, Integer width, Integer height) {
}
