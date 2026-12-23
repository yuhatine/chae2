package cv.yuhatine.chae.infrastructure.upstream;

import cv.yuhatine.chae.config.ChaeProperties;
import cv.yuhatine.chae.domain.ChapterDetail;
import cv.yuhatine.chae.domain.ChapterLink;
import cv.yuhatine.chae.domain.ChapterList;
import cv.yuhatine.chae.domain.ChapterSummary;
import cv.yuhatine.chae.domain.CursorPagination;
import cv.yuhatine.chae.domain.FilterOptions;
import cv.yuhatine.chae.domain.Filters;
import cv.yuhatine.chae.domain.Home;
import cv.yuhatine.chae.domain.Pagination;
import cv.yuhatine.chae.domain.PopularList;
import cv.yuhatine.chae.domain.Recommendation;
import cv.yuhatine.chae.domain.RecommendationList;
import cv.yuhatine.chae.domain.ReviewEntry;
import cv.yuhatine.chae.domain.Reviews;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.domain.SeriesList;
import cv.yuhatine.chae.domain.SimilarSeries;
import cv.yuhatine.chae.domain.SortOption;
import cv.yuhatine.chae.domain.TaxonomyEntry;
import cv.yuhatine.chae.domain.TaxonomyList;
import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Typed upstream client. It never exposes raw provider payloads or CDN URLs.
 * All requests are host-allowlisted, HTTPS-only (loopback HTTP for tests),
 * bounded, retried, and protected by a circuit breaker.
 */
public class ShinigamiClient {

    private final ObjectMapper mapper;
    private final ProxyPool pool;
    private final Normalizer normalizer;
    private final CircuitBreaker breaker;
    private final Semaphore concurrency;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final String apiBase;
    private final String apiOrigin;
    private final String userAgent;
    private final Duration timeout;
    private final long maxBody;
    private final int attempts;
    private final List<String> hosts;

