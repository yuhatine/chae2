package cv.yuhatine.chae.ui;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.ui.support.Locales;
import cv.yuhatine.chae.ui.support.Messages;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class LocalesAndMessagesTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void supportsFourLocalesWithEnglishDefault() {
        assertThat(Locales.TAGS).containsExactly("en-US", "id-ID", "ja-JP", "es-ES");
        assertThat(Locales.DEFAULT).isEqualTo("en-US");
        assertThat(Locales.normalize(null)).isEqualTo("en-US");
        assertThat(Locales.normalize("ja_jp")).isEqualTo("ja-JP");
        assertThat(Locales.normalize("pt-BR")).isEqualTo("en-US");
    }

    @Test
    void negotiatesCookieThenAcceptLanguage() {
        assertThat(Locales.negotiate("ja-JP", "en-US,en;q=0.9")).isEqualTo("ja-JP");
        assertThat(Locales.negotiate(null, "es-ES,es;q=0.9,en;q=0.8")).isEqualTo("es-ES");
        assertThat(Locales.negotiate(null, "id-ID,id;q=0.9")).isEqualTo("id-ID");
        assertThat(Locales.negotiate(null, "fr-FR,fr;q=0.9")).isEqualTo("en-US");
    }

    @Test
    void stripsLegacyLocalePrefixes() {
        assertThat(Locales.stripLocalePrefix("/en-US/series/abc")).contains("/series/abc");
        assertThat(Locales.stripLocalePrefix("/ja-JP")).contains("/");
        assertThat(Locales.stripLocalePrefix("/series/abc")).isEmpty();
        assertThat(Locales.stripLocalePrefix("/fr-FR/series/abc")).isEmpty();
    }

    @Test
    void messageBundlesHaveIdenticalKeysAndPluralFormatting() throws Exception {
        Set<String> expected = null;
        for (String tag : Locales.TAGS) {
            Set<String> keys = new HashSet<>();
            try (InputStream in = getClass().getResourceAsStream("/messages/" + tag + ".json")) {
                assertThat(in).as(tag).isNotNull();
                collectKeys(MAPPER.readTree(in), "", keys);
            }
            if (expected == null) {
                expected = keys;
            } else {
                assertThat(keys).as("keys in " + tag).isEqualTo(expected);
            }
        }
        assertThat(expected).contains("home.title", "reader.resumeTitle", "settings.styleNeobrutalism",
                "errors.notFoundTitle", "library.importSuccess");

        Messages messages = Messages.get();
        Locale en = Locales.toLocale("en-US");
        assertThat(messages.format(en, "home.chaptersCount", Map.of("count", 1))).isEqualTo("1 chapter");
        assertThat(messages.format(en, "home.chaptersCount", Map.of("count", 3))).isEqualTo("3 chapters");
        assertThat(messages.format(en, "search.resultsFor", Map.of("query", "sword")))
                .isEqualTo("Results for sword");
        assertThat(messages.text(Locales.toLocale("ja-JP"), "home.title")).isEqualTo("発見");
        assertThat(messages.text(Locales.toLocale("id-ID"), "home.title")).isEqualTo("Jelajahi");
        assertThat(messages.text(Locales.toLocale("es-ES"), "home.title")).isEqualTo("Descubrir");
        assertThat(messages.text(en, "unknown.key")).isEqualTo("unknown.key");
    }

    private static void collectKeys(JsonNode node, String prefix, Set<String> out) {
        for (Map.Entry<String, JsonNode> entry : node.properties()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            if (entry.getValue().isObject()) {
                collectKeys(entry.getValue(), key, out);
            } else {
                out.add(key);
            }
        }
    }
}
