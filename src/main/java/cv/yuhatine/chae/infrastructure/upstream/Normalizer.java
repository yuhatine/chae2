package cv.yuhatine.chae.infrastructure.upstream;

import cv.yuhatine.chae.domain.ChapterDetail;
import cv.yuhatine.chae.domain.ChapterImage;
import cv.yuhatine.chae.domain.ChapterLink;
import cv.yuhatine.chae.domain.ChapterSummary;
import cv.yuhatine.chae.domain.ReviewAuthor;
import cv.yuhatine.chae.domain.ReviewEntry;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.domain.TaxonomyEntry;
import cv.yuhatine.chae.infrastructure.images.ImageException;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;
import cv.yuhatine.chae.infrastructure.images.ImageService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/**
 * Converts provider payloads into public domain DTOs. Raw upstream shapes are
 * never exposed to callers.
 */
public class Normalizer {

    private static final Map<String, String> STATUS_LABELS =
            Map.of("1", "Ongoing", "2", "Completed", "3", "Hiatus");

    private static final Map<String, String> COUNTRY_FORMATS =
            Map.of("KR", "Manhwa", "JP", "Manga", "CN", "Manhua");

    private final String siteUrl;
    private final ImageService images;

    public Normalizer(String siteUrl, ImageService images) {
        this.siteUrl = stripTrailingSlash(siteUrl);
        this.images = images;
    }

    public static String stripTrailingSlash(String value) {
        if (value == null) {
            return "";
        }
        String out = value;
        while (out.endsWith("/")) {
            out = out.substring(0, out.length() - 1);
        }
        return out;
    }

    private List<TaxonomyEntry> taxonomyEntries(JsonNode taxonomy, String key) {
        if (taxonomy == null || !taxonomy.isObject()) {
            return List.of();
        }
        JsonNode list = taxonomy.get(key);
        if (list == null || !list.isArray()) {
            return List.of();
        }
        List<TaxonomyEntry> out = new ArrayList<>();
        for (JsonNode item : list) {
            if (item == null || !item.isObject()) {
                continue;
            }
            String name = JsonValues.text(item, "name");
            String slug = JsonValues.text(item, "slug");
            if (name.isEmpty() && slug.isEmpty()) {
                continue;
            }
            if (slug.isEmpty()) {
                slug = UpstreamParams.toSlugToken(name);
            }
            if (name.isEmpty()) {
                name = slug;
            }
            Long id = null;
            JsonNode rawId = item.get("taxonomy_id");
            if (rawId != null && !rawId.isNull()) {
                if (rawId.isNumber()) {
                    id = rawId.longValue();
                } else if (rawId.isTextual()) {
                    try {
                        id = Long.parseLong(rawId.asText().trim());
                    } catch (NumberFormatException ignored) {
                        id = null;
                    }
                }
            }
            out.add(new TaxonomyEntry(id, name, slug));
        }
        return out;
    }

