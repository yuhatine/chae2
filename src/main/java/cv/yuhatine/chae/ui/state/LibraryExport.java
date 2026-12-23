package cv.yuhatine.chae.ui.state;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Versioned library export/import file: {version:1, product:"chae", exportedAt, items}. */
public final class LibraryExport {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private LibraryExport() {
    }

    public static Optional<List<LibraryRecord>> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        JsonNode node;
        try {
            node = MAPPER.readTree(raw);
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
        if (node == null || !node.isObject()) {
            return Optional.empty();
        }
        JsonNode version = node.get("version");
        JsonNode product = node.get("product");
        JsonNode items = node.get("items");
        if (version == null || !version.isNumber() || version.intValue() != 1
                || product == null || !product.isTextual() || !"chae".equals(product.asText())
                || items == null || !items.isArray()) {
            return Optional.empty();
        }
        List<LibraryRecord> records = new ArrayList<>();
        for (JsonNode item : items) {
            Optional<LibraryRecord> record = LibraryRecord.normalize(item);
            if (record.isEmpty()) {
                return Optional.empty();
            }
            records.add(record.get());
        }
        return Optional.of(records);
    }

    public static String serialize(List<LibraryRecord> items) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (LibraryRecord item : items) {
            rows.add(item.toMap());
        }
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("version", 1);
        document.put("product", "chae");
        document.put("exportedAt", Instant.now().toString());
        document.put("items", rows);
        return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(document);
    }
}
