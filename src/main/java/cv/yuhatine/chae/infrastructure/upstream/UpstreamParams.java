package cv.yuhatine.chae.infrastructure.upstream;

import cv.yuhatine.chae.domain.Filters;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Query normalization, aliases, identifier extraction and cache keys.
 * Behavior mirrors the Go implementation exactly.
 */
public final class UpstreamParams {

    public static final int DEFAULT_LIMIT = 24;
    public static final int MAX_LIMIT = 100;
    public static final int MAX_PAGES = 50;
    public static final int DEFAULT_TAX_LIMIT = 100;
    public static final int MAX_TAX_LIMIT = 200;

    private static final Pattern SLUG = Pattern.compile("^[a-z0-9][a-z0-9-]{0,127}$");
    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern CURSOR = Pattern.compile("^[A-Za-z0-9_.~=-]{1,256}$");

    private static final Map<String, String> STATUS_ALIASES = Map.of(
            "ongoing", "ongoing",
            "berlangsung", "ongoing",
            "completed", "completed",
            "complete", "completed",
            "tamat", "completed",
            "hiatus", "hiatus");

    private static final Map<String, String> TYPE_ALIASES = Map.of(
            "project", "project",
            "mirror", "mirror");

    private static final Map<String, String> FORMAT_ALIASES = Map.of(
            "manhwa", "manhwa",
            "manga", "manga",
            "manhua", "manhua");

    private record SortMapping(String sort, String order, String label) {
    }

    private static final Map<String, SortMapping> SORT_MAP = Map.ofEntries(
            Map.entry("latest", new SortMapping("latest", "desc", "Latest update")),
            Map.entry("update", new SortMapping("latest", "desc", "Latest update")),
            Map.entry("update-terbaru", new SortMapping("latest", "desc", "Latest update")),
            Map.entry("recent", new SortMapping("latest", "desc", "Latest update")),
            Map.entry("new", new SortMapping("new_manga", "desc", "New series")),
            Map.entry("new_manga", new SortMapping("new_manga", "desc", "New series")),
            Map.entry("new-manga", new SortMapping("new_manga", "desc", "New series")),
            Map.entry("seri-terbaru", new SortMapping("new_manga", "desc", "New series")),
            Map.entry("newest", new SortMapping("new_manga", "desc", "New series")),
            Map.entry("popular", new SortMapping("popularity", "desc", "Most popular")),
            Map.entry("popularity", new SortMapping("popularity", "desc", "Most popular")),
            Map.entry("paling-populer", new SortMapping("popularity", "desc", "Most popular")),
            Map.entry("populer", new SortMapping("popularity", "desc", "Most popular")),
            Map.entry("rating", new SortMapping("rating", "desc", "Top rated")),
            Map.entry("rating-tertinggi", new SortMapping("rating", "desc", "Top rated")),
            Map.entry("top-rated", new SortMapping("rating", "desc", "Top rated")),
            Map.entry("az", new SortMapping("title", "asc", "A-Z")),
            Map.entry("a-z", new SortMapping("title", "asc", "A-Z")),
            Map.entry("title", new SortMapping("title", "asc", "A-Z")),
            Map.entry("za", new SortMapping("title", "desc", "Z-A")),
            Map.entry("z-a", new SortMapping("title", "desc", "Z-A")));

    private static final Map<String, String> POPULAR_PERIODS = Map.ofEntries(
            Map.entry("daily", "daily"),
            Map.entry("harian", "daily"),
            Map.entry("day", "daily"),
            Map.entry("weekly", "weekly"),
            Map.entry("mingguan", "weekly"),
            Map.entry("week", "weekly"),
            Map.entry("alltime", "all_time"),
            Map.entry("all-time", "all_time"),
            Map.entry("all_time", "all_time"),
            Map.entry("all", "all_time"));

    private static final Set<String> TAXONOMY_TYPES =
            Set.of("genre", "theme", "format", "subformat", "author", "artist");

    private static final Map<String, String> GENRE_ALIASES = Map.of(
            "josei", "josei-genre",
            "bl", "boys-love",
            "gl", "girls-love");

    private static final Map<String, String> THEME_ALIASES = Map.of(
            "cooking", "cooking-2",
            "demons", "demons-2",
            "harem", "harem-2",
            "magic", "magic-2",
            "regression", "regression-2",
            "revenge", "revenge-2",
            "system", "system-status-window");