    /** Normalizes a provider series object. Returns null for a null input. */
    public Series series(JsonNode raw) {
        if (raw == null || raw.isNull() || !raw.isObject()) {
            return null;
        }
        List<TaxonomyEntry> formats = taxonomyEntries(raw.get("taxonomy"), "Format");
        List<TaxonomyEntry> types = taxonomyEntries(raw.get("taxonomy"), "Type");

        String id = JsonValues.firstString(raw.get("manga_id"), raw.get("id"));
        String title = JsonValues.text(raw, "title").trim();
        String format = firstEntryName(formats);
        if (format.isEmpty()) {
            String country = JsonValues.anyText(raw.get("country_id"));
            if (!country.isEmpty()) {
                format = COUNTRY_FORMATS.getOrDefault(country, null);
            }
        }
        String type = firstEntryName(types);
        String cover = emptyToNull(proxyUrl(JsonValues.text(raw, "cover_image_url")));
        String coverPortrait = emptyToNull(proxyUrl(JsonValues.text(raw, "cover_portrait_url")));
        String description = JsonValues.text(raw, "description").trim();

        ChapterLink latestChapter = null;
        JsonNode latestIdNode = raw.get("latest_chapter_id");
        if (latestIdNode != null && !latestIdNode.isNull()) {
            String latestId = JsonValues.anyText(latestIdNode);
            if (!latestId.isEmpty()) {
                Object number = null;
                JsonNode numberNode = raw.get("latest_chapter_number");
                if (numberNode != null && !numberNode.isNull()) {
                    Object text = JsonValues.anyValue(numberNode);
                    if (text != null && !JsonValues.anyText(numberNode).isEmpty()) {
                        number = text;
                    }
                }
                String releasedAt = emptyToNull(JsonValues.text(raw, "latest_chapter_time"));
                latestChapter = new ChapterLink(latestId, number, siteUrl + "/chapter/" + latestId, releasedAt);
            }
        }

        String url = id.isEmpty() ? "" : siteUrl + "/series/" + id;
        return new Series(
                id,
                title,
                emptyToNull(JsonValues.text(raw, "alternative_title")),
                url,
                emptyToNull(format),
                emptyToNull(type),
                JsonValues.anyValue(raw.get("country_id")),
                emptyToNull(status(raw.get("status"))),
                JsonValues.anyValue(raw.get("release_year")),
                JsonValues.floatValue(raw.get("user_rate")),
                JsonValues.weightedValue(raw.get("weighted_score")),
                JsonValues.intValue(raw.get("rating_count")),
                JsonValues.longValue(raw.get("view_count")),
                JsonValues.longValue(raw.get("bookmark_count")),
                JsonValues.intValue(raw.get("total_chapters")),
                latestChapter,
                cover,
                coverPortrait,
                emptyToNull(JsonValues.text(raw, "badge_text")),
                emptyToNull(description),
                listOrNull(taxonomyEntries(raw.get("taxonomy"), "Genre")),
                listOrNull(taxonomyEntries(raw.get("taxonomy"), "Theme")),
                listOrNull(taxonomyEntries(raw.get("taxonomy"), "Subformat")),
                listOrNull(taxonomyEntries(raw.get("taxonomy"), "Author")),
                listOrNull(taxonomyEntries(raw.get("taxonomy"), "Artist")),
                emptyToNull(JsonValues.text(raw, "updated_at")),
                null);
    }

    public ChapterSummary chapterSummary(JsonNode raw) {
        if (raw == null || raw.isNull() || !raw.isObject()) {
            return null;
        }
        String id = JsonValues.anyText(raw.get("chapter_id"));
        String title = JsonValues.text(raw, "chapter_title").trim();
        return new ChapterSummary(
                id,
                emptyToNull(JsonValues.anyText(raw.get("manga_id"))),
                JsonValues.anyValue(raw.get("chapter_number")),
                emptyToNull(title),
                id.isEmpty() ? "" : siteUrl + "/chapter/" + id,
                emptyToNull(proxyUrl(JsonValues.text(raw, "thumbnail_image_url"))),
                JsonValues.longValue(raw.get("view_count")),
                emptyToNull(JsonValues.text(raw, "release_date")));
    }

    public ReviewEntry review(JsonNode raw) {
        if (raw == null || raw.isNull() || !raw.isObject()) {
            return null;
        }
        String id = JsonValues.firstString(raw.get("review_id"), raw.get("post_id"));
        String text = JsonValues.text(raw, "review_text").trim();
        ReviewAuthor author = null;
        JsonNode rawAuthor = raw.get("author");
        if (rawAuthor != null && !rawAuthor.isNull() && rawAuthor.isObject()) {
            author = new ReviewAuthor(
                    emptyToNull(JsonValues.text(rawAuthor, "name")),
                    emptyToNull(JsonValues.text(rawAuthor, "username")),
                    emptyToNull(proxyUrl(JsonValues.text(rawAuthor, "avatar"))));
        }
        return new ReviewEntry(
                id,
                emptyToNull(JsonValues.anyText(raw.get("manga_id"))),
                JsonValues.floatValue(raw.get("score")),
                text,
                raw.has("is_spoiler") && raw.get("is_spoiler").booleanValue(false),
                author,
                emptyToNull(JsonValues.text(raw, "created_at")));
    }

