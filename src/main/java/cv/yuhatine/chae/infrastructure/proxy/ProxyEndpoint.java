package cv.yuhatine.chae.infrastructure.proxy;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Validated outbound proxy endpoint. Credentials are never included in
 * toString(), redacted() or error messages.
 */
public record ProxyEndpoint(
        Scheme scheme,
        String host,
        int port,
        String username,
        String password,
        int line) {

    public enum Scheme {
        HTTP("http"), HTTPS("https"), SOCKS5("socks5");

        private final String value;

        Scheme(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }
    }

    public String address() {
        return host + ":" + port;
    }

    public String redacted() {
        return scheme.value() + "://" + address();
    }

    public boolean hasCredentials() {
        return (username != null && !username.isEmpty()) || (password != null && !password.isEmpty());
    }

    public String encodedUsername() {
        return URLEncoder.encode(username == null ? "" : username, StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return redacted();
    }

    public boolean sameIdentity(ProxyEndpoint other) {
        return other != null
                && scheme == other.scheme
                && host.equals(other.host)
                && port == other.port
                && (username == null ? other.username == null : username.equals(other.username));
    }
}
