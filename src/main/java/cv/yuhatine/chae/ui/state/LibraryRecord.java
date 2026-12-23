package cv.yuhatine.chae.ui.state;

import cv.yuhatine.chae.domain.Series;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/**
 * LibraryRecord schema v1, identical to the browser IndexedDB records of the
 * Next.js client. Every value is validated before it is stored or restored.
 */
public record LibraryRecord(
        String id,
        String title,
        String cover,
        String format,
        String status,
        LibraryChapter latestChapter,
        Integer totalChapters,
        long addedAt,
        long updatedAt,
        Long lastCheckedAt,
        String seenChapterId,
        boolean hasNewChapter,
        String lastError) {

    private static final long MAX_TIME = 4_102_444_800_000L;

    public static Optional<LibraryRecord> normalize(JsonNode raw) {
        if (raw == null || !raw.isObject()) {
            return Optional.empty();
        }
        String id = boundedText(raw, "id", 1, 64);
        String title = boundedText(raw, "title", 1, 512);
        if (id == null || title == null) {
            return Optional.empty();
        }
        String cover = boundedText(raw, "cover", 0, 2048);
        String format = boundedText(raw, "format", 0, 64);
        String status = boundedText(raw, "status", 0, 64);
        LibraryChapter latest = null;
        JsonNode latestNode = raw.get("latestChapter");
        if (latestNode != null && latestNode.isObject()) {
            String chapterId = boundedText(latestNode, "id", 1, 64);
            if (chapterId != null) {
                latest = new LibraryChapter(chapterId,
                        boundedText(latestNode, "number", 0, 32),
                        boundedText(latestNode, "releasedAt", 0, 64));
            }
        }
        Integer totalChapters = boundedInt(raw, "totalChapters", 0, 1_000_000);
        Long addedAt = boundedLong(raw, "addedAt", 0, MAX_TIME);
        Long updatedAt = boundedLong(raw, "updatedAt", 0, MAX_TIME);
        if (addedAt == null || updatedAt == null) {
            return Optional.empty();
        }
        Long lastCheckedAt = boundedLong(raw, "lastCheckedAt", 0, MAX_TIME);
        String seenChapterId = boundedText(raw, "seenChapterId", 0, 64);
        boolean hasNewChapter = booleanValue(raw, "hasNewChapter", false);
        String lastError = boundedText(raw, "lastError", 0, 512);
        return Optional.of(new LibraryRecord(id, title, cover, format, status, latest, totalChapters,
                addedAt, updatedAt, lastCheckedAt, seenChapterId, hasNewChapter, lastError));
    }

    public static LibraryRecord fromSeries(Series series, long now) {
        String title = series.title() == null || series.title().isBlank() ? series.id() : series.title();
        LibraryChapter latest = series.latestChapter() == null ? null : new LibraryChapter(
                series.latestChapter().id(),
                chapterNumberText(series.latestChapter().number()),
                series.latestChapter().releasedAt());
        return new LibraryRecord(series.id(), title, nullIfEmpty(series.cover()),
                nullIfEmpty(series.format()), nullIfEmpty(series.status()), latest,
                series.totalChapters(), now, now, null,
                latest == null ? null : latest.id(), false, null);
    }

    public LibraryRecord mergeRefresh(Series series, long now) {
        String previousLatest = latestChapter == null ? null : latestChapter.id();
        String nextLatest = series.latestChapter() == null ? null : series.latestChapter().id();
        boolean latestChanged = nextLatest != null && !nextLatest.equals(previousLatest);
        boolean unseen = latestChanged
                ? !nextLatest.equals(seenChapterId)
                : hasNewChapter && nextLatest != null && !nextLatest.equals(seenChapterId);
        LibraryChapter mergedLatest = series.latestChapter() != null
                ? new LibraryChapter(nextLatest,
                        chapterNumberText(series.latestChapter().number()),
                        series.latestChapter().releasedAt())
                : latestChapter;
        long updated = parseUpdatedAt(series.updatedAt(), now);
        return new LibraryRecord(id,
                series.title() != null && !series.title().isEmpty() ? series.title() : title,
                series.cover() != null ? series.cover() : cover,
                series.format() != null ? series.format() : format,
                series.status() != null ? series.status() : status,
                mergedLatest,
                series.totalChapters() != null ? series.totalChapters() : totalChapters,
                addedAt, updated, now, seenChapterId, unseen, null);
    }

    public LibraryRecord markSeen() {
        String seen = latestChapter != null ? latestChapter.id() : seenChapterId;
        return new LibraryRecord(id, title, cover, format, status, latestChapter, totalChapters,
                addedAt, updatedAt, lastCheckedAt, seen, false, lastError);
    }

    public LibraryRecord markSeenChapter(String chapterId) {
        boolean clearsBadge = latestChapter != null && latestChapter.id().equals(chapterId);
        return new LibraryRecord(id, title, cover, format, status, latestChapter, totalChapters,
                addedAt, updatedAt, lastCheckedAt,
                clearsBadge ? chapterId : seenChapterId,
                clearsBadge ? false : hasNewChapter, lastError);
    }

    public LibraryRecord markChecked(String error, long now) {
        return new LibraryRecord(id, title, cover, format, status, latestChapter, totalChapters,
                addedAt, updatedAt, now, seenChapterId, hasNewChapter, error);
    }

    public boolean showsNewChapter() {
        return hasNewChapter && latestChapter != null && seenChapterId != null
                && !latestChapter.id().equals(seenChapterId);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("title", title);
        map.put("cover", cover);
        map.put("format", format);
        map.put("status", status);
        if (latestChapter != null) {
            Map<String, Object> chapter = new LinkedHashMap<>();
            chapter.put("id", latestChapter.id());
            chapter.put("number", latestChapter.number());
            chapter.put("releasedAt", latestChapter.releasedAt());
            map.put("latestChapter", chapter);
        } else {
            map.put("latestChapter", null);
        }
        map.put("totalChapters", totalChapters);
        map.put("addedAt", addedAt);
        map.put("updatedAt", updatedAt);
        map.put("lastCheckedAt", lastCheckedAt);
        map.put("seenChapterId", seenChapterId);
        map.put("hasNewChapter", hasNewChapter);
        map.put("lastError", lastError);
        return map;
    }

    public static String chapterNumberText(Object value) {
        if (value instanceof Number number) {
            double asDouble = number.doubleValue();
            if (asDouble == Math.rint(asDouble)) {
                return Long.toString((long) asDouble);
            }
            return Double.toString(asDouble);
        }
        if (value instanceof String text && !text.isBlank()) {
            return text.trim();
        }
        return null;
    }

    private static long parseUpdatedAt(String value, long now) {
        if (value == null || value.isEmpty()) {
            return now;
        }
        try {
            return OffsetDateTime.parse(value).toInstant().toEpochMilli();
        } catch (RuntimeException ex) {
            try {
                return Instant.parse(value).toEpochMilli();
            } catch (RuntimeException ignored) {
                return now;
            }
        }
    }

    private static String nullIfEmpty(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static String boundedText(JsonNode node, String field, int min, int max) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isTextual()) {
            return null;
        }
        String text = value.asText();
        if (text.length() < min || text.length() > max) {
            return null;
        }
        return text;
    }

    private static Integer boundedInt(JsonNode node, String field, int min, int max) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isNumber()) {
            return null;
        }
        int parsed = value.intValue();
        return parsed < min || parsed > max ? null : parsed;
    }

    private static Long boundedLong(JsonNode node, String field, long min, long max) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isNumber()) {
            return null;
        }
        long parsed = value.longValue();
        return parsed < min || parsed > max ? null : parsed;
    }

    private static boolean booleanValue(JsonNode node, String field, boolean fallback) {
        JsonNode value = node.get(field);
        return value != null && value.isBoolean() ? value.booleanValue() : fallback;
    }
}
