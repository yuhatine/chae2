package cv.yuhatine.chae.ui.state;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/** Reading progress for one chapter, stored in IndexedDB "chae-progress". */
public record ProgressRecord(
        String chapterId,
        String seriesId,
        String chapterNumber,
        int page,
        int totalPages,
        long updatedAt) {

    public static Optional<ProgressRecord> normalize(JsonNode raw) {
        if (raw == null || !raw.isObject()) {
            return Optional.empty();
        }
        String chapterId = text(raw, "chapterId", 1, 64);
        String seriesId = text(raw, "seriesId", 1, 64);
        if (chapterId == null || seriesId == null) {
            return Optional.empty();
        }
        String chapterNumber = text(raw, "chapterNumber", 0, 64);
        int page = number(raw, "page", 0);
        int totalPages = number(raw, "totalPages", 0);
        long updatedAt = raw.get("updatedAt") != null && raw.get("updatedAt").isNumber()
                ? raw.get("updatedAt").longValue() : 0;
        return Optional.of(new ProgressRecord(chapterId, seriesId, chapterNumber,
                Math.max(0, page), Math.max(0, totalPages), Math.max(0, updatedAt)));
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("chapterId", chapterId);
        map.put("seriesId", seriesId);
        map.put("chapterNumber", chapterNumber);
        map.put("page", page);
        map.put("totalPages", totalPages);
        map.put("updatedAt", updatedAt);
        return map;
    }

    private static String text(JsonNode node, String field, int min, int max) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || !value.isTextual()) {
            return null;
        }
        String text = value.asText();
        return text.length() < min || text.length() > max ? null : text;
    }

    private static int number(JsonNode node, String field, int fallback) {
        JsonNode value = node.get(field);
        return value != null && value.isNumber() ? value.intValue() : fallback;
    }
}