    public ShinigamiClient(ObjectMapper mapper, ChaeProperties properties, ProxyPool pool,
            cv.yuhatine.chae.infrastructure.images.ImageService images) {
        this.mapper = mapper;
        this.pool = pool;
        this.normalizer = new Normalizer(properties.getUpstream().getSiteUrl(), images);
        this.breaker = new CircuitBreaker(properties.getUpstream().getCircuitFailureThreshold(),
                properties.getUpstream().getCircuitCooldown());
        this.concurrency = new Semaphore(Math.max(1, properties.getLimits().getUpstreamConcurrency()));
        this.apiBase = Normalizer.stripTrailingSlash(properties.getUpstream().getApiBase());
        this.apiOrigin = Normalizer.stripTrailingSlash(properties.getUpstream().getSiteUrl());
        this.userAgent = properties.getUpstream().getUserAgent();
        this.timeout = properties.getUpstream().getTimeout();
        this.maxBody = properties.getUpstream().getMaxBodyBytes();
        this.attempts = Math.max(1, properties.getUpstream().getAttempts());
        this.hosts = properties.apiAllowedHostList();

        URI base = parse(apiBase);
        if (base == null || base.getHost() == null) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "API base must be an absolute URL");
        }
        if (!"https".equalsIgnoreCase(base.getScheme()) && !("http".equalsIgnoreCase(base.getScheme()) && loopback(base.getHost()))) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "API base must use HTTPS");
        }
        if (hosts.isEmpty()) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "no allowed upstream hosts configured");
        }
    }

    private static URI parse(String value) {
        try {
            return URI.create(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static boolean loopback(String host) {
        String value = host == null ? "" : host.toLowerCase();
        return value.equals("localhost") || value.equals("127.0.0.1") || value.equals("::1");
    }

    public boolean ready() {
        return breaker.ready();
    }

    private record Metadata(Integer retcode, JsonNode data, boolean hasNext, String nextCursor) {
    }

    private Metadata request(String endpoint, Map<String, String> params) {
        try {
            concurrency.acquire();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new UpstreamException(UpstreamError.UPSTREAM, "request interrupted");
        }
        try {
            if (!breaker.allow()) {
                throw new UpstreamException(UpstreamError.CIRCUIT_OPEN, null);
            }
            try {
                Metadata metadata = requestOnce(endpoint, params);
                breaker.success();
                return metadata;
            } catch (UpstreamException ex) {
                if (ex.kind() == UpstreamError.INVALID_ID || ex.kind() == UpstreamError.NOT_FOUND) {
                    breaker.success();
                } else if (ex.kind() == UpstreamError.UPSTREAM || ex.kind() == UpstreamError.SCHEMA) {
                    breaker.failure();
                }
                throw ex;
            }
        } finally {
            concurrency.release();
        }
    }

    private Metadata requestOnce(String endpoint, Map<String, String> params) {
        String fullUrl = apiBase + endpoint;
        if (params != null && !params.isEmpty()) {
            fullUrl += "?" + UpstreamParams.encodeQuery(params);
        }
        URI parsed = parse(fullUrl);
        if (parsed == null || parsed.getHost() == null) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "constructed URL is invalid");
        }
        if (!"https".equalsIgnoreCase(parsed.getScheme())
                && !("http".equalsIgnoreCase(parsed.getScheme()) && loopback(parsed.getHost()))) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "constructed URL must use HTTPS");
        }
        if (!hostAllowed(parsed.getHost())) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "constructed URL host is not allowlisted");
        }

        Request.Builder builder = new Request.Builder().url(fullUrl).get()
                .header("Accept", "application/json");
        if (!apiOrigin.isEmpty()) {
            builder.header("Origin", apiOrigin).header("Referer", apiOrigin + "/");
        }
        if (userAgent != null && !userAgent.isEmpty()) {
            builder.header("User-Agent", userAgent);
        }

        byte[] body;
        try (Response response = pool.execute(builder.build(), attempts, timeout)) {
            int status = response.code();
            if (status == 404) {
                throw new UpstreamException(UpstreamError.NOT_FOUND, null);
            }
            if (status < 200 || status >= 300) {
                throw new UpstreamException(UpstreamError.UPSTREAM, "upstream returned status " + status);
            }
            body = readBounded(response.body(), maxBody);
        } catch (IOException ex) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "transport failure");
        }

        JsonNode payload;
        try {
            payload = mapper.readTree(body);
        } catch (RuntimeException ex) {
            throw new UpstreamException(UpstreamError.SCHEMA, "response is not valid JSON");
        }
        if (payload == null || !payload.isObject()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "response is not a JSON object");
        }
        JsonNode retcodeNode = payload.get("retcode");
        if (retcodeNode == null || retcodeNode.isNull()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "response is missing retcode");
        }
        if (!retcodeNode.isNumber()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "response is not valid JSON");
        }
        int retcode = retcodeNode.intValue();
        if (retcode != 0) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "retcode " + retcode);
        }
        JsonNode data = payload.get("data");
        if (data != null && data.isNull()) {
            data = null;
        }
        boolean hasNext = false;
        String nextCursor = "";
        JsonNode meta = payload.get("meta");
        if (meta != null && meta.isObject()) {
            JsonNode hasNextNode = meta.get("has_next");
            if (hasNextNode != null && !hasNextNode.isNull()) {
                hasNext = hasNextNode.booleanValue(false);
            }
            nextCursor = metaCursor(meta.get("next_cursor"));
        }
        return new Metadata(retcode, data, hasNext, nextCursor);
    }

    private static String metaCursor(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isNumber()) {
            return JsonValues.numberLabel(node.decimalValue());
        }
        return "";
    }

    private boolean hostAllowed(String host) {
        if (host == null) {
            return false;
        }
        String normalized = host.toLowerCase();
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        for (String allowed : hosts) {
            if (normalized.equals(allowed.trim().toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private static byte[] readBounded(ResponseBody body, long maxBytes) throws IOException {
        if (body == null) {
            return new byte[0];
        }
        try (var stream = body.byteStream()) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = stream.read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) {
                    throw new UpstreamException(UpstreamError.UPSTREAM,
                            "upstream response exceeds " + maxBytes + " bytes");
                }
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    // ---------------------------------------------------------------- catalog

    public Home home(int limit) {
        int resolved = UpstreamParams.clamp(limit, 10, 1, 30);
        List<Supplier<List<Series>>> tasks = List.of(
                () -> recListItems("home-hero"),
                () -> recListItems("home"),
                () -> popular("daily", "", resolved).items(),
                () -> listSeries(UpstreamParams.ListOptions.builder()
                        .type("project").limit(resolved).sort("latest").build()).items(),
                () -> listSeries(UpstreamParams.ListOptions.builder()
                        .sort("latest").limit(resolved).build()).items());
        List<List<Series>> results = runBounded(tasks, 3);
        return new Home(
                nonNull(results.get(0)),
                nonNull(results.get(1)),
                nonNull(results.get(2)),
                nonNull(results.get(3)),
                nonNull(results.get(4)));
    }

    private List<Series> recListItems(String slug) {
        return recommendations(slug).items();
    }

    private <T> List<T> runBounded(List<Supplier<T>> tasks, int maxConcurrency) {
        Semaphore semaphore = new Semaphore(maxConcurrency);
        List<CompletableFuture<T>> futures = new ArrayList<>();
        for (Supplier<T> task : tasks) {
            futures.add(CompletableFuture.supplyAsync(() -> {
                try {
                    semaphore.acquire();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new UpstreamException(UpstreamError.UPSTREAM, "request interrupted");
                }
                try {
                    return task.get();
                } finally {
                    semaphore.release();
                }
            }, executor));
        }
        List<T> results = new ArrayList<>();
        RuntimeException first = null;
        for (CompletableFuture<T> future : futures) {
            try {
                results.add(future.join());
            } catch (CompletionException ex) {
                results.add(null);
                if (first == null) {
                    Throwable cause = ex.getCause();
                    first = cause instanceof RuntimeException runtime
                            ? runtime
                            : new UpstreamException(UpstreamError.UPSTREAM, "parallel request failed");
                }
            }
        }
        if (first != null) {
            throw first;
        }
        return results;
    }

    public SeriesList listSeries(UpstreamParams.ListOptions options) {
        UpstreamParams.NormalizedList normalized = UpstreamParams.normalizeListOptions(options);
        Metadata payload = request("/manga/list", normalized.params());
        List<Series> items = decodeSeriesList(payload.data());
        Filters filters = normalized.filters();
        return new SeriesList(filters, new Pagination(
                normalized.offset() / normalized.limit() + 1,
                normalized.offset(),
                normalized.limit(),
                items.size(),
                payload.hasNext()), items);
    }

    public PopularList popular(String period, String cursor, int limit) {
        String resolvedPeriod = UpstreamParams.canonicalPopularPeriod(period);
        String resolvedCursor = UpstreamParams.validateCursor(cursor);
        int resolvedLimit = UpstreamParams.clamp(limit, UpstreamParams.DEFAULT_LIMIT, 1, UpstreamParams.MAX_LIMIT);
        int startOffset = 0;
        if (!resolvedCursor.isEmpty()) {
            try {
                int parsed = Integer.parseInt(resolvedCursor);
                if (parsed > 0) {
                    startOffset = parsed;
                }
            } catch (NumberFormatException ignored) {
                startOffset = 0;
            }
        }
        Map<String, String> params = new java.util.TreeMap<>();
        params.put("filter", resolvedPeriod);
        params.put("limit", Integer.toString(resolvedLimit));
        if (!resolvedCursor.isEmpty()) {
            params.put("cursor", resolvedCursor);
        }
        Metadata payload = request("/manga/top", params);
        List<Series> items = new ArrayList<>(decodeSeriesList(payload.data()));
        for (int i = 0; i < items.size(); i++) {
            Series item = items.get(i);
            items.set(i, withPosition(item, startOffset + i + 1));
        }
        return new PopularList(resolvedPeriod,
                new CursorPagination(resolvedLimit, items.size(), payload.hasNext(),
                        emptyToNull(payload.nextCursor())),
                items);
    }

    private static Series withPosition(Series item, int position) {
        return new Series(item.id(), item.title(), item.alternativeTitle(), item.url(), item.format(),
                item.type(), item.country(), item.status(), item.releaseYear(), item.rating(),
                item.weightedScore(), item.ratingCount(), item.views(), item.bookmarks(),
                item.totalChapters(), item.latestChapter(), item.cover(), item.coverPortrait(),
                item.badge(), item.description(), item.genres(), item.themes(), item.subformats(),
                item.authors(), item.artists(), item.updatedAt(), position);
    }

    public List<RecommendationList> recommendationLists() {
        Metadata payload = request("/manga/recommendation/lists", Map.of());
        List<RecommendationList> out = new ArrayList<>();
        for (JsonNode row : decodeList(payload.data())) {
            if (!row.isObject()) {
                continue;
            }
            String slug = JsonValues.text(row, "slug");
            String name = JsonValues.text(row, "name");
            if (slug.isEmpty() && name.isEmpty()) {
                continue;
            }
            out.add(new RecommendationList(slug, name,
                    emptyToNull(JsonValues.text(row, "description")),
                    JsonValues.intValue(row.get("item_count")) == null ? 0 : JsonValues.intValue(row.get("item_count"))));
        }
        return out;
    }

    public Recommendation recommendations(String slug) {
        String safeSlug = UpstreamParams.canonicalRecommendationSlug(slug);
        Metadata payload = request("/manga/recommendation/lists/" + safeSlug, Map.of());
        JsonNode data = payload.data();
        if (data == null) {
            return new Recommendation(new RecommendationList(safeSlug, safeSlug, null, 0), List.of());
        }
        if (!data.isObject()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "data is not an object");
        }
        JsonNode listNode = data.get("list");
        String listSlug = JsonValues.text(listNode, "slug");
        String listName = JsonValues.text(listNode, "name");
        String listDescription = JsonValues.text(listNode, "description");
        List<Series> items = new ArrayList<>();
        JsonNode mangas = data.get("mangas");
        if (mangas != null && mangas.isArray()) {
            for (JsonNode raw : mangas) {
                Series series = normalizer.series(raw);
                if (series != null) {
                    items.add(series);
                }
            }
        }
        if (listSlug.isEmpty()) {
            listSlug = safeSlug;
        }
        if (listName.isEmpty()) {
            listName = safeSlug;
        }
        return new Recommendation(new RecommendationList(listSlug, listName,
                emptyToNull(listDescription), items.size()), items);
    }

    public TaxonomyList taxonomies(String type, int limit, int offset) {
        String resolvedType = UpstreamParams.canonicalTaxonomyType(type);
        int resolvedLimit = UpstreamParams.clamp(limit, UpstreamParams.DEFAULT_TAX_LIMIT, 1, UpstreamParams.MAX_TAX_LIMIT);
        int resolvedOffset = UpstreamParams.clamp(offset, 0, 0, 100_000);
        Map<String, String> params = new java.util.TreeMap<>();
        params.put("type", resolvedType);
        params.put("limit", Integer.toString(resolvedLimit));
        params.put("offset", Integer.toString(resolvedOffset));
        Metadata payload = request("/taxonomy/list", params);
        List<TaxonomyEntry> out = new ArrayList<>();
        for (JsonNode row : decodeList(payload.data())) {
            if (!row.isObject()) {
                continue;
            }
            String name = JsonValues.text(row, "name");
            String slug = JsonValues.text(row, "slug");
            if (name.isEmpty() && slug.isEmpty()) {
                continue;
            }
            if (slug.isEmpty()) {
                slug = UpstreamParams.toSlugToken(name);
            }
            Long id = null;
            JsonNode rawId = row.get("taxonomy_id");
            if (rawId != null && rawId.isNumber()) {
                id = rawId.longValue();
            }
            out.add(new TaxonomyEntry(id, name, slug));
        }
        return new TaxonomyList(resolvedType, out.size(), payload.hasNext(), out);
    }

    public FilterOptions filterOptions() {
        record Task(String type, int limit) {
        }
        List<Task> tasks = List.of(
                new Task("genre", 100), new Task("theme", 100),
                new Task("format", 50), new Task("subformat", 50));
        List<Supplier<List<TaxonomyEntry>>> suppliers = new ArrayList<>();
        for (Task task : tasks) {
            suppliers.add(() -> taxonomies(task.type(), task.limit(), 0).items());
        }
        List<List<TaxonomyEntry>> results = runBounded(suppliers, 3);
        return new FilterOptions(
                List.of("project", "mirror"),
                List.of("ongoing", "completed", "hiatus"),
                List.of("manhwa", "manga", "manhua"),
                List.of(10, 50, 100, 200),
                List.of(
                        new SortOption("new_manga", "New series"),
                        new SortOption("latest", "Latest update"),
                        new SortOption("popularity", "Most popular"),
                        new SortOption("rating", "Top rated"),
                        new SortOption("title", "A-Z")),
                List.of("daily", "weekly", "all_time"),
                nonNull(results.get(0)),
                nonNull(results.get(1)),
                nonNull(results.get(2)),
                nonNull(results.get(3)));
    }

    // ----------------------------------------------------------------- series

    public Series detail(String idOrUrl) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        Metadata payload = request("/manga/detail/" + id, Map.of());
        JsonNode data = payload.data();
        if (data == null) {
            throw new UpstreamException(UpstreamError.NOT_FOUND, null);
        }
        if (!data.isObject()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "detail data is not an object");
        }
        Series series = normalizer.series(data);
        if (series == null || series.id().isEmpty()) {
            throw new UpstreamException(UpstreamError.NOT_FOUND, null);
        }
        return series;
    }

    public SimilarSeries similar(String idOrUrl) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        Metadata payload = request("/manga/" + id + "/similar", Map.of());
        JsonNode data = payload.data();
        List<Series> out = new ArrayList<>();
        if (data != null) {
            if (!data.isObject()) {
                throw new UpstreamException(UpstreamError.SCHEMA, "data is not an object");
            }
            JsonNode mangas = data.get("mangas");
            if (mangas != null && mangas.isArray()) {
                for (JsonNode raw : mangas) {
                    Series series = normalizer.series(raw);
                    if (series != null) {
                        out.add(series);
                    }
                }
            }
        }
        return new SimilarSeries(id, out.size(), out);
    }

    public Reviews reviews(String idOrUrl, String cursor, int limit) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        String resolvedCursor = UpstreamParams.validateCursor(cursor);
        int resolvedLimit = UpstreamParams.clamp(limit, 10, 1, UpstreamParams.MAX_LIMIT);
        Map<String, String> params = new java.util.TreeMap<>();
        params.put("limit", Integer.toString(resolvedLimit));
        if (!resolvedCursor.isEmpty()) {
            params.put("cursor", resolvedCursor);
        }
        Metadata payload = request("/manga/" + id + "/reviews", params);
        List<ReviewEntry> items = new ArrayList<>();
        for (JsonNode raw : decodeList(payload.data())) {
            ReviewEntry review = normalizer.review(raw);
            if (review != null) {
                items.add(review);
            }
        }
        return new Reviews(id, new CursorPagination(resolvedLimit, items.size(),
                payload.hasNext(), emptyToNull(payload.nextCursor())), items);
    }

    // --------------------------------------------------------------- chapters

    public ChapterList chapters(String idOrUrl, String cursor, int limit, String sortOrder, boolean all) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        String resolvedCursor = UpstreamParams.validateCursor(cursor);
        String order = sortOrder != null && sortOrder.trim().equalsIgnoreCase("asc") ? "asc" : "desc";
        int resolvedLimit = UpstreamParams.clamp(limit, UpstreamParams.DEFAULT_LIMIT, 1, UpstreamParams.MAX_LIMIT);
        if (all) {
            resolvedLimit = UpstreamParams.clamp(limit, 100, 1, UpstreamParams.MAX_LIMIT);
        }

        List<ChapterSummary> items = new ArrayList<>();
        String nextCursor = "";
        boolean hasNext = false;
        int pages = 0;
        while (true) {
            Map<String, String> params = new java.util.TreeMap<>();
            params.put("limit", Integer.toString(resolvedLimit));
            params.put("sort_order", order);
            if (!resolvedCursor.isEmpty()) {
                params.put("cursor", resolvedCursor);
            }
            Metadata payload = request("/chapter/" + id + "/list", params);
            for (JsonNode raw : decodeList(payload.data())) {
                ChapterSummary summary = normalizer.chapterSummary(raw);
                if (summary != null) {
                    items.add(summary);
                }
            }
            pages++;
            hasNext = payload.hasNext();
            nextCursor = payload.nextCursor();
            if (!all || !hasNext || nextCursor.isEmpty() || nextCursor.equals(resolvedCursor)
                    || pages >= UpstreamParams.MAX_PAGES) {
                break;
            }
            resolvedCursor = nextCursor;
        }
        return new ChapterList(id, order, items.size(), hasNext,
                emptyToNull(nextCursor), all && hasNext, items);
    }

    public ChapterDetail chapter(String idOrUrl) {
        String id = UpstreamParams.extractId(idOrUrl, "chapter");
        Metadata payload = request("/chapter/detail/" + id, Map.of());
        JsonNode data = payload.data();
        if (data == null) {
            throw new UpstreamException(UpstreamError.NOT_FOUND, null);
        }
        if (!data.isObject()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "chapter detail data is not an object");
        }
        return normalizer.chapter(data);
    }

    // ----------------------------------------------------------------- helpers

    private List<Series> decodeSeriesList(JsonNode data) {
        List<Series> out = new ArrayList<>();
        for (JsonNode raw : decodeList(data)) {
            Series series = normalizer.series(raw);
            if (series != null) {
                out.add(series);
            }
        }
        return out;
    }

    private static List<JsonNode> decodeList(JsonNode data) {
        if (data == null || data.isNull()) {
            return List.of();
        }
        if (!data.isArray()) {
            throw new UpstreamException(UpstreamError.SCHEMA, "data is not a list");
        }
        List<JsonNode> out = new ArrayList<>();
        for (JsonNode item : data) {
            out.add(item);
        }
        return out;
    }

    private static <T> List<T> nonNull(List<T> value) {
        return value == null ? List.of() : value;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    public Normalizer normalizer() {
        return normalizer;
    }

    public CircuitBreaker breaker() {
        return breaker;
    }

    public String userAgent() {
        return userAgent;
    }

    public String siteUrl() {
        return apiOrigin;
    }

    public byte[] encode(Object value) {
        return mapper.writeValueAsBytes(value);
    }

    public String encodeString(Object value) {
        return new String(encode(value), StandardCharsets.UTF_8);
    }

    public ChapterLink chapterLink(String id, Object number) {
        return id == null || id.isEmpty() ? null : new ChapterLink(id, number, apiOrigin + "/chapter/" + id, null);
    }
}
