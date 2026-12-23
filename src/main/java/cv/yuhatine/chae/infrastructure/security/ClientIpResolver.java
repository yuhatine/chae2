package cv.yuhatine.chae.infrastructure.security;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Resolves the effective client address using an explicit trusted-proxy
 * boundary. Forwarding headers are ignored entirely unless the immediate peer
 * is inside one of the configured trusted CIDRs.
 */
public class ClientIpResolver {

    private record Subnet(byte[] network, int prefixBits) {
        boolean contains(InetAddress address) {
            byte[] bytes = address.getAddress();
            if (bytes.length != network.length) {
                return false;
            }
            int remaining = prefixBits;
            for (int i = 0; i < bytes.length; i++) {
                int bits = Math.min(8, remaining);
                if (bits <= 0) {
                    return true;
                }
                int mask = 0xff << (8 - bits);
                if ((bytes[i] & mask) != (network[i] & mask)) {
                    return false;
                }
                remaining -= bits;
            }
            return true;
        }
    }

    private final List<Subnet> trusted = new ArrayList<>();

    public ClientIpResolver(List<String> cidrs) {
        if (cidrs != null) {
            for (String raw : cidrs) {
                if (raw == null || raw.trim().isEmpty()) {
                    continue;
                }
                trusted.add(parseSubnet(raw.trim()));
            }
        }
    }

    private static Subnet parseSubnet(String raw) {
        String addressPart = raw;
        int prefix = -1;
        int slash = raw.indexOf('/');
        if (slash >= 0) {
            addressPart = raw.substring(0, slash);
            try {
                prefix = Integer.parseInt(raw.substring(slash + 1));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("invalid trusted proxy CIDR \"" + raw + "\"");
            }
        }
        InetAddress address = parseIpLiteral(addressPart);
        if (address == null) {
            throw new IllegalArgumentException("invalid trusted proxy CIDR \"" + raw + "\"");
        }
        byte[] bytes = address.getAddress();
        int max = bytes.length * 8;
        if (prefix < 0) {
            prefix = max;
        }
        if (prefix < 0 || prefix > max) {
            throw new IllegalArgumentException("invalid trusted proxy CIDR \"" + raw + "\"");
        }
        byte[] masked = bytes.clone();
        int remaining = prefix;
        for (int i = 0; i < masked.length; i++) {
            int bits = Math.min(8, remaining);
            int mask = bits <= 0 ? 0 : 0xff << (8 - bits);
            masked[i] = (byte) (masked[i] & mask);
            remaining -= bits;
        }
        return new Subnet(masked, prefix);
    }