    /** Normalizes a chapter detail. Throws SCHEMA when the chapter has no identifier. */
    public ChapterDetail chapter(JsonNode raw) {
        if (raw == null || raw.isNull() || !raw.isObject()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "chapter detail data is not an object");
        }
        String chapterId = JsonValues.anyText(raw.get("chapter_id"));
        if (chapterId.isEmpty()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "chapter detail is missing an identifier");
        }
        JsonNode chapterNode = raw.get("chapter");
        JsonNode dataNode = JsonValues.field(chapterNode, "data");
        JsonNode dimsNode = JsonValues.field(chapterNode, "dims");
        String path = JsonValues.text(chapterNode, "path");
        String baseUrl = JsonValues.text(raw, "base_url");
        String baseUrlLow = JsonValues.text(raw, "base_url_low");
        List<String> allowedHosts = images.allowedHosts();

        List<ChapterImage> imagesOut = new ArrayList<>();
        int index = 0;
        if (dataNode != null && dataNode.isArray()) {
            for (JsonNode filenameNode : dataNode) {
                String filename = filenameNode == null || filenameNode.isNull() ? "" : filenameNode.asText("");
                int page = index + 1;
                String proxy = "";
                if (!baseUrl.isEmpty()) {
                    try {
                        ImageRegistry.Resource resource =
                                ImageRegistry.buildChapterImageUrl(baseUrl, path, filename, allowedHosts);
                        proxy = images.proxyUrl(resource.url());
                    } catch (ImageException ignored) {
                        proxy = "";
                    }
                }
                String lowRes = null;
                if (!baseUrlLow.isEmpty()) {
                    try {
                        ImageRegistry.Resource resource =
                                ImageRegistry.buildChapterImageUrl(baseUrlLow, path, filename, allowedHosts);
                        String lowProxy = images.proxyUrl(resource.url());
                        lowRes = lowProxy.isEmpty() ? null : lowProxy;
                    } catch (ImageException ignored) {
                        lowRes = null;
                    }
                }
                Integer width = null;
                Integer height = null;
                if (dimsNode != null && dimsNode.isArray() && index < dimsNode.size()) {
                    JsonNode dim = dimsNode.get(index);
                    if (dim != null && dim.isArray() && dim.size() >= 2) {
                        width = dim.get(0).intValue();
                        height = dim.get(1).intValue();
                    }
                }
                imagesOut.add(new ChapterImage(page, proxy, lowRes, width, height));
                index++;
            }
        }

        ChapterLink previous = raw.get("prev_chapter_id") != null && !raw.get("prev_chapter_id").isNull()
                ? chapterLink(raw.get("prev_chapter_id"), raw.get("prev_chapter_number"))
                : null;
        ChapterLink next = raw.get("next_chapter_id") != null && !raw.get("next_chapter_id").isNull()
                ? chapterLink(raw.get("next_chapter_id"), raw.get("next_chapter_number"))
                : null;

        return new ChapterDetail(
                chapterId,
                emptyToNull(JsonValues.anyText(raw.get("manga_id"))),
                JsonValues.anyValue(raw.get("chapter_number")),
                emptyToNull(JsonValues.text(raw, "chapter_title").trim()),
                siteUrl + "/chapter/" + chapterId,
                emptyToNull(proxyUrl(JsonValues.text(raw, "thumbnail_image_url"))),
                JsonValues.longValue(raw.get("view_count")),
                emptyToNull(JsonValues.text(raw, "release_date")),
                imagesOut.size(),
                previous,
                next,
                imagesOut);
    }

    private ChapterLink chapterLink(JsonNode idNode, JsonNode numberNode) {
        String id = JsonValues.anyText(idNode);
        if (id.isEmpty()) {
            return null;
        }
        Object number = numberNode == null || numberNode.isNull() ? null : JsonValues.anyValue(numberNode);
        return new ChapterLink(id, number, siteUrl + "/chapter/" + id, null);
    }

    private String status(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isNumber()) {
            return STATUS_LABELS.getOrDefault(JsonValues.numberLabel(node.decimalValue()), "");
        }
        return "";
    }

    private String proxyUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return "";
        }
        try {
            return images.proxyUrl(rawUrl);
        } catch (ImageException ex) {
            // Dropping an image beats leaking an untrusted URL in a response.
            return "";
        }
    }

    private static String firstEntryName(List<TaxonomyEntry> entries) {
        return entries == null || entries.isEmpty() ? "" : entries.get(0).name();
    }

    private static <T> List<T> listOrNull(List<T> value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
