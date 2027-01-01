package cv.yuhatine.chae.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ApiContractTest {

    private static final String SERIES_ID = "11111111-1111-1111-1111-111111111111";
    private static final String CHAPTER_ID = "33333333-3333-3333-3333-333333333333";
    private static final String MISSING_SERIES_ID = "22222222-2222-2222-2222-222222222222";

    private static HttpServer upstream;

    static {
        try {
            upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            upstream.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                String body = route(path);
                int status = body == null ? 404 : 200;
                byte[] bytes = (body == null ? "{\"retcode\":404,\"message\":\"missing\"}" : body)
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            upstream.start();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @AfterAll
    static void stopUpstream() {
        upstream.stop(0);
    }

    private static String route(String path) {
        if (path.startsWith("/v1/manga/recommendation/lists/")) {
            String slug = path.substring("/v1/manga/recommendation/lists/".length());
            return "{\"retcode\":0,\"data\":{\"list\":{\"slug\":\"" + slug
                    + "\",\"name\":\"Home\"},\"mangas\":[{\"manga_id\":\"" + SERIES_ID
                    + "\",\"title\":\"Recommended\"}]}}";
        }
        return switch (path) {
            case "/v1/manga/list" -> "{\"retcode\":0,\"meta\":{\"has_next\":true},\"data\":[{\"manga_id\":\""
                    + SERIES_ID + "\",\"title\":\"Example\",\"status\":1,\"cover_image_url\":\"https://cdn.shinigami.gg/thumbnail/cover/a.jpg\"}]}";
            case "/v1/manga/top" -> "{\"retcode\":0,\"meta\":{\"has_next\":true,\"next_cursor\":7},\"data\":[{\"manga_id\":\""
                    + SERIES_ID + "\",\"title\":\"Popular\",\"cover_image_url\":\"https://cdn.shinigami.gg/thumbnail/cover/a.jpg\"}]}";
            case "/v1/manga/recommendation/lists" ->
                    "{\"retcode\":0,\"data\":[{\"slug\":\"home\",\"name\":\"Home\",\"item_count\":1}]}";
            case "/v1/taxonomy/list" ->
                    "{\"retcode\":0,\"data\":[{\"taxonomy_id\":1,\"name\":\"Action\",\"slug\":\"action\"}]}";
            case "/v1/manga/detail/" + SERIES_ID ->
                    "{\"retcode\":0,\"data\":{\"manga_id\":\"" + SERIES_ID
                            + "\",\"title\":\"Detail\",\"status\":2,\"cover_image_url\":\"https://cdn.shinigami.gg/thumbnail/cover/a.jpg\",\"taxonomy\":{\"Genre\":[{\"name\":\"Action\",\"slug\":\"action\"}]}}}";
            case "/v1/manga/" + SERIES_ID + "/similar" -> "{\"retcode\":0,\"data\":{\"mangas\":[{\"manga_id\":\""
                    + SERIES_ID + "\",\"title\":\"Similar\"}]}}";
            case "/v1/manga/" + SERIES_ID + "/reviews" ->
                    "{\"retcode\":0,\"data\":[{\"review_id\":\"r1\",\"manga_id\":\"" + SERIES_ID
                            + "\",\"score\":8,\"review_text\":\"ok\",\"author\":{\"name\":\"Ann\",\"avatar\":\"https://cdn.shinigami.gg/avatar/a.jpg\"}}]}";
            case "/v1/chapter/" + SERIES_ID + "/list" -> "{\"retcode\":0,\"meta\":{\"has_next\":false},\"data\":[{\"chapter_id\":\""
                    + CHAPTER_ID + "\",\"manga_id\":\"" + SERIES_ID + "\",\"chapter_number\":1}]}";
            case "/v1/chapter/detail/" + CHAPTER_ID -> "{\"retcode\":0,\"data\":{\"chapter_id\":\""
                    + CHAPTER_ID + "\",\"manga_id\":\"" + SERIES_ID
                    + "\",\"chapter_number\":1,\"chapter_title\":\"Beginning\",\"base_url\":\"https://cdn.shinigami.gg\",\"chapter\":{\"path\":\"/chapter/x/\",\"data\":[\"page-0001.jpg\"],\"dims\":[[800,600]]}}}";
            case "/v1/manga/detail/" + MISSING_SERIES_ID -> null;
            default -> null;
        };
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("chae.upstream.api-base",
                () -> "http://127.0.0.1:" + upstream.getAddress().getPort() + "/v1");
        registry.add("chae.upstream.api-allowed-hosts", () -> "127.0.0.1");
        registry.add("chae.upstream.cdn-allowed-hosts", () -> "cdn.shinigami.gg");
        registry.add("chae.upstream.timeout", () -> "5s");
        registry.add("chae.upstream.attempts", () -> "1");
        registry.add("chae.upstream.backoff", () -> "10ms");
        registry.add("chae.images.hmac-key",
                () -> "abababababababababababababababababababababababababababababababab");
        registry.add("chae.rate-limit.requests", () -> "10000");
        registry.add("chae.rate-limit.max-ips", () -> "1000");
        registry.add("chae.proxy.file", () -> "target/does-not-exist-proxies.txt");
        registry.add("chae.proxy.direct", () -> "true");
        registry.add("chae.cors.allowed-origins", () -> "https://chae.yuhatine.cv");
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rootMetadataRoutesArePreserved() throws Exception {
        mockMvc.perform(get("/").accept("application/json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.apiVersion").value("v1"))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.requestId").isString())
                .andExpect(jsonPath("$.routes.metadata").value("/"))
                .andExpect(jsonPath("$.routes.api").value("/v1"))
                .andExpect(jsonPath("$.routes.imageProxy").value("/cdn-img/proxy/{hash}"))
                .andExpect(jsonPath("$.routes.liveness").value("/healthz"))
                .andExpect(jsonPath("$.routes.readiness").value("/readyz"));
        mockMvc.perform(get("/healthz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.status").value("live"));
        mockMvc.perform(get("/readyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ready"));
    }

    @Test
    void rootDefaultsToHtmlForBrowsersAndSocialCrawlers() {
        assertThat(ApiPaths.explicitlyPrefersJson(requestWithAccept(null))).isFalse();
        assertThat(ApiPaths.explicitlyPrefersJson(requestWithAccept("*/*"))).isFalse();
        assertThat(ApiPaths.explicitlyPrefersJson(requestWithAccept("text/html"))).isFalse();
        assertThat(ApiPaths.explicitlyPrefersJson(
                requestWithAccept("application/json;q=0, */*;q=0.5"))).isFalse();
        assertThat(ApiPaths.explicitlyPrefersJson(
                requestWithAccept("application/json;q=0.8, */*;q=0.9"))).isFalse();
        assertThat(ApiPaths.explicitlyPrefersJson(requestWithAccept("application/json"))).isTrue();
        assertThat(ApiPaths.explicitlyPrefersJson(
                requestWithAccept("text/html;q=0.9, application/json"))).isTrue();
    }

    private static org.springframework.mock.web.MockHttpServletRequest requestWithAccept(String accept) {
        var request = new org.springframework.mock.web.MockHttpServletRequest("GET", "/");
        if (accept != null) {
            request.addHeader("Accept", accept);
        }
        return request;
    }

    @Test
    void allCatalogAndSeriesEndpointsReturnEnvelopes() throws Exception {
        List<String> paths = List.of(
                "/v1/home?limit=5",
                "/v1/series?limit=2&q=example&sort=popular",
                "/v1/series/latest",
                "/v1/series/new",
                "/v1/series/popular?period=weekly",
                "/v1/series/recommendations/lists",
                "/v1/series/recommendations/home",
                "/v1/taxonomies/genre",
                "/v1/filters",
                "/v1/series/" + SERIES_ID,
                "/v1/series/" + SERIES_ID + "/similar",
                "/v1/series/" + SERIES_ID + "/reviews",
                "/v1/series/" + SERIES_ID + "/chapters",
                "/v1/chapters/" + CHAPTER_ID);
        for (String path : paths) {
            MvcResult result = mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.ok").value(true))
                    .andExpect(jsonPath("$.data").exists())
                    .andReturn();
            String body = result.getResponse().getContentAsString();
            assertThat(body).as(path).doesNotContain("cdn.shinigami.gg");
        }
    }

    @Test
    void requestIdHeaderMatchesErrorEnvelope() throws Exception {
        MvcResult result = mockMvc.perform(get("/v1/series?status=bogus"))
                .andExpect(status().isBadRequest())
                .andExpect(header().exists("X-Request-ID"))
                .andExpect(jsonPath("$.ok").value(false))
                .andExpect(jsonPath("$.error.code").value("invalid_request"))
                .andExpect(jsonPath("$.error.message")
                        .value("invalid query: status must be one of the supported values"))
                .andReturn();
        String header = result.getResponse().getHeader("X-Request-ID");
        assertThat(header).matches("[0-9a-f]{16}");
        assertThat(result.getResponse().getContentAsString()).contains("\"requestId\":\"" + header + "\"");
    }

    @Test
    void invalidQueriesAndIdentifiersReturnBadRequest() throws Exception {
        for (String path : List.of(
                "/v1/series?sort=bogus",
                "/v1/series?limit=abc",
                "/v1/series/popular?period=yearly",
                "/v1/taxonomies/planet",
                "/v1/series/not-a-uuid",
                "/v1/chapters/not-a-uuid")) {
            mockMvc.perform(get(path))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("invalid_request"));
        }
    }

    @Test
    void notFoundAndMethodErrorsUseSafeEnvelopes() throws Exception {
        mockMvc.perform(get("/v1/series/" + MISSING_SERIES_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("not_found"))
                .andExpect(jsonPath("$.error.message")
                        .value("The requested resource was not found."));
        mockMvc.perform(get("/v1/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("not_found"));
        mockMvc.perform(post("/v1/home"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("method_not_allowed"));
        mockMvc.perform(post("/").accept("application/json"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("method_not_allowed"));
    }

    @Test
    void imageProxyRejectsUnknownAndMalformedHashes() throws Exception {
        mockMvc.perform(get("/cdn-img/proxy/" + "A".repeat(43)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("not_found"));
        mockMvc.perform(get("/cdn-img/proxy/not-a-hash"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_image_reference"));
    }

    @Test
    void securityHeadersAndCorsAreApplied() throws Exception {
        mockMvc.perform(get("/healthz"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-site"))
                .andExpect(header().string("X-RateLimit-Limit", "10000"));
        mockMvc.perform(options("/v1/home")
                        .header("Origin", "https://chae.yuhatine.cv")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://chae.yuhatine.cv"))
                .andExpect(header().string("Access-Control-Allow-Methods", "GET, OPTIONS"));
        mockMvc.perform(options("/v1/home")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isNoContent())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