    public boolean trusted(InetAddress address) {
        if (address == null) {
            return false;
        }
        InetAddress normalized = unmap(address);
        for (Subnet subnet : trusted) {
            if (subnet.contains(normalized)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Deterministic precedence when the peer is trusted: CF-Connecting-IP,
     * True-Client-IP, X-Real-IP, Forwarded, X-Forwarded-For. Chain headers are
     * walked from the nearest hop towards the client so leftmost spoofing is
     * ignored.
     */
    public InetAddress resolve(String remoteAddr, Function<String, String> headers) {
        InetAddress peer = parseRemote(remoteAddr);
        if (!trusted(peer)) {
            return peer;
        }
        for (String header : List.of("CF-Connecting-IP", "True-Client-IP", "X-Real-IP")) {
            String value = trimToEmpty(headers.apply(header));
            if (!value.isEmpty()) {
                InetAddress address = parseHost(value);
                if (address == null) {
                    throw new InvalidClientAddressException("invalid " + header + " header");
                }
                return address;
            }
        }
        String forwarded = trimToEmpty(headers.apply("Forwarded"));
        if (!forwarded.isEmpty()) {
            List<InetAddress> chain = parseForwarded(forwarded);
            if (!chain.isEmpty()) {
                return selectFromChain(chain, peer);
            }
        }
        String xff = trimToEmpty(headers.apply("X-Forwarded-For"));
        if (!xff.isEmpty()) {
            List<InetAddress> chain = new ArrayList<>();
            for (String part : xff.split(",")) {
                String candidate = part.trim();
                if (candidate.isEmpty()) {
                    continue;
                }
                InetAddress address = parseHost(candidate);
                if (address == null) {
                    // A malformed hop invalidates the chain; fall back to the peer.
                    return peer;
                }
                chain.add(address);
            }
            if (!chain.isEmpty()) {
                return selectFromChain(chain, peer);
            }
        }
        return peer;
    }

    private InetAddress selectFromChain(List<InetAddress> chain, InetAddress peer) {
        for (int i = chain.size() - 1; i >= 0; i--) {
            if (!trusted(chain.get(i))) {
                return chain.get(i);
            }
        }
        return chain.isEmpty() ? peer : chain.get(0);
    }

    private static List<InetAddress> parseForwarded(String raw) {
        List<InetAddress> out = new ArrayList<>();
        for (String element : raw.split(",")) {
            for (String pair : element.split(";")) {
                int eq = pair.indexOf('=');
                if (eq < 0 || !pair.substring(0, eq).trim().equalsIgnoreCase("for")) {
                    continue;
                }
                String value = pair.substring(eq + 1).trim();
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                InetAddress address = parseHost(value);
                if (address != null) {
                    out.add(address);
                }
            }
        }
        return out;
    }

    private static InetAddress parseRemote(String remoteAddr) {
        String raw = trimToEmpty(remoteAddr);
        InetAddress address = parseHost(raw);
        if (address == null) {
            throw new InvalidClientAddressException("invalid client address");
        }
        return address;
    }

    private static InetAddress parseHost(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        if (value.startsWith("[")) {
            int close = value.indexOf(']');
            if (close > 0) {
                value = value.substring(1, close);
            }
        } else {
            int colon = value.lastIndexOf(':');
            if (colon > 0 && value.indexOf(':') == colon) {
                value = value.substring(0, colon);
            }
        }
        int zone = value.indexOf('%');
        if (zone >= 0) {
            value = value.substring(0, zone);
        }
        InetAddress address = parseIpLiteral(value);
        return address == null ? null : unmap(address);
    }

    private static InetAddress parseIpLiteral(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        boolean looksV4 = value.matches("^\\d{1,3}(\\.\\d{1,3}){3}$");
        boolean looksV6 = value.indexOf(':') >= 0 && value.matches("^[0-9a-fA-F:.]+$");
        if (!looksV4 && !looksV6) {
            return null;
        }
        try {
            return InetAddress.getByName(value);
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    private static InetAddress unmap(InetAddress address) {
        if (address instanceof Inet6Address v6) {
            byte[] bytes = v6.getAddress();
            boolean mapped = true;
            for (int i = 0; i < 10; i++) {
                if (bytes[i] != 0) {
                    mapped = false;
                    break;
                }
            }
            if (mapped && (bytes[10] & 0xff) == 0xff && (bytes[11] & 0xff) == 0xff) {
                try {
                    return Inet4Address.getByAddress(new byte[]{bytes[12], bytes[13], bytes[14], bytes[15]});
                } catch (UnknownHostException ignored) {
                    return address;
                }
            }
        }
        return address;
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static String display(InetAddress address) {
        if (address instanceof Inet6Address v6) {
            InetAddress normalized = unmap(v6);
            if (normalized instanceof Inet4Address v4) {
                return v4.getHostAddress();
            }
            return compressIpv6(v6.getAddress());
        }
        return address.getHostAddress();
    }

    /** Formats hextets like Go's netip.Addr.String (lowercase, longest zero run compressed). */
    static String compressIpv6(byte[] bytes) {
        int[] groups = new int[8];
        for (int i = 0; i < 8; i++) {
            groups[i] = ((bytes[i * 2] & 0xff) << 8) | (bytes[i * 2 + 1] & 0xff);
        }
        int bestStart = -1;
        int bestLength = 0;
        int currentStart = -1;
        int currentLength = 0;
        for (int i = 0; i < 8; i++) {
            if (groups[i] == 0) {
                if (currentStart < 0) {
                    currentStart = i;
                    currentLength = 0;
                }
                currentLength++;
                if (currentLength > bestLength) {
                    bestLength = currentLength;
                    bestStart = currentStart;
                }
            } else {
                currentStart = -1;
                currentLength = 0;
            }
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            if (i == bestStart && bestLength > 1) {
                if (out.isEmpty()) {
                    out.append("::");
                } else {
                    out.append(':');
                }
                i += bestLength - 1;
                continue;
            }
            if (!out.isEmpty() && !out.toString().endsWith("::")) {
                out.append(':');
            }
            out.append(Integer.toHexString(groups[i]));
        }
        return out.toString();
    }
}
