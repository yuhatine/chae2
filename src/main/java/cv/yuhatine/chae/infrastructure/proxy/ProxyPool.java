package cv.yuhatine.chae.infrastructure.proxy;

import java.io.IOException;
import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import okhttp3.Credentials;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Rotating outbound proxy pool owning reusable OkHttp clients. Direct egress
 * exists only when explicitly allowed; when allowed, it is also the fallback
 * after every proxy attempt fails, so a dead proxy pool cannot empty the
 * catalog while the upstream itself is reachable.
 */
public class ProxyPool {

    public record Handle(OkHttpClient client, ProxyEndpoint endpoint) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private final OkHttpClient direct;
    private final Duration cooldown;
    private final Duration backoff;
    private final AtomicInteger next = new AtomicInteger();

    private static final Map<String, PasswordAuthentication> SOCKS_CREDENTIALS = new ConcurrentHashMap<>();
    private static boolean socksAuthenticatorInstalled;

    private static final class Entry {
        final ProxyEndpoint endpoint;
        final OkHttpClient client;
        final AtomicInteger failures = new AtomicInteger();
        final AtomicLong cooledUntil = new AtomicLong();

        Entry(ProxyEndpoint endpoint, OkHttpClient client) {
            this.endpoint = endpoint;
            this.client = client;
        }
    }

    public record Config(
            Duration timeout,
            int maxIdleConnections,
            Duration cooldown,
            boolean allowDirect,
            Duration backoff,
            boolean tlsInsecureSkipVerify) {
    }

    public ProxyPool(List<ProxyEndpoint> endpoints, Config config) {
        this.cooldown = config.cooldown() == null || config.cooldown().isZero()
                ? Duration.ofSeconds(30)
                : config.cooldown();
        this.backoff = config.backoff() == null || config.backoff().isZero()
                ? Duration.ofMillis(150)
                : config.backoff();
        Duration timeout = config.timeout() == null || config.timeout().isZero()
                ? Duration.ofSeconds(15)
                : config.timeout();
        int maxIdle = config.maxIdleConnections() > 0 ? config.maxIdleConnections() : 16;
        if (endpoints != null) {
            for (ProxyEndpoint endpoint : endpoints) {
                entries.add(new Entry(endpoint, buildClient(endpoint, timeout, maxIdle, config)));
                if (endpoint.scheme() == ProxyEndpoint.Scheme.SOCKS5 && endpoint.hasCredentials()) {
                    SOCKS_CREDENTIALS.put(endpoint.address().toLowerCase(Locale.ROOT),
                            new PasswordAuthentication(endpoint.username() == null ? "" : endpoint.username(),
                                    (endpoint.password() == null ? "" : endpoint.password()).toCharArray()));
                }
            }
        }
        if (!entries.isEmpty()) {
            installSocksAuthenticator();
        }
        if (entries.isEmpty() && !config.allowDirect()) {
            throw new ProxyException(ProxyError.PROXY_REQUIRED);
        }
        this.direct = config.allowDirect() ? buildDirectClient(timeout, maxIdle, config) : null;
    }

