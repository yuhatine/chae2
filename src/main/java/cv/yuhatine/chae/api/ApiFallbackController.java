package cv.yuhatine.chae.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Guarantees that unknown API paths return the JSON error envelope instead of
 * being forwarded to the Vaadin UI servlet. Specific controller mappings win
 * over these least-specific patterns. A known path reached with an unsupported
 * method still returns 405 rather than 404.
 */
@RestController
public class ApiFallbackController {

    private static final List<Pattern> KNOWN_V1_PATHS = List.of(
            Pattern.compile("^/v1/home$"),
            Pattern.compile("^/v1/series$"),
            Pattern.compile("^/v1/series/latest$"),
            Pattern.compile("^/v1/series/new$"),
            Pattern.compile("^/v1/series/popular$"),
            Pattern.compile("^/v1/series/recommendations/lists$"),
            Pattern.compile("^/v1/series/recommendations/[^/]+$"),
            Pattern.compile("^/v1/taxonomies/[^/]+$"),
            Pattern.compile("^/v1/filters$"),
            Pattern.compile("^/v1/series/[^/]+$"),
            Pattern.compile("^/v1/series/[^/]+/similar$"),
            Pattern.compile("^/v1/series/[^/]+/reviews$"),
            Pattern.compile("^/v1/series/[^/]+/chapters$"),
            Pattern.compile("^/v1/chapters/[^/]+$"),
            Pattern.compile("^/cdn-img/proxy/[^/]+$"));

    @RequestMapping({"/v1/**", "/cdn-img/**"})
    public ResponseEntity<ApiEnvelope.ErrorResponse> unknown(HttpServletRequest request) {
        String path = request.getRequestURI();
        String requestId = RequestIds.of(request);
        if (knownPath(path)) {
            return ResponseEntity.status(405).body(new ApiEnvelope.ErrorResponse(false,
                    requestId.isEmpty() ? null : requestId,
                    new ApiEnvelope.ErrorPayload("method_not_allowed",
                            "The requested method is not allowed.")));
        }
        return ResponseEntity.status(404).body(new ApiEnvelope.ErrorResponse(false,
                requestId.isEmpty() ? null : requestId,
                new ApiEnvelope.ErrorPayload("not_found", "The requested route was not found.")));
    }

    private static boolean knownPath(String path) {
        if (path == null) {
            return false;
        }
        for (Pattern pattern : KNOWN_V1_PATHS) {
            if (pattern.matcher(path).matches()) {
                return true;
            }
        }
        return false;
    }
}
