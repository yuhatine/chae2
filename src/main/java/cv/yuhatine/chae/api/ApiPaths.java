package cv.yuhatine.chae.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;

/** Identifies requests that belong to the REST API surface inside the unified app. */
public final class ApiPaths {

    private ApiPaths() {
    }

    public static boolean prefersHtml(HttpServletRequest request) {
        return !explicitlyPrefersJson(request);
    }

    /**
     * Returns true only when the client explicitly asks for JSON and does not
     * give HTML (directly or through a wildcard) a higher quality value.
     * Missing, empty and wildcard-only Accept headers therefore select HTML,
     * which is essential for social-media crawlers that fetch the root page
     * without an HTML-specific Accept header.
     */
    public static boolean explicitlyPrefersJson(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        if (accept == null || accept.isBlank()) {
            return false;
        }

        double jsonQuality = -1;
        double htmlQuality = -1;
        for (String part : accept.split(",")) {
            String[] pieces = part.trim().split(";");
            if (pieces.length == 0) {
                continue;
            }
            String mediaType = pieces[0].trim().toLowerCase(Locale.ROOT);
            double quality = quality(pieces);
            if (quality < 0) {
                continue;
            }
            if (mediaType.equals("application/json")) {
                jsonQuality = Math.max(jsonQuality, quality);
            }
            if (mediaType.equals("text/html") || mediaType.equals("text/*")
                    || mediaType.equals("*/*")) {
                htmlQuality = Math.max(htmlQuality, quality);
            }
        }
        return jsonQuality > 0 && jsonQuality >= htmlQuality;
    }

    private static double quality(String[] pieces) {
        double quality = 1;
        for (int i = 1; i < pieces.length; i++) {
            String parameter = pieces[i].trim().toLowerCase(Locale.ROOT);
            if (parameter.startsWith("q=")) {
                try {
                    quality = Double.parseDouble(parameter.substring(2));
                } catch (NumberFormatException ex) {
                    return -1;
                }
            }
        }
        return quality >= 0 && quality <= 1 ? quality : -1;
    }

    public static boolean isVaadinRequest(HttpServletRequest request) {
        if (request.getParameter("v-r") != null || request.getParameter("v-browserDetails") != null) {
            return true;
        }
        String path = path(request);
        if (path.startsWith("/VAADIN/") || path.startsWith("/vaadinServlet/")
                || path.startsWith("/vaadin/")) {
            return true;
        }
        return "websocket".equalsIgnoreCase(request.getHeader("Upgrade"));
    }

    public static boolean isApiSurface(HttpServletRequest request) {
        if (isVaadinRequest(request)) {
            return false;
        }
        String path = path(request);
        if (path.startsWith("/v1/") || path.equals("/v1")) {
            return true;
        }
        if (path.startsWith("/cdn-img/")) {
            return true;
        }
        if (path.equals("/healthz") || path.equals("/readyz")) {
            return true;
        }
        return path.equals("/") && explicitlyPrefersJson(request);
    }

    public static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri == null || uri.isEmpty() ? "/" : uri;
    }
}
