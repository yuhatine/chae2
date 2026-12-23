package cv.yuhatine.chae.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;

/** Identifies requests that belong to the REST API surface inside the unified app. */
public final class ApiPaths {

    private ApiPaths() {
    }

    public static boolean prefersHtml(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        if (accept == null || accept.isEmpty()) {
            return false;
        }
        String lower = accept.toLowerCase(Locale.ROOT);
        int html = lower.indexOf("text/html");
        if (html < 0) {
            return false;
        }
        int json = lower.indexOf("application/json");
        if (json >= 0 && json < html) {
            return false;
        }
        return true;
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
        return path.equals("/") && !prefersHtml(request);
    }

    public static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri == null || uri.isEmpty() ? "/" : uri;
    }
}
