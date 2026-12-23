package cv.yuhatine.chae.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cv.yuhatine.chae.infrastructure.security.ClientIpResolver;
import cv.yuhatine.chae.infrastructure.security.InvalidClientAddressException;
import java.util.Map;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class ClientIpResolverTest {

    private static Function<String, String> headers(Map<String, String> map) {
        return key -> map.get(key.toLowerCase());
    }

    @Test
    void untrustedPeerIgnoresForwardingHeaders() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8"));
        String ip = ClientIpResolver.display(resolver.resolve("203.0.113.10:5555",
                headers(Map.of("x-forwarded-for", "1.1.1.1", "cf-connecting-ip", "2.2.2.2"))));
        assertThat(ip).isEqualTo("203.0.113.10");
    }

    @Test
    void trustedPeerUsesHeaderPrecedence() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("127.0.0.1", "10.0.0.0/8"));
        assertThat(ClientIpResolver.display(resolver.resolve("10.0.0.5:1234",
                headers(Map.of("cf-connecting-ip", "198.51.100.1", "x-forwarded-for", "1.1.1.1")))))
                .isEqualTo("198.51.100.1");
        assertThat(ClientIpResolver.display(resolver.resolve("10.0.0.5:1234",
                headers(Map.of("true-client-ip", "198.51.100.2", "x-real-ip", "198.51.100.3")))))
                .isEqualTo("198.51.100.2");
        assertThat(ClientIpResolver.display(resolver.resolve("10.0.0.5:1234",
                headers(Map.of("x-real-ip", "198.51.100.3")))))
                .isEqualTo("198.51.100.3");
    }

    @Test
    void chainWalksFromNearestHopAndIgnoresLeftmostSpoofing() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8", "172.16.0.0/12"));
        String ip = ClientIpResolver.display(resolver.resolve("10.0.0.5:1234",
                headers(Map.of("x-forwarded-for", "6.6.6.6, 203.0.113.7, 172.16.0.9"))));
        assertThat(ip).isEqualTo("203.0.113.7");
    }

    @Test
    void parsesForwardedHeader() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8"));
        String ip = ClientIpResolver.display(resolver.resolve("10.0.0.5:1234",
                headers(Map.of("forwarded", "for=6.6.6.6, for=\"[2001:db8::1]:4711\""))));
        assertThat(ip).isEqualTo("2001:db8::1");
    }

    @Test
    void malformedChainFallsBackToPeer() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8"));
        String ip = ClientIpResolver.display(resolver.resolve("10.0.0.5:1234",
                headers(Map.of("x-forwarded-for", "203.0.113.7, not-an-ip"))));
        assertThat(ip).isEqualTo("10.0.0.5");
    }

    @Test
    void invalidTrustedHeaderIsRejected() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8"));
        assertThatThrownBy(() -> resolver.resolve("10.0.0.5:1234",
                headers(Map.of("cf-connecting-ip", "evil.example"))))
                .isInstanceOf(InvalidClientAddressException.class);
    }

    @Test
    void parsesIpv6PeersAndRejectsBadCidr() {
        ClientIpResolver resolver = new ClientIpResolver(List.of("::1/128"));
        assertThat(ClientIpResolver.display(resolver.resolve("[::1]:5555", headers(Map.of()))))
                .isEqualTo("::1");
        assertThatThrownBy(() -> new ClientIpResolver(List.of("300.1.1.0/24")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
