package cv.yuhatine.chae.proxy;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.infrastructure.proxy.ProxyEndpoint;
import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.Request;
import okhttp3.Response;
import org.junit.jupiter.api.Test;

class ProxyPoolTest {

    /** Minimal HTTP proxy double that answers every request with a fixed status and JSON body. */
    private static final class FakeProxy implements AutoCloseable {
        private final ServerSocket server;
        private final int status;
        private final String body;
        private final ExecutorService executor = Executors.newCachedThreadPool();
        final AtomicInteger requests = new AtomicInteger();

        FakeProxy(int status, String body) throws IOException {
            this.server = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
            this.status = status;
            this.body = body;
            executor.submit(() -> {
                while (!server.isClosed()) {
                    try {
                        Socket client = server.accept();
                        executor.submit(() -> handle(client));
                    } catch (IOException ex) {
                        return;
                    }
                }
            });
        }

        private void handle(Socket client) {
            try (client) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(client.getInputStream(), StandardCharsets.US_ASCII));
                String line;
                while ((line = reader.readLine()) != null && !line.isEmpty()) {
                    // Drain request line and headers.
                }
                requests.incrementAndGet();
                byte[] payload = status == 200 ? body.getBytes(StandardCharsets.UTF_8) : new byte[0];
                String reason = status == 200 ? "OK" : status == 403 ? "Forbidden" : "Error";
                String headers = "HTTP/1.1 " + status + " " + reason + "\r\n"
                        + "Content-Type: application/json\r\n"
                        + "Content-Length: " + payload.length + "\r\n"
                        + "Connection: close\r\n\r\n";
                OutputStream out = client.getOutputStream();
                out.write(headers.getBytes(StandardCharsets.US_ASCII));
                out.write(payload);
                out.flush();
            } catch (IOException ignored) {
                // The client closed the connection.
            }
        }

        int port() {
            return server.getLocalPort();
        }

        @Override
        public void close() throws IOException {
            server.close();
            executor.shutdownNow();
        }
    }

    private static ProxyEndpoint endpoint(int port, int line) {
        return new ProxyEndpoint(ProxyEndpoint.Scheme.HTTP, "127.0.0.1", port, null, null, line);
    }

    private static ProxyPool.Config config(boolean allowDirect) {
        return new ProxyPool.Config(Duration.ofSeconds(5), 8, Duration.ofSeconds(30),
                allowDirect, Duration.ofMillis(10), false);
    }

    @Test
    void rotatesAwayFromBlockedProxyAndCoolsItDown() throws Exception {
        try (FakeProxy blocked = new FakeProxy(403, "");
                FakeProxy healthy = new FakeProxy(200, "{\"retcode\":0,\"data\":[]}")) {
            ProxyPool pool = new ProxyPool(
                    List.of(endpoint(blocked.port(), 1), endpoint(healthy.port(), 2)),
                    config(false));
            Request request = new Request.Builder().url("http://example.invalid/v1/manga/list")
                    .get().build();
            try (Response response = pool.execute(request, 2, Duration.ofSeconds(5))) {
                assertThat(response.code()).isEqualTo(200);
                assertThat(response.body().string()).contains("\"retcode\":0");
            }
            assertThat(blocked.requests.get()).isEqualTo(1);
            assertThat(healthy.requests.get()).isEqualTo(1);
            assertThat(pool.health().total()).isEqualTo(2);
            assertThat(pool.health().healthy()).isEqualTo(1);
        }
    }

    @Test
    void doesNotRetryUpstreamForbiddenInDirectMode() throws Exception {
        try (FakeProxy direct = new FakeProxy(403, "")) {
            ProxyPool pool = new ProxyPool(List.of(), config(true));
            // The pool is in direct mode, so the request target must be reachable directly.
            Request request = new Request.Builder()
                    .url("http://127.0.0.1:" + direct.port() + "/v1/manga/list").get().build();
            try (Response response = pool.execute(request, 3, Duration.ofSeconds(5))) {
                assertThat(response.code()).isEqualTo(403);
            }
            assertThat(direct.requests.get()).isEqualTo(1);
        }
    }

    @Test
    void fallsBackToDirectWhenEveryProxyFailsAndDirectIsAllowed() throws Exception {
        try (FakeProxy blocked = new FakeProxy(403, "");
                FakeProxy origin = new FakeProxy(200, "{\"retcode\":0,\"data\":[1]}")) {
            ProxyPool pool = new ProxyPool(List.of(endpoint(blocked.port(), 1)), config(true));
            Request request = new Request.Builder()
                    .url("http://127.0.0.1:" + origin.port() + "/v1/manga/list").get().build();
            try (Response response = pool.execute(request, 1, Duration.ofSeconds(5))) {
                assertThat(response.code()).isEqualTo(200);
                assertThat(response.body().string()).contains("\"data\":[1]");
            }
            assertThat(blocked.requests.get()).isEqualTo(1);
            assertThat(origin.requests.get()).isEqualTo(1);
        }
    }
}
