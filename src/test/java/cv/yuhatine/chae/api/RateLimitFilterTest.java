package cv.yuhatine.chae.api;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.infrastructure.security.ClientIpResolver;
import cv.yuhatine.chae.infrastructure.security.RateLimiter;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

class RateLimitFilterTest {

    @Test
    void enforcesQuotaWithTrustedProxyResolution() throws Exception {
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(1), 100);
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8"));
        RateLimitFilter filter = new RateLimitFilter(resolver, limiter, new ErrorWriter(new ObjectMapper()));

        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v1/home");
            request.setRemoteAddr("10.0.0.2");
            request.addHeader("X-Forwarded-For", "203.0.113.10");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(request, response, chain);
            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(response.getHeader("X-RateLimit-Remaining")).isEqualTo(Integer.toString(2 - i));
        }

        MockHttpServletRequest blocked = new MockHttpServletRequest("GET", "/v1/home");
        blocked.setRemoteAddr("10.0.0.2");
        blocked.addHeader("X-Forwarded-For", "203.0.113.10");
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
        filter.doFilter(blocked, blockedResponse, new MockFilterChain());
        assertThat(blockedResponse.getStatus()).isEqualTo(429);
        assertThat(blockedResponse.getHeader("Retry-After")).isNotNull();
        assertThat(blockedResponse.getContentAsString()).contains("\"code\":\"rate_limited\"");

        // Spoofing a different forwarding header from the same real client does
        // not reset the quota because the peer is trusted and the header is read
        // in precedence order; an untrusted peer is identified by its peer IP.
        MockHttpServletRequest untrusted = new MockHttpServletRequest("GET", "/v1/home");
        untrusted.setRemoteAddr("198.51.100.7");
        untrusted.addHeader("X-Forwarded-For", "1.2.3.4");
        MockHttpServletResponse untrustedResponse = new MockHttpServletResponse();
        filter.doFilter(untrusted, untrustedResponse, new MockFilterChain());
        assertThat(untrustedResponse.getStatus()).isEqualTo(200);
        assertThat(untrustedResponse.getHeader("X-RateLimit-Remaining")).isEqualTo("2");
    }

    @Test
    void invalidClientAddressReturnsBadRequest() throws Exception {
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(1), 100);
        ClientIpResolver resolver = new ClientIpResolver(List.of("10.0.0.0/8"));
        RateLimitFilter filter = new RateLimitFilter(resolver, limiter, new ErrorWriter(new ObjectMapper()));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v1/home");
        request.setRemoteAddr("10.0.0.2");
        request.addHeader("CF-Connecting-IP", "evil.example");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("\"code\":\"invalid_client_address\"");
    }

    @Test
    void vaadinUiTrafficIsNotSubjectToApiQuota() throws Exception {
        RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(1), 100);
        ClientIpResolver resolver = new ClientIpResolver(List.of());
        RateLimitFilter filter = new RateLimitFilter(resolver, limiter, new ErrorWriter(new ObjectMapper()));
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/library");
            request.addHeader("Accept", "text/html");
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(200);
        }
    }
}