    private static final Map<String, String> SUBFORMAT_ALIASES = Map.of(
            "adaptation", "adaptation-2",
            "adaptasi", "adaptation-2");

    private UpstreamParams() {
    }

    /** Raw query input accepted by the catalog endpoints. */
    public record ListOptions(
            String q,
            String type,
            String status,
            String format,
            List<String> subformat,
            List<String> genre,
            List<String> theme,
            List<String> author,
            List<String> artist,
            Integer minChapters,
            String sort,
            String sortOrder,
            Integer page,
            Integer offset,
            int limit) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {
            private String q;
            private String type;
            private String status;
            private String format;
            private List<String> subformat = List.of();
            private List<String> genre = List.of();
            private List<String> theme = List.of();
            private List<String> author = List.of();
            private List<String> artist = List.of();
            private Integer minChapters;
            private String sort;
            private String sortOrder;
            private Integer page;
            private Integer offset;
            private int limit;

            public Builder q(String value) { this.q = value; return this; }
            public Builder type(String value) { this.type = value; return this; }
            public Builder status(String value) { this.status = value; return this; }
            public Builder format(String value) { this.format = value; return this; }
            public Builder subformat(List<String> value) { this.subformat = value == null ? List.of() : value; return this; }
            public Builder genre(List<String> value) { this.genre = value == null ? List.of() : value; return this; }
            public Builder theme(List<String> value) { this.theme = value == null ? List.of() : value; return this; }
            public Builder author(List<String> value) { this.author = value == null ? List.of() : value; return this; }
            public Builder artist(List<String> value) { this.artist = value == null ? List.of() : value; return this; }
            public Builder minChapters(Integer value) { this.minChapters = value; return this; }
            public Builder sort(String value) { this.sort = value; return this; }
            public Builder sortOrder(String value) { this.sortOrder = value; return this; }
            public Builder page(Integer value) { this.page = value; return this; }
            public Builder offset(Integer value) { this.offset = value; return this; }
            public Builder limit(int value) { this.limit = value; return this; }

            public ListOptions build() {
                return new ListOptions(q, type, status, format, subformat, genre, theme, author, artist,
                        minChapters, sort, sortOrder, page, offset, limit);
            }
        }
    }

    /** Normalized upstream query plus the echoed public filters. */
    public record NormalizedList(Map<String, String> params, Filters filters, int offset, int limit) {
    }

    public static NormalizedList normalizeListOptions(ListOptions opts) {
        int limit = clamp(opts.limit(), DEFAULT_LIMIT, 1, MAX_LIMIT);
        int offset = 0;
        if (opts.offset() != null) {
            offset = clamp(opts.offset(), 0, 0, 1_000_000);
        } else if (opts.page() != null) {
            int page = clamp(opts.page(), 1, 1, 10_000);
            offset = (page - 1) * limit;
        }

        String type = singleOption(opts.type(), TYPE_ALIASES, "type");
        String status = singleOption(opts.status(), STATUS_ALIASES, "status");
        String format = singleOption(opts.format(), FORMAT_ALIASES, "format");
        List<String> genres = slugList(opts.genre(), GENRE_ALIASES);
        List<String> themes = slugList(opts.theme(), THEME_ALIASES);
        List<String> subformats = slugList(opts.subformat(), SUBFORMAT_ALIASES);
        List<String> authors = slugList(opts.author(), null);
        List<String> artists = slugList(opts.artist(), null);

        Integer minChapters = null;
        if (opts.minChapters() != null) {
            int value = clamp(opts.minChapters(), 0, 1, 100_000);
            if (opts.minChapters() > 0) {
                minChapters = value;
            }
        }

        SortMapping resolved = resolveSort(opts.sort(), opts.sortOrder());
        String q = opts.q() == null ? "" : opts.q().trim();

        Map<String, String> params = new TreeMap<>();
        if (!q.isEmpty()) {
            params.put("q", q);
        }
        setIf(params, "type", type);
        setIf(params, "status", status);
        setIf(params, "format", format);
        setIf(params, "genre", String.join(",", genres));
        setIf(params, "theme", String.join(",", themes));
        setIf(params, "subformat", String.join(",", subformats));
        setIf(params, "author", String.join(",", authors));
        setIf(params, "artist", String.join(",", artists));
        if (minChapters != null) {
            params.put("min_chapters", Integer.toString(minChapters));
        }
        params.put("sort", resolved.sort());
        params.put("sort_order", resolved.order());
        params.put("offset", Integer.toString(offset));
        params.put("limit", Integer.toString(limit));

        Filters filters = new Filters(
                emptyToNull(q), emptyToNull(type), emptyToNull(status), emptyToNull(format),
                nullIfEmpty(subformats), minChapters, nullIfEmpty(genres), nullIfEmpty(themes),
                nullIfEmpty(authors), nullIfEmpty(artists),
                resolved.sort(), resolved.order(), resolved.label());
        return new NormalizedList(params, filters, offset, limit);
    }

    public static String listCacheKey(ListOptions opts) {
        NormalizedList normalized = normalizeListOptions(opts);
        return encodeQuery(normalized.params());
    }

    /** Mirrors Go's url.Values.Encode: sorted keys, QueryEscape values. */
    public static String encodeQuery(Map<String, String> params) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> entry : new TreeMap<>(params).entrySet()) {
            if (out.length() > 0) {
                out.append('&');
            }
            out.append(queryEscape(entry.getKey())).append('=').append(queryEscape(entry.getValue()));
        }
        return out.toString();
    }

    static String queryEscape(String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        StringBuilder out = new StringBuilder(bytes.length);
        for (byte raw : bytes) {
            int b = raw & 0xff;
            char c = (char) b;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.' || c == '~') {
                out.append(c);
            } else if (c == ' ') {
                out.append('+');
            } else {
                out.append('%').append(Character.toUpperCase(Character.forDigit(b >> 4, 16)))
                        .append(Character.toUpperCase(Character.forDigit(b & 0xf, 16)));
            }
        }
        return out.toString();
    }

    private static String singleOption(String value, Map<String, String> aliases, String label) {
        String token = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (token.isEmpty() || token.equals("all") || token.equals("semua")) {
            return "";
        }
        String mapped = aliases.get(toSlugToken(token));
        if (mapped == null) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY,
                    label + " must be one of the supported values");
        }
        return mapped;
    }

    private static List<String> slugList(List<String> input, Map<String, String> aliases) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        if (input == null) {
            return out;
        }
        for (String value : input) {
            if (value == null) {
                continue;
            }
            for (String part : value.split(",", -1)) {
                String token = toSlugToken(part);
                if (token.isEmpty()) {
                    continue;
                }
                if (aliases != null) {
                    String mapped = aliases.get(token);
                    if (mapped != null) {
                        token = mapped;
                    }
                }
                if (!SLUG.matcher(token).matches()) {
                    throw new UpstreamException(UpstreamError.INVALID_QUERY, "invalid filter slug");
                }
                if (seen.add(token)) {
                    out.add(token);
                }
            }
        }
        return out;
    }

    private static SortMapping resolveSort(String sortInput, String orderInput) {
        String key = "latest";
        if (sortInput != null && !sortInput.trim().isEmpty()) {
            key = toSlugToken(sortInput);
        }
        SortMapping entry = SORT_MAP.get(key);
        if (entry == null) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY, "unsupported sort mode");
        }
        String order = entry.order();
        if (orderInput != null && !orderInput.trim().isEmpty()) {
            String candidate = orderInput.trim().toLowerCase(Locale.ROOT);
            if (!candidate.equals("asc") && !candidate.equals("desc")) {
                throw new UpstreamException(UpstreamError.INVALID_QUERY, "sort order must be asc or desc");
            }
            order = candidate;
        }
        return new SortMapping(entry.sort(), order, entry.label());
    }

    public static String canonicalPopularPeriod(String raw) {
        String key = "daily";
        if (raw != null && !raw.trim().isEmpty()) {
            key = toSlugToken(raw);
        }
        String period = POPULAR_PERIODS.get(key);
        if (period == null) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY,
                    "popular period must be daily, weekly, or all_time");
        }
        return period;
    }

    public static String canonicalTaxonomyType(String raw) {
        String type = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (type.isEmpty()) {
            type = "genre";
        }
        if (!TAXONOMY_TYPES.contains(type)) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY, "unsupported taxonomy type");
        }
        return type;
    }

    public static String canonicalRecommendationSlug(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "home";
        }
        String token = toSlugToken(raw);
        if (!SLUG.matcher(token).matches()) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY, "invalid recommendation slug");
        }
        return token;
    }

    public static String validateCursor(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return "";
        }
        if (!CURSOR.matcher(value).matches()) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY, "malformed cursor");
        }
        return value;
    }

    public static String extractId(String input, String kind) {
        String raw = input == null ? "" : input.trim();
        if (raw.isEmpty()) {
            throw new UpstreamException(UpstreamError.INVALID_ID, "missing " + kind + " ID or URL");
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        if (UUID_PATTERN.matcher(lower).matches()) {
            return lower;
        }
        if (!raw.startsWith("https://")) {
            throw new UpstreamException(UpstreamError.INVALID_ID, kind + " ID must be a UUID");
        }
        URI parsed;
        try {
            parsed = URI.create(raw);
        } catch (IllegalArgumentException ex) {
            throw new UpstreamException(UpstreamError.INVALID_ID, "malformed URL");
        }
        if (!"https".equalsIgnoreCase(parsed.getScheme()) || parsed.getRawQuery() != null
                || parsed.getRawFragment() != null || parsed.getHost() == null) {
            throw new UpstreamException(UpstreamError.INVALID_ID,
                    "only HTTPS URLs without query or fragment are accepted");
        }
        if (!allowedSiteHost(parsed.getHost())) {
            throw new UpstreamException(UpstreamError.INVALID_ID, "host is not a supported site host");
        }
        String marker = "chapter".equals(kind) ? "chapter" : "series";
        String path = parsed.getPath() == null ? "" : parsed.getPath().replaceAll("^/+|/+$", "");
        String[] segments = path.isEmpty() ? new String[0] : path.split("/");
        String candidate = "";
        for (int i = 0; i < segments.length; i++) {
            if (segments[i].equalsIgnoreCase(marker) && i + 1 < segments.length) {
                candidate = segments[i + 1];
                break;
            }
        }
        if (candidate.isEmpty() && segments.length > 0) {
            candidate = segments[segments.length - 1];
        }
        if (!UUID_PATTERN.matcher(candidate.toLowerCase(Locale.ROOT)).matches()) {
            throw new UpstreamException(UpstreamError.INVALID_ID, "URL does not contain a valid " + kind + " ID");
        }
        return candidate.toLowerCase(Locale.ROOT);
    }

    public static boolean isValidUuid(String value) {
        return value != null && UUID_PATTERN.matcher(value.toLowerCase(Locale.ROOT)).matches();
    }

    public static String normalizeUuid(String value) {
        return UUID.fromString(value.trim()).toString();
    }

    private static boolean allowedSiteHost(String host) {
        if (host == null) {
            return false;
        }
        String normalized = host.toLowerCase(Locale.ROOT);
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.equals("s2.shinigami.mx")
                || normalized.equals("s1.shinigami.mx")
                || normalized.equals("shinigami.mx")
                || normalized.equals("www.shinigami.mx");
    }

    public static String toSlugToken(String value) {
        if (value == null) {
            return "";
        }
        String lower = value.trim().toLowerCase(Locale.ROOT).replace("'", "").replace("\u2019", "");
        StringBuilder out = new StringBuilder();
        boolean lastDash = false;
        for (int i = 0; i < lower.length(); ) {
            int cp = lower.codePointAt(i);
            i += Character.charCount(cp);
            if ((cp >= 'a' && cp <= 'z') || (cp >= '0' && cp <= '9') || cp == '_') {
                out.appendCodePoint(cp);
                lastDash = false;
            } else if (cp == '-') {
                out.append('-');
                lastDash = false;
            } else if (!lastDash && out.length() > 0) {
                out.append('-');
                lastDash = true;
            }
        }
        int start = 0;
        int end = out.length();
        while (start < end && out.charAt(start) == '-') {
            start++;
        }
        while (end > start && out.charAt(end - 1) == '-') {
            end--;
        }
        return out.substring(start, end);
    }

    public static int clamp(int value, int fallback, int min, int max) {
        if (value == 0) {
            return fallback;
        }
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    private static void setIf(Map<String, String> values, String key, String value) {
        if (value != null && !value.isEmpty()) {
            values.put(key, value);
        }
    }

    public static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    public static <T> List<T> nullIfEmpty(List<T> value) {
        return value == null || value.isEmpty() ? null : value;
    }

    public static List<String> splitValues(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return new ArrayList<>(values);
    }

    public static Map<String, List<String>> emptyMultimap() {
        return new LinkedHashMap<>();
    }
}
