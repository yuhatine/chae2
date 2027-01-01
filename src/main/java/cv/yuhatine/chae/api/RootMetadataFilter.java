package cv.yuhatine.chae.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Preserves the API contract for clients that explicitly request JSON from
 * GET /, while letting every other client reach the Vaadin home view. In
 * particular, missing and wildcard Accept headers select HTML so social
 * crawlers can read the Open Graph and Twitter Card metadata.
 */
@Component
@Order(7)
public class RootMetadataFilter extends OncePerRequestFilter {

    private final ErrorWriter errors;

    public RootMetadataFilter(ErrorWriter errors) {
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("/".equals(ApiPaths.path(request))) {
            response.addHeader("Vary", "Accept");
        }
        if (!"/".equals(ApiPaths.path(request)) || !ApiPaths.explicitlyPrefersJson(request)
                || ApiPaths.isVaadinRequest(request)) {
            chain.doFilter(request, response);
            return;
        }
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            errors.write(request, response, HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "method_not_allowed", "The requested method is not allowed.");
            return;
        }
        Map<String, Object> routes = new LinkedHashMap<>();
        routes.put("metadata", "/");
        routes.put("api", "/v1");
        routes.put("imageProxy", "/cdn-img/proxy/{hash}");
        routes.put("liveness", "/healthz");
        routes.put("readiness", "/readyz");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("apiVersion", "v1");
        body.put("status", "ok");
        body.put("requestId", RequestIds.of(request));
        body.put("routes", routes);
        errors.writeJson(request, response, HttpServletResponse.SC_OK, body);
    }
}