    private static void installSocksAuthenticator() {
        synchronized (ProxyPool.class) {
            if (socksAuthenticatorInstalled) {
                return;
            }
            Authenticator.setDefault(new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    if (getRequestorType() != RequestorType.PROXY) {
                        return null;
                    }
                    String key = (getRequestingHost() + ":" + getRequestingPort()).toLowerCase(Locale.ROOT);
                    return SOCKS_CREDENTIALS.get(key);
                }
            });
            socksAuthenticatorInstalled = true;
        }
    }

    private OkHttpClient buildClient(ProxyEndpoint endpoint, Duration timeout, int maxIdle, Config config) {
        OkHttpClient.Builder builder = baseBuilder(timeout, maxIdle, config);
        Proxy.Type type = endpoint.scheme() == ProxyEndpoint.Scheme.SOCKS5 ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
        builder.proxy(new Proxy(type, new InetSocketAddress(endpoint.host(), endpoint.port())));
        if (endpoint.scheme() != ProxyEndpoint.Scheme.SOCKS5 && endpoint.hasCredentials()) {
            String credential = Credentials.basic(
                    endpoint.username() == null ? "" : endpoint.username(),
                    endpoint.password() == null ? "" : endpoint.password());
            builder.proxyAuthenticator((route, response) -> {
                if (response.request().header("Proxy-Authorization") != null) {
                    return null;
                }
                return response.request().newBuilder()
                        .header("Proxy-Authorization", credential)
                        .build();
            });
        }
        return builder.build();
    }

    private OkHttpClient buildDirectClient(Duration timeout, int maxIdle, Config config) {
        return baseBuilder(timeout, maxIdle, config).build();
    }

    private OkHttpClient.Builder baseBuilder(Duration timeout, int maxIdle, Config config) {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(timeout)
                .readTimeout(timeout)
                .writeTimeout(timeout)
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .connectionPool(new okhttp3.ConnectionPool(maxIdle, 5, TimeUnit.MINUTES));
        if (config.tlsInsecureSkipVerify()) {
            try {
                TrustManager[] trustAll = new TrustManager[]{
                        new X509TrustManager() {
                            @Override
                            public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) {
                            }

                            @Override
                            public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) {
                            }

                            @Override
                            public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                                return new java.security.cert.X509Certificate[0];
                            }
                        }
                };
                SSLContext context = SSLContext.getInstance("TLS");
                context.init(null, trustAll, new java.security.SecureRandom());
                builder.sslSocketFactory(context.getSocketFactory(), (X509TrustManager) trustAll[0]);
                builder.hostnameVerifier((hostname, session) -> true);
            } catch (Exception ex) {
                throw new IllegalStateException("configure test TLS", ex);
            }
        }
        return builder;
    }

    public int size() {
        return entries.size();
    }

    public boolean isDirect() {
        return entries.isEmpty() && direct != null;
    }

    public boolean ready() {
        if (entries.isEmpty()) {
            return direct != null;
        }
        return health().healthy() > 0;
    }

    public record Health(int total, int healthy) {
    }

    public Health health() {
        if (entries.isEmpty()) {
            return new Health(0, 0);
        }
        long now = System.nanoTime();
        int healthy = 0;
        for (Entry entry : entries) {
            if (entry.cooledUntil.get() <= now) {
                healthy++;
            }
        }
        return new Health(entries.size(), healthy);
    }

    public Handle client() {
        if (entries.isEmpty()) {
            if (direct == null) {
                throw new ProxyException(ProxyError.PROXY_REQUIRED);
            }
            return new Handle(direct, null);
        }
        long now = System.nanoTime();
        int start = Math.floorMod(next.getAndIncrement(), entries.size());
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get((start + i) % entries.size());
            if (entry.cooledUntil.get() <= now) {
                return new Handle(entry.client, entry.endpoint);
            }
        }
        if (direct != null) {
            return new Handle(direct, null);
        }
        throw new ProxyException(ProxyError.NO_HEALTHY_PROXY);
    }

    public void markSuccess(ProxyEndpoint endpoint) {
        Entry entry = find(endpoint);
        if (entry == null) {
            return;
        }
        entry.failures.set(0);
        entry.cooledUntil.set(0);
    }

    public void markFailure(ProxyEndpoint endpoint) {
        Entry entry = find(endpoint);
        if (entry == null) {
            return;
        }
        int failures = entry.failures.incrementAndGet();
        long millis = cooldown.toMillis() * Math.min(failures, 8);
        entry.cooledUntil.set(System.nanoTime() + Duration.ofMillis(millis).toNanos());
    }

    private Entry find(ProxyEndpoint endpoint) {
        if (endpoint == null) {
            return null;
        }
        for (Entry entry : entries) {
            if (entry.endpoint.sameIdentity(endpoint)) {
                return entry;
            }
        }
        return null;
    }

    public void closeIdle() {
        for (Entry entry : entries) {
            entry.client.connectionPool().evictAll();
        }
        if (direct != null) {
            direct.connectionPool().evictAll();
        }
    }

    /**
     * Executes a request with bounded failover. Only idempotent GET/HEAD
     * requests without a body are retried, matching the legacy transport.
     */
    public Response execute(Request request, int attempts, Duration callTimeout) throws IOException {
        int totalAttempts = Math.max(1, attempts);
        IOException last = null;
        for (int attempt = 0; attempt < totalAttempts; attempt++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IOException("request interrupted");
            }
            Handle handle = client();
            okhttp3.Call call = handle.client().newCall(request);
            if (callTimeout != null && !callTimeout.isZero()) {
                call.timeout().timeout(callTimeout.toMillis(), TimeUnit.MILLISECONDS);
            }
            try {
                Response response = call.execute();
                int code = response.code();
                boolean upstreamFailure = code >= 500;
                // Blocked or misconfigured proxies answer with proxy/edge errors
                // (403, 407, 429). Treat those as proxy failures and rotate.
                boolean proxyFailure = handle.endpoint() != null
                        && (code == 403 || code == 407 || code == 429);
                if ((upstreamFailure || proxyFailure) && attempt < totalAttempts - 1
                        && idempotent(request)) {
                    if (proxyFailure) {
                        markFailure(handle.endpoint());
                    } else {
                        markSuccess(handle.endpoint());
                    }
                    response.close();
                    sleepBackoff(attempt);
                    continue;
                }
                if (proxyFailure && direct != null && idempotent(request)) {
                    markFailure(handle.endpoint());
                    response.close();
                    break;
                }
                markSuccess(handle.endpoint());
                return response;
            } catch (IOException ex) {
                last = ex;
                markFailure(handle.endpoint());
                if (!idempotent(request) || Thread.currentThread().isInterrupted()) {
                    throw ex;
                }
                if (attempt < totalAttempts - 1) {
                    sleepBackoff(attempt);
                }
            }
        }
        if (direct != null && !entries.isEmpty() && idempotent(request)) {
            okhttp3.Call call = direct.newCall(request);
            if (callTimeout != null && !callTimeout.isZero()) {
                call.timeout().timeout(callTimeout.toMillis(), TimeUnit.MILLISECONDS);
            }
            return call.execute();
        }
        throw last == null ? new IOException("outbound request failed") : last;
    }

    private static boolean idempotent(Request request) {
        return request.method().equals("GET") || request.method().equals("HEAD");
    }

    private void sleepBackoff(int attempt) throws IOException {
        long base = Math.max(1, backoff.toMillis()) * (1L << Math.min(attempt, 10));
        long jitter = ThreadLocalRandom.current().nextLong(base / 2 + 1);
        try {
            Thread.sleep(base + jitter);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("request interrupted", ex);
        }
    }
}
