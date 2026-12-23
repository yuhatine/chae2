package cv.yuhatine.chae.images;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import cv.yuhatine.chae.infrastructure.images.ImageError;
import cv.yuhatine.chae.infrastructure.images.ImageException;
import cv.yuhatine.chae.infrastructure.images.ImageFetcher;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;
import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ImageFetcherTest {

    private HttpsServer server;
    private ImageFetcher fetcher;
    private String host;
    private final AtomicReference<String> lastIfNoneMatch = new AtomicReference<>();

    @BeforeEach
    void setUp() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (InputStream in = getClass().getResourceAsStream("/test-keystore.p12")) {
            keyStore.load(in, "changeit".toCharArray());
        }
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(keyStore, "changeit".toCharArray());
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(factory.getKeyManagers(), null, null);

        server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(ssl));
        server.createContext("/", exchange -> {
            lastIfNoneMatch.set(exchange.getRequestHeaders().getFirst("If-None-Match"));
            String path = exchange.getRequestURI().getPath();
            switch (path) {
                case "/img/good.jpg" -> {
                    exchange.getResponseHeaders().set("Content-Type", "image/jpeg");
                    exchange.getResponseHeaders().set("ETag", "\"v1\"");
                    byte[] body = "jpeg-bytes".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                }
                case "/img/html" -> {
                    exchange.getResponseHeaders().set("Content-Type", "text/html");
                    byte[] body = "<html>nope</html>".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                }
                case "/img/svg" -> {
                    exchange.getResponseHeaders().set("Content-Type", "image/svg+xml");
                    byte[] body = "<svg/>".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                }
                case "/img/large" -> {
                    exchange.getResponseHeaders().set("Content-Type", "image/jpeg");
                    exchange.sendResponseHeaders(200, 104857600L);
                    exchange.close();
                }
                case "/img/notmodified" -> exchange.sendResponseHeaders(304, -1);
                case "/img/redirect" -> {
                    exchange.getResponseHeaders().set("Location", "https://evil.example/x.jpg");
                    exchange.sendResponseHeaders(302, -1);
                }
                default -> exchange.sendResponseHeaders(404, -1);
            }
        });
        server.start();
        host = "127.0.0.1:" + server.getAddress().getPort();

        ProxyPool pool = new ProxyPool(List.of(), new ProxyPool.Config(
                Duration.ofSeconds(5), 8, Duration.ofSeconds(30), true,
                Duration.ofMillis(50), true));
        fetcher = new ImageFetcher(pool, Duration.ofSeconds(5), 1024, "test-agent",
                "https://s1.shinigami.mx/");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private ImageRegistry.Resource resource(String path) {
        return ImageRegistry.canonicalize("https://" + host + path, List.of(host));
    }

    @Test
    void streamsValidImageAndForwardsValidators() throws Exception {
        try (ImageFetcher.ImageResponse first = fetcher.fetch(resource("/img/good.jpg"), "\"v1\"", null)) {
            assertThat(first.contentType()).isEqualTo("image/jpeg");
        }
        assertThat(lastIfNoneMatch.get()).isEqualTo("\"v1\"");
        try (ImageFetcher.ImageResponse response = fetcher.fetch(resource("/img/good.jpg"), null, null)) {
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.etag()).isEqualTo("\"v1\"");
            assertThat(new String(response.body().bytes(), StandardCharsets.UTF_8)).isEqualTo("jpeg-bytes");
        }
        try (ImageFetcher.ImageResponse response = fetcher.fetch(resource("/img/notmodified"), "\"v1\"", null)) {
            assertThat(response.status()).isEqualTo(304);
        }
    }

    @Test
    void rejectsUnsupportedContentTypesAndOversizedImages() {
        assertThatThrownBy(() -> fetcher.fetch(resource("/img/html"), null, null))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.CONTENT_TYPE);
        assertThatThrownBy(() -> fetcher.fetch(resource("/img/svg"), null, null))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.CONTENT_TYPE);
        assertThatThrownBy(() -> fetcher.fetch(resource("/img/large"), null, null))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.TOO_LARGE);
    }

    @Test
    void neverFollowsRedirectsOrMasksUpstreamStatus() {
        assertThatThrownBy(() -> fetcher.fetch(resource("/img/redirect"), null, null))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.UPSTREAM_STATUS);
        assertThatThrownBy(() -> fetcher.fetch(resource("/img/missing"), null, null))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.UPSTREAM_STATUS);
    }
}
