package cv.yuhatine.chae.upstream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import cv.yuhatine.chae.config.ChaeProperties;
import cv.yuhatine.chae.domain.ChapterDetail;
import cv.yuhatine.chae.domain.ChapterList;
import cv.yuhatine.chae.domain.FilterOptions;
import cv.yuhatine.chae.domain.Home;
import cv.yuhatine.chae.domain.PopularList;
import cv.yuhatine.chae.domain.Recommendation;
import cv.yuhatine.chae.domain.Reviews;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.domain.SeriesList;
import cv.yuhatine.chae.domain.TaxonomyList;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;
import cv.yuhatine.chae.infrastructure.images.ImageService;
import cv.yuhatine.chae.infrastructure.proxy.ProxyLoader;
import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import cv.yuhatine.chae.infrastructure.upstream.ShinigamiClient;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamError;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class ShinigamiClientTest {

    private static final String SERIES_ID = "11111111-1111-1111-1111-111111111111";
    private static final String CHAPTER_ID = "33333333-3333-3333-3333-333333333333";
    private static final String MISSING_ID = "99999999-9999-9999-9999-999999999999";

    private HttpServer server;
    private ShinigamiClient client;
    private final List<String> requestedUris = new CopyOnWriteArrayList<>();
    private final AtomicBooleanHolder chapterPages = new AtomicBooleanHolder();

    private static final class AtomicBooleanHolder {
        final AtomicInteger calls = new AtomicInteger();
    }

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            requestedUris.add(path + (query == null ? "" : "?" + query));
            String response = route(path);
            int status = response == null ? 404 : 200;
            byte[] bytes = (response == null ? "{\"retcode\":404,\"message\":\"missing\"}" : response)
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();

        ChaeProperties properties = new ChaeProperties();
        properties.getUpstream().setApiBase("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
        properties.getUpstream().setSiteUrl("https://s1.shinigami.mx");
        properties.getUpstream().setApiAllowedHosts("127.0.0.1");
        properties.getUpstream().setCdnAllowedHosts("cdn.shinigami.gg");
        properties.getUpstream().setTimeout(java.time.Duration.ofSeconds(5));
        properties.getUpstream().setAttempts(1);
        properties.getProxy().setDirect(true);

        ProxyPool pool = new ProxyPool(List.of(), new ProxyPool.Config(
                java.time.Duration.ofSeconds(5), 8, java.time.Duration.ofSeconds(30), true,
                java.time.Duration.ofMillis(50), false));
        byte[] key = new byte[32];
        for (int i = 0; i < key.length; i++) {
            key[i] = (byte) (i + 3);
        }
        ImageRegistry registry = new ImageRegistry(key, List.of(), 1000,
                java.time.Duration.ofHours(1));
        ImageService images = new ImageService(registry, List.of("cdn.shinigami.gg"));
        client = new ShinigamiClient(new ObjectMapper(), properties, pool, images);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private String route(String path) {
        if (path.startsWith("/v1/manga/recommendation/lists/")) {
            String slug = path.substring("/v1/manga/recommendation/lists/".length());
            return "{\"retcode\":0,\"data\":{\"list\":{\"slug\":\"" + slug
                    + "\",\"name\":\"Home\"},\"mangas\":[{\"manga_id\":\"" + SERIES_ID
                    + "\",\"title\":\"Recommended\"}]}}";
        }
        return switch (path) {
            case "/v1/manga/list" -> "{\"retcode\":0,\"meta\":{\"has_next\":true},\"data\":[{\"manga_id\":\"" + SERIES_ID
                    + "\",\"title\":\"Example\",\"status\":1,\"country_id\":\"KR\",\"taxonomy\":{\"Format\":[{\"name\":\"Manhwa\",\"slug\":\"manhwa\"}],\"Type\":[{\"name\":\"Project\",\"slug\":\"project\"}]},\"cover_image_url\":\"https://cdn.shinigami.gg/thumbnail/cover/a.jpg\"}]}";
            case "/v1/manga/top" -> "{\"retcode\":0,\"meta\":{\"has_next\":true,\"next_cursor\":7},\"data\":[{\"manga_id\":\""
                    + SERIES_ID + "\",\"title\":\"Popular\",\"cover_image_url\":\"https://cdn.shinigami.gg/thumbnail/cover/a.jpg\"}]}";
            case "/v1/manga/recommendation/lists" ->
                    "{\"retcode\":0,\"data\":[{\"slug\":\"home\",\"name\":\"Home\",\"item_count\":1},{\"slug\":\"\",\"name\":\"\"}]}";
            case "/v1/manga/recommendation/lists/home" ->
                    "{\"retcode\":0,\"data\":{\"list\":{\"slug\":\"home\",\"name\":\"Home\"},\"mangas\":[{\"manga_id\":\""
                            + SERIES_ID + "\",\"title\":\"Recommended\"}]}}";
            case "/v1/taxonomy/list" ->
                    "{\"retcode\":0,\"data\":[{\"taxonomy_id\":1,\"name\":\"Action\",\"slug\":\"action\"}]}";
            case "/v1/manga/detail/" + SERIES_ID ->
                    "{\"retcode\":0,\"data\":{\"manga_id\":\"" + SERIES_ID
                            + "\",\"title\":\"Detail\",\"status\":2,\"cover_image_url\":\"https://cdn.shinigami.gg/thumbnail/cover/a.jpg\",\"taxonomy\":{\"Genre\":[{\"name\":\"Action\",\"slug\":\"action\"}]}}}";
            case "/v1/manga/detail/" + MISSING_ID ->
                    "{\"retcode\":5,\"message\":\"secret upstream detail\"}";
            case "/v1/manga/" + SERIES_ID + "/similar" -> "{\"retcode\":0,\"data\":{\"mangas\":[{\"manga_id\":\""
                    + SERIES_ID + "\",\"title\":\"Similar\"}]}}";
            case "/v1/manga/" + SERIES_ID + "/reviews" ->
                    "{\"retcode\":0,\"data\":[{\"review_id\":\"r1\",\"manga_id\":\"" + SERIES_ID
                            + "\",\"score\":8,\"review_text\":\"ok\",\"author\":{\"name\":\"Ann\",\"avatar\":\"https://cdn.shinigami.gg/avatar/a.jpg\"}}]}";
            case "/v1/chapter/" + SERIES_ID + "/list" -> {
                int call = chapterPages.calls.incrementAndGet();
                yield "{\"retcode\":0,\"meta\":{\"has_next\":true,\"next_cursor\":\"same\"},\"data\":[{\"chapter_id\":\""
                        + CHAPTER_ID + "\",\"manga_id\":\"" + SERIES_ID + "\",\"chapter_number\":" + call + "}]}";
            }
            case "/v1/chapter/detail/" + CHAPTER_ID -> "{\"retcode\":0,\"data\":{\"chapter_id\":\""
                    + CHAPTER_ID + "\",\"manga_id\":\"" + SERIES_ID
                    + "\",\"chapter_number\":1,\"chapter_title\":\" Beginning \",\"base_url\":\"https://cdn.shinigami.gg\",\"base_url_low\":\"https://cdn.shinigami.gg\",\"thumbnail_image_url\":\"https://cdn.shinigami.gg/thumbnail/a.jpg\",\"chapter\":{\"path\":\"/chapter/x/\",\"data\":[\"page-0001.jpg\",\"page-0002.jpg\"],\"dims\":[[800,600],[800,700]]},\"prev_chapter_id\":\"44444444-4444-4444-4444-444444444444\",\"prev_chapter_number\":0}}";
            default -> null;
        };
    }

    @Test
    void listSeriesNormalizesAndRewritesCover() {
        SeriesList list = client.listSeries(cv.yuhatine.chae.infrastructure.upstream.UpstreamParams
                .ListOptions.builder().q("solo").limit(10).build());
        assertThat(requestedUris).anyMatch(uri -> uri.startsWith("/v1/manga/list?")
                && uri.contains("q=solo") && uri.contains("limit=10") && uri.contains("sort=latest"));
        assertThat(list.items()).hasSize(1);
        Series series = list.items().get(0);
        assertThat(series.title()).isEqualTo("Example");
        assertThat(series.status()).isEqualTo("Ongoing");
        assertThat(series.format()).isEqualTo("Manhwa");
        assertThat(series.type()).isEqualTo("Project");
        assertThat(series.cover()).startsWith("/cdn-img/proxy/").hasSize("/cdn-img/proxy/".length() + 43);
        assertThat(list.pagination().hasNext()).isTrue();
        assertThat(list.pagination().page()).isEqualTo(1);
        assertThat(list.filters().sort()).isEqualTo("latest");
        assertThat(list.filters().sortLabel()).isEqualTo("Latest update");
    }

    @Test
    void popularAssignsPositionsAndCursor() {
        PopularList popular = client.popular("weekly", "4", 2);
        assertThat(popular.period()).isEqualTo("weekly");
        assertThat(popular.items().get(0).position()).isEqualTo(5);
        assertThat(popular.pagination().nextCursor()).isEqualTo("7");
        assertThat(popular.pagination().limit()).isEqualTo(2);
    }

    @Test
    void recommendationListsSkipEmptyEntries() {
        List<cv.yuhatine.chae.domain.RecommendationList> lists = client.recommendationLists();
        assertThat(lists).hasSize(1);
        assertThat(lists.get(0).slug()).isEqualTo("home");
    }

    @Test
    void recommendationsNormalizesCollection() {
        Recommendation recommendation = client.recommendations("home");
        assertThat(recommendation.list().name()).isEqualTo("Home");
        assertThat(recommendation.list().itemCount()).isEqualTo(1);
        assertThat(recommendation.items()).hasSize(1);
    }

    @Test
    void taxonomiesAndFiltersAggregate() {
        TaxonomyList taxonomies = client.taxonomies("genre", 50, 0);
        assertThat(taxonomies.items()).hasSize(1);
        assertThat(taxonomies.items().get(0).id()).isEqualTo(1L);
        FilterOptions filters = client.filterOptions();
        assertThat(filters.genre()).hasSize(1);
        assertThat(filters.sorts()).hasSize(5);
        assertThat(filters.popularPeriods()).containsExactly("daily", "weekly", "all_time");
    }

    @Test
    void detailAndSimilarAndReviews() {
        Series detail = client.detail(SERIES_ID);
        assertThat(detail.title()).isEqualTo("Detail");
        assertThat(detail.status()).isEqualTo("Completed");
        assertThat(detail.genres()).hasSize(1);
        assertThat(client.similar(SERIES_ID).count()).isEqualTo(1);
        Reviews reviews = client.reviews(SERIES_ID, null, 10);
        assertThat(reviews.items()).hasSize(1);
        assertThat(reviews.items().get(0).author().avatar()).startsWith("/cdn-img/proxy/");
        assertThat(client.home(5).hero()).hasSize(1);
        Home home = client.home(5);
        assertThat(home.recommendations()).hasSize(1);
        assertThat(home.projects()).hasSize(1);
        assertThat(home.latestUpdates()).hasSize(1);
    }

    @Test
    void upstreamRetcodeDoesNotLeakMessage() {
        assertThatThrownBy(() -> client.detail(MISSING_ID))
                .isInstanceOf(UpstreamException.class)
                .hasMessageNotContaining("secret upstream detail")
                .extracting(ex -> ((UpstreamException) ex).kind())
                .isEqualTo(UpstreamError.UPSTREAM);
    }

    @Test
    void unknownUpstreamPathMapsToNotFound() {
        client.breaker().reset();
        assertThatThrownBy(() -> client.detail("12345678-1234-1234-1234-123456789012"))
                .isInstanceOf(UpstreamException.class)
                .extracting(ex -> ((UpstreamException) ex).kind())
                .isEqualTo(UpstreamError.NOT_FOUND);
    }

    @Test
    void chaptersAllStopsOnRepeatedCursor() {
        ChapterList list = client.chapters(SERIES_ID, null, 30, "desc", true);
        assertThat(list.items()).hasSize(2);
        assertThat(list.truncated()).isTrue();
        assertThat(chapterPages.calls.get()).isEqualTo(2);
    }

    @Test
    void chapterNormalizesImagesThroughProxy() {
        ChapterDetail chapter = client.chapter(CHAPTER_ID);
        assertThat(chapter.title()).isEqualTo("Beginning");
        assertThat(chapter.pageCount()).isEqualTo(2);
        assertThat(chapter.images()).hasSize(2);
        assertThat(chapter.images().get(0).url()).startsWith("/cdn-img/proxy/");
        assertThat(chapter.images().get(0).width()).isEqualTo(800);
        assertThat(chapter.images().get(1).height()).isEqualTo(700);
        assertThat(chapter.previous().number()).isEqualTo(0L);
        assertThat(chapter.images().get(0).url()).doesNotContain("cdn.shinigami.gg");
    }

    @Test
    void rejectsBadResponses() {
        ChaeProperties properties = new ChaeProperties();
        properties.getUpstream().setApiBase("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
        properties.getUpstream().setApiAllowedHosts("127.0.0.1");
        ProxyPool pool = new ProxyPool(List.of(), new ProxyPool.Config(
                java.time.Duration.ofSeconds(5), 8, java.time.Duration.ofSeconds(30), true,
                java.time.Duration.ofMillis(50), false));
        byte[] key = new byte[32];
        ImageService images = new ImageService(new ImageRegistry(key, List.of(), 10,
                java.time.Duration.ofHours(1)), List.of("cdn.shinigami.gg"));
        ShinigamiClient bad = new ShinigamiClient(new ObjectMapper(), properties, pool, images);
        assertThatThrownBy(() -> bad.detail("not-a-uuid"))
                .isInstanceOf(UpstreamException.class)
                .extracting(ex -> ((UpstreamException) ex).kind())
                .isEqualTo(UpstreamError.INVALID_ID);
        assertThatThrownBy(() -> bad.taxonomies("planet", 10, 0))
                .isInstanceOf(UpstreamException.class)
                .extracting(ex -> ((UpstreamException) ex).kind())
                .isEqualTo(UpstreamError.INVALID_QUERY);
    }
}
