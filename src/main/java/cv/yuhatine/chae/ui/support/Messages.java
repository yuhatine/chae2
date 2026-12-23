package cv.yuhatine.chae.ui.support;

import com.ibm.icu.text.MessageFormat;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Loads the original translated JSON bundles and formats ICU messages. */
public final class Messages {

    private static final Messages INSTANCE = new Messages();

    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Map<String, String>> bundles = new HashMap<>();

    private Messages() {
    }

    public static Messages get() {
        return INSTANCE;
    }

    private synchronized Map<String, String> bundle(String tag) {
        String normalized = Locales.normalize(tag);
        Map<String, String> cached = bundles.get(normalized);
        if (cached != null) {
            return cached;
        }
        Map<String, String> flat = new LinkedHashMap<>();
        try (InputStream in = Messages.class.getResourceAsStream("/messages/" + normalized + ".json")) {
            if (in != null) {
                flatten(mapper.readTree(in), "", flat);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("read messages for " + normalized, ex);
        }
        bundles.put(normalized, flat);
        return flat;
    }

    private static void flatten(JsonNode node, String prefix, Map<String, String> out) {
        if (node == null) {
            return;
        }
        if (node.isObject()) {
            for (Map.Entry<String, JsonNode> entry : node.properties()) {
                String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
                flatten(entry.getValue(), key, out);
            }
        } else if (node.isTextual()) {
            out.put(prefix, node.asText());
        }
    }

    public String text(Locale locale, String key) {
        String value = bundle(Locales.tag(locale)).get(key);
        if (value != null) {
            return value;
        }
        return bundle(Locales.DEFAULT).getOrDefault(key, key);
    }

    public String format(Locale locale, String key, Map<String, ?> args) {
        String pattern = text(locale, key);
        if (args == null || args.isEmpty()) {
            return pattern;
        }
        try {
            return MessageFormat.format(pattern, args);
        } catch (RuntimeException ex) {
            return pattern;
        }
    }

    public String format(Locale locale, String key, Object... args) {
        if (args == null || args.length == 0) {
            return text(locale, key);
        }
        Map<String, Object> named = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i++) {
            named.put(Integer.toString(i), args[i]);
        }
        return format(locale, key, named);
    }
}
