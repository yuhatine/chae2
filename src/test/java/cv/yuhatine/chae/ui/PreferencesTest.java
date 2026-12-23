package cv.yuhatine.chae.ui;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.ui.state.Preferences;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class PreferencesTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void defaultsMatchLegacyDefaults() {
        Preferences defaults = Preferences.defaults();
        assertThat(defaults.visualStyle()).isEqualTo("monochrome");
        assertThat(defaults.theme()).isEqualTo("system");
        assertThat(defaults.surface()).isEqualTo("paper");
        assertThat(defaults.textScale()).isEqualTo(100.0);
        assertThat(defaults.contrast()).isEqualTo("normal");
        assertThat(defaults.reducedMotion()).isEqualTo("system");
        assertThat(defaults.readerLayout()).isEqualTo("vertical");
        assertThat(defaults.readerDirection()).isEqualTo("ltr");
        assertThat(defaults.pageFit()).isEqualTo("width");
        assertThat(defaults.autoScrollSpeed()).isEqualTo(70);
        assertThat(defaults.pinchZoom()).isFalse();
        assertThat(defaults.dataSaver()).isFalse();
        assertThat(defaults.prefetch()).isEqualTo(1);
        assertThat(defaults.libraryAutoRefresh()).isTrue();
        assertThat(defaults.refreshIntervalMinutes()).isEqualTo(60);
    }

    @Test
    void migratesLegacyStyleNames() {
        Preferences brutal = Preferences.normalize(MAPPER.readTree("{\"visualStyle\":\"brutal\"}"));
        assertThat(brutal.visualStyle()).isEqualTo("neobrutalism");
        Preferences classic = Preferences.normalize(MAPPER.readTree("{\"visualStyle\":\"classic\"}"));
        assertThat(classic.visualStyle()).isEqualTo("monochrome");
        Preferences unknown = Preferences.normalize(MAPPER.readTree("{\"visualStyle\":\"neon\"}"));
        assertThat(unknown.visualStyle()).isEqualTo("monochrome");
    }

    @Test
    void normalizesWrappedAndInvalidValues() {
        Preferences fromStorage = Preferences.fromJson("""
                {"state":{"visualStyle":"neobrutalism","theme":"dark","surface":"ink","textScale":125,
                "contrast":"strong","reducedMotion":"always","readerLayout":"paged","readerDirection":"rtl",
                "pageFit":"height","autoScrollSpeed":999,"pinchZoom":true,"dataSaver":true,"prefetch":3,
                "libraryAutoRefresh":false,"refreshIntervalMinutes":180},"version":3}
                """);
        assertThat(fromStorage.visualStyle()).isEqualTo("neobrutalism");
        assertThat(fromStorage.theme()).isEqualTo("dark");
        assertThat(fromStorage.surface()).isEqualTo("ink");
        assertThat(fromStorage.textScale()).isEqualTo(125.0);
        assertThat(fromStorage.contrast()).isEqualTo("strong");
        assertThat(fromStorage.reducedMotion()).isEqualTo("always");
        assertThat(fromStorage.readerLayout()).isEqualTo("paged");
        assertThat(fromStorage.readerDirection()).isEqualTo("rtl");
        assertThat(fromStorage.pageFit()).isEqualTo("height");
        assertThat(fromStorage.autoScrollSpeed()).isEqualTo(240);
        assertThat(fromStorage.pinchZoom()).isTrue();
        assertThat(fromStorage.dataSaver()).isTrue();
        assertThat(fromStorage.prefetch()).isEqualTo(3);
        assertThat(fromStorage.libraryAutoRefresh()).isFalse();
        assertThat(fromStorage.refreshIntervalMinutes()).isEqualTo(180);

        Preferences invalid = Preferences.normalize(MAPPER.readTree(
                "{\"textScale\":99,\"prefetch\":9,\"autoScrollSpeed\":5,\"theme\":\"neon\"}"));
        assertThat(invalid.textScale()).isEqualTo(100.0);
        assertThat(invalid.prefetch()).isEqualTo(1);
        assertThat(invalid.autoScrollSpeed()).isEqualTo(20);
        assertThat(invalid.theme()).isEqualTo("system");
    }

    @Test
    void corruptInputFallsBackToDefaults() {
        assertThat(Preferences.fromJson("not json")).isEqualTo(Preferences.defaults());
        assertThat(Preferences.fromJson(null)).isEqualTo(Preferences.defaults());
        assertThat(Preferences.normalize(null)).isEqualTo(Preferences.defaults());
    }

    @Test
    void storageJsonIsVersionedAndRoundTrips() {
        Preferences original = Preferences.defaults().withVisualStyle("neobrutalism").withDataSaver(true);
        String json = original.toStorageJson();
        assertThat(json).contains("\"version\":3").contains("\"state\"");
        Preferences restored = Preferences.fromJson(json);
        assertThat(restored).isEqualTo(original);
    }

    @Test
    void effectivePrefetchHonorsDataSaver() {
        assertThat(Preferences.defaults().withPrefetch(3).effectivePrefetch()).isEqualTo(3);
        assertThat(Preferences.defaults().withPrefetch(3).withDataSaver(true).effectivePrefetch())
                .isZero();
    }
}
