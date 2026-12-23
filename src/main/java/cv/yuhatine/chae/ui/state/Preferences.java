package cv.yuhatine.chae.ui.state;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * User preferences persisted in localStorage["chae-preferences"] using the
 * same schema version 3 as the Next.js client.
 */
public record Preferences(
        String visualStyle,
        String theme,
        String surface,
        double textScale,
        String contrast,
        String reducedMotion,
        String readerLayout,
        String readerDirection,
        String pageFit,
        int autoScrollSpeed,
        boolean pinchZoom,
        boolean dataSaver,
        int prefetch,
        boolean libraryAutoRefresh,
        int refreshIntervalMinutes) {

    public static final String STORAGE_KEY = "chae-preferences";
    public static final int STORAGE_VERSION = 3;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static Preferences defaults() {
        return new Preferences("monochrome", "system", "paper", 100, "normal", "system",
                "vertical", "ltr", "width", 70, false, false, 1, true, 60);
    }

    public static Preferences normalize(JsonNode raw) {
        JsonNode source = raw;
        if (source != null && source.isObject() && source.get("state") != null
                && source.get("state").isObject()) {
            source = source.get("state");
        }
        if (source == null || !source.isObject()) {
            return defaults();
        }
        Preferences defaults = defaults();
        String visualStyle = text(source, "visualStyle");
        if ("brutal".equals(visualStyle)) {
            visualStyle = "neobrutalism";
        } else if ("classic".equals(visualStyle)) {
            visualStyle = "monochrome";
        }
        visualStyle = oneOf(visualStyle, List.of("monochrome", "neobrutalism"), defaults.visualStyle());
        return new Preferences(
                visualStyle,
                oneOf(text(source, "theme"), List.of("system", "light", "dark"), defaults.theme()),
                oneOf(text(source, "surface"), List.of("paper", "ink"), defaults.surface()),
                oneOfDouble(number(source, "textScale"), List.of(100.0, 112.5, 125.0), defaults.textScale()),
                oneOf(text(source, "contrast"), List.of("normal", "strong"), defaults.contrast()),
                oneOf(text(source, "reducedMotion"), List.of("system", "always"), defaults.reducedMotion()),
                oneOf(text(source, "readerLayout"), List.of("vertical", "paged"), defaults.readerLayout()),
                oneOf(text(source, "readerDirection"), List.of("ltr", "rtl"), defaults.readerDirection()),
                oneOf(text(source, "pageFit"), List.of("width", "height"), defaults.pageFit()),
                clampSpeed(number(source, "autoScrollSpeed"), defaults.autoScrollSpeed()),
                bool(source, "pinchZoom", defaults.pinchZoom()),
                bool(source, "dataSaver", defaults.dataSaver()),
                oneOfInt(number(source, "prefetch"), List.of(0, 1, 2, 3), defaults.prefetch()),
                bool(source, "libraryAutoRefresh", defaults.libraryAutoRefresh()),
                oneOfInt(number(source, "refreshIntervalMinutes"),
                        List.of(15, 30, 60, 180), defaults.refreshIntervalMinutes()));
    }

    public static Preferences fromJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaults();
        }
        try {
            return normalize(MAPPER.readTree(raw));
        } catch (RuntimeException ex) {
            return defaults();
        }
    }

    public Map<String, Object> toStateMap() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("visualStyle", visualStyle);
        state.put("theme", theme);
        state.put("surface", surface);
        state.put("textScale", numericScale());
        state.put("contrast", contrast);
        state.put("reducedMotion", reducedMotion);
        state.put("readerLayout", readerLayout);
        state.put("readerDirection", readerDirection);
        state.put("pageFit", pageFit);
        state.put("autoScrollSpeed", autoScrollSpeed);
        state.put("pinchZoom", pinchZoom);
        state.put("dataSaver", dataSaver);
        state.put("prefetch", prefetch);
        state.put("libraryAutoRefresh", libraryAutoRefresh);
        state.put("refreshIntervalMinutes", refreshIntervalMinutes);
        return state;
    }

    private Object numericScale() {
        if (Math.abs(textScale - Math.rint(textScale)) < 0.0001) {
            return (int) Math.rint(textScale);
        }
        return textScale;
    }

    public String toStateJson() {
        return MAPPER.writeValueAsString(toStateMap());
    }

    public String toStorageJson() {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("state", toStateMap());
        document.put("version", STORAGE_VERSION);
        return MAPPER.writeValueAsString(document);
    }

    public boolean dark() {
        return "dark".equals(theme);
    }

    public int effectivePrefetch() {
        return dataSaver ? 0 : prefetch;
    }

    public Preferences withVisualStyle(String value) {
        return new Preferences(value, theme, surface, textScale, contrast, reducedMotion, readerLayout,
                readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withTheme(String value) {
        return new Preferences(visualStyle, value, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withSurface(String value) {
        return new Preferences(visualStyle, theme, value, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withTextScale(double value) {
        return new Preferences(visualStyle, theme, surface, value, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withContrast(String value) {
        return new Preferences(visualStyle, theme, surface, textScale, value, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withReducedMotion(String value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, value,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withReaderLayout(String value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                value, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withReaderDirection(String value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, value, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withPageFit(String value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, value, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withAutoScrollSpeed(int value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, value, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withPinchZoom(boolean value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, value, dataSaver, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withDataSaver(boolean value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, value, prefetch,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withPrefetch(int value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, value,
                libraryAutoRefresh, refreshIntervalMinutes);
    }

    public Preferences withLibraryAutoRefresh(boolean value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                value, refreshIntervalMinutes);
    }

    public Preferences withRefreshIntervalMinutes(int value) {
        return new Preferences(visualStyle, theme, surface, textScale, contrast, reducedMotion,
                readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch,
                libraryAutoRefresh, value);
    }

    private static String text(JsonNode source, String field) {
        JsonNode node = source.get(field);
        return node != null && node.isTextual() ? node.asText() : null;
    }

    private static Double number(JsonNode source, String field) {
        JsonNode node = source.get(field);
        if (node == null || !node.isNumber()) {
            return null;
        }
        return node.doubleValue();
    }

    private static boolean bool(JsonNode source, String field, boolean fallback) {
        JsonNode node = source.get(field);
        return node != null && node.isBoolean() ? node.booleanValue() : fallback;
    }

    private static String oneOf(String value, List<String> allowed, String fallback) {
        return value != null && allowed.contains(value) ? value : fallback;
    }

    private static double oneOfDouble(Double value, List<Double> allowed, double fallback) {
        if (value == null) {
            return fallback;
        }
        for (Double candidate : allowed) {
            if (Math.abs(candidate - value) < 0.0001) {
                return candidate;
            }
        }
        return fallback;
    }

    private static int oneOfInt(Double value, List<Integer> allowed, int fallback) {
        if (value == null) {
            return fallback;
        }
        for (Integer candidate : allowed) {
            if (Math.abs(candidate - value) < 0.0001) {
                return candidate;
            }
        }
        return fallback;
    }

    private static int clampSpeed(Double value, int fallback) {
        if (value == null || value.isNaN() || value.isInfinite()) {
            return fallback;
        }
        long rounded = Math.round(value);
        return (int) Math.max(20, Math.min(240, rounded));
    }
}
