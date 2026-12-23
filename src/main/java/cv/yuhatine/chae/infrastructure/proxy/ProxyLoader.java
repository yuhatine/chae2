package cv.yuhatine.chae.infrastructure.proxy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Parses proxies.txt entries. Supported forms:
 * <ul>
 *   <li>{@code scheme://user:pass@host:port} with http, https, socks5 or socks5h</li>
 *   <li>{@code host:port:user:pass} (HTTP proxy)</li>
 *   <li>{@code host:port} (HTTP proxy without credentials)</li>
 * </ul>
 * Blank lines and lines starting with # or ; are ignored. Credentials never
 * appear in errors or diagnostics.
 */
public final class ProxyLoader {

    public enum Policy {
        LENIENT, STRICT
    }

    public record Diagnostic(int line, String message) {
    }

    public record LoadResult(List<ProxyEndpoint> endpoints, List<Diagnostic> diagnostics) {
    }

    public static class ProxyFormatException extends RuntimeException {
        public ProxyFormatException(String message) {
            super(message);
        }
    }

    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");

    private ProxyLoader() {
    }

    public static LoadResult load(Path path, Policy policy) {
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (NoSuchFileException ex) {
            throw new ProxyFormatException("proxy file \"" + path + "\" not found");
        } catch (IOException ex) {
            throw new ProxyFormatException("open proxy file: " + ex.getMessage());
        }
        List<ProxyEndpoint> endpoints = new ArrayList<>();
        List<Diagnostic> diagnostics = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            try {
                ProxyEndpoint endpoint = parseLine(lines.get(i), i + 1);
                if (endpoint != null) {
                    endpoints.add(endpoint);
                }
            } catch (ProxyFormatException ex) {
                if (policy == Policy.STRICT) {
                    throw ex;
                }
                diagnostics.add(new Diagnostic(i + 1, ex.getMessage()));
            }
        }
        return new LoadResult(endpoints, diagnostics);
    }

    public static String redactedDiagnostics(List<Diagnostic> diagnostics) {
        if (diagnostics == null || diagnostics.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Diagnostic diagnostic : diagnostics) {
            out.append("line ").append(diagnostic.line()).append(": ")
                    .append(diagnostic.message()).append("; ");
        }
        return out.toString();
    }

    public static ProxyEndpoint parseLine(String line, int lineNumber) {
        String trimmed = line == null ? "" : line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")) {
            return null;
        }
        if (trimmed.contains("://")) {
            return parseUrl(trimmed, lineNumber);
        }
        return parseColonForm(trimmed, lineNumber);
    }

    private static ProxyEndpoint parseUrl(String trimmed, int lineNumber) {
        java.net.URI uri;
        try {
            uri = java.net.URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new ProxyFormatException("invalid proxy entry on line " + lineNumber + ": malformed URL");
        }
        String schemeRaw = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        ProxyEndpoint.Scheme scheme = switch (schemeRaw) {
            case "http" -> ProxyEndpoint.Scheme.HTTP;
            case "https" -> ProxyEndpoint.Scheme.HTTPS;
            case "socks5", "socks5h" -> ProxyEndpoint.Scheme.SOCKS5;
            default -> throw new ProxyFormatException(
                    "invalid proxy entry on line " + lineNumber + ": unsupported scheme \"" + uri.getScheme() + "\"");
        };
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new ProxyFormatException("invalid proxy entry on line " + lineNumber + ": missing host");
        }
        int port;
        try {
            port = parsePort(uri.getPort() < 0 ? "" : Integer.toString(uri.getPort()));
        } catch (ProxyFormatException ex) {
            throw new ProxyFormatException("invalid proxy entry on line " + lineNumber + ": " + ex.getMessage());
        }
        String username = "";
        String password = "";
        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo != null) {
            String decoded = percentDecode(rawUserInfo);
            int colon = decoded.indexOf(':');
            if (colon >= 0) {
                username = decoded.substring(0, colon);
                password = decoded.substring(colon + 1);
            } else {
                username = decoded;
            }
        }
        ProxyEndpoint endpoint = new ProxyEndpoint(scheme, host.toLowerCase(Locale.ROOT), port,
                username.isEmpty() ? null : username, password.isEmpty() ? null : password, lineNumber);
        validate(endpoint);
        return endpoint;
    }

    private static ProxyEndpoint parseColonForm(String trimmed, int lineNumber) {
        String[] parts = trimmed.split(":", -1);
        ProxyEndpoint.Scheme scheme = ProxyEndpoint.Scheme.HTTP;
        String host;
        int port;
        String username = "";
        String password = "";
        if (parts.length == 2) {
            host = parts[0].trim().toLowerCase(Locale.ROOT);
            port = parsePortForLine(parts[1].trim(), lineNumber);
        } else if (parts.length == 4) {
            host = parts[0].trim().toLowerCase(Locale.ROOT);
            port = parsePortForLine(parts[1].trim(), lineNumber);
            username = parts[2].trim();
            password = parts[3];
        } else if (parts.length > 4) {
            host = parts[0].trim().toLowerCase(Locale.ROOT);
            port = parsePortForLine(parts[1].trim(), lineNumber);
            username = parts[2].trim();
            StringBuilder rest = new StringBuilder();
            for (int i = 3; i < parts.length; i++) {
                if (i > 3) {
                    rest.append(':');
                }
                rest.append(parts[i]);
            }
            password = rest.toString();
        } else {
            throw new ProxyFormatException("invalid proxy entry on line " + lineNumber
                    + ": expected scheme://host:port, host:port, or host:port:user:pass");
        }
        ProxyEndpoint endpoint = new ProxyEndpoint(scheme, host, port,
                username.isEmpty() ? null : username, password.isEmpty() ? null : password, lineNumber);
        validate(endpoint);
        return endpoint;
    }

    private static int parsePortForLine(String raw, int lineNumber) {
        try {
            return parsePort(raw);
        } catch (ProxyFormatException ex) {
            throw new ProxyFormatException("invalid proxy entry on line " + lineNumber + ": " + ex.getMessage());
        }
    }

    private static int parsePort(String raw) {
        if (raw == null || raw.isEmpty()) {
            throw new ProxyFormatException("missing port");
        }
        int port;
        try {
            port = Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new ProxyFormatException("port must be an integer between 1 and 65535");
        }
        if (port < 1 || port > 65535) {
            throw new ProxyFormatException("port must be an integer between 1 and 65535");
        }
        return port;
    }

    private static void validate(ProxyEndpoint endpoint) {
        String prefix = "invalid proxy entry on line " + endpoint.line() + ": ";
        if (endpoint.host() == null || endpoint.host().isEmpty()) {
            throw new ProxyFormatException(prefix + "missing host");
        }
        if (!isIpLiteral(endpoint.host()) && !validHostname(endpoint.host())) {
            throw new ProxyFormatException(prefix + "invalid hostname");
        }
        if (endpoint.scheme() != ProxyEndpoint.Scheme.HTTP
                && endpoint.scheme() != ProxyEndpoint.Scheme.HTTPS
                && endpoint.scheme() != ProxyEndpoint.Scheme.SOCKS5) {
            throw new ProxyFormatException(prefix + "unsupported scheme");
        }
        String credentials = (endpoint.username() == null ? "" : endpoint.username())
                + (endpoint.password() == null ? "" : endpoint.password());
        if (endpoint.scheme() == ProxyEndpoint.Scheme.SOCKS5 && !credentials.isEmpty()
                && (credentials.indexOf('\0') >= 0 || credentials.indexOf('\n') >= 0
                || credentials.indexOf('\r') >= 0)) {
            throw new ProxyFormatException(prefix + "invalid SOCKS5 credentials");
        }
        String host = endpoint.host();
        if (host.indexOf('\0') >= 0 || host.indexOf('\n') >= 0 || host.indexOf('\r') >= 0
                || host.indexOf(' ') >= 0 || host.indexOf('/') >= 0 || host.indexOf('\\') >= 0) {
            throw new ProxyFormatException(prefix + "invalid host");
        }
    }

    private static boolean isIpLiteral(String host) {
        if (IPV4.matcher(host).matches()) {
            for (String part : host.split("\\.")) {
                if (Integer.parseInt(part) > 255) {
                    return false;
                }
            }
            return true;
        }
        return host.contains(":") && host.matches("^[0-9a-fA-F:]+$");
    }

    private static boolean validHostname(String host) {
        if (host.isEmpty() || host.length() > 253) {
            return false;
        }
        for (String label : host.split("\\.", -1)) {
            if (label.isEmpty() || label.length() > 63) {
                return false;
            }
            for (int i = 0; i < label.length(); i++) {
                char c = label.charAt(i);
                boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
                if (!ok) {
                    return false;
                }
                if ((i == 0 || i == label.length() - 1) && c == '-') {
                    return false;
                }
            }
        }
        return true;
    }

    private static String percentDecode(String raw) {
        byte[] bytes = raw.getBytes(StandardCharsets.UTF_8);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(bytes.length);
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] == '%' && i + 2 < bytes.length) {
                int hi = Character.digit((char) bytes[i + 1], 16);
                int lo = Character.digit((char) bytes[i + 2], 16);
                if (hi >= 0 && lo >= 0) {
                    out.write((hi << 4) + lo);
                    i += 2;
                    continue;
                }
            }
            out.write(bytes[i]);
        }
        return out.toString(StandardCharsets.UTF_8);
    }
}
