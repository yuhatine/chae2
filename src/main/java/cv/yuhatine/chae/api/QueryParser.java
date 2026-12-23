package cv.yuhatine.chae.api;

import cv.yuhatine.chae.infrastructure.upstream.UpstreamError;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamParams;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

/** Strict query parameter parsing with the legacy error messages. */
public final class QueryParser {

    private QueryParser() {
    }

    public static int intQuery(HttpServletRequest request, String key, int fallback) {
        return parseInt(request.getParameter(key), key, fallback);
    }

    public static int parseInt(String raw, String key, int fallback) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return fallback;
        }
        if (value.length() > 12) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY, key + " is too long");
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new UpstreamException(UpstreamError.INVALID_QUERY, key + " must be a number");
        }
    }

    public static Integer intQueryPointer(HttpServletRequest request, String key) {
        String raw = request.getParameter(key);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        return intQuery(request, key, 0);
    }

    public static List<String> multiQuery(HttpServletRequest request, String... keys) {
        List<String> out = new ArrayList<>();
        for (String key : keys) {
            String[] values = request.getParameterValues(key);
            if (values != null) {
                out.addAll(List.of(values));
            }
        }
        return out;
    }

    public static UpstreamParams.ListOptions listQuery(HttpServletRequest request) {
        int limit = intQuery(request, "limit", 0);
        Integer page = intQueryPointer(request, "page");
        Integer offset = intQueryPointer(request, "offset");
        Integer minChapters = intQueryPointer(request, "min_chapters");
        if (minChapters == null) {
            minChapters = intQueryPointer(request, "min");
        }
        String sortOrder = request.getParameter("sort_order");
        if (sortOrder == null || sortOrder.isEmpty()) {
            sortOrder = request.getParameter("order");
        }
        return UpstreamParams.ListOptions.builder()
                .q(request.getParameter("q"))
                .type(request.getParameter("type"))
                .status(request.getParameter("status"))
                .format(request.getParameter("format"))
                .subformat(multiQuery(request, "subformat", "subformats"))
                .genre(multiQuery(request, "genre", "genres"))
                .theme(multiQuery(request, "theme", "themes"))
                .author(multiQuery(request, "author", "authors"))
                .artist(multiQuery(request, "artist", "artists"))
                .minChapters(minChapters)
                .sort(request.getParameter("sort"))
                .sortOrder(sortOrder)
                .page(page)
                .offset(offset)
                .limit(limit)
                .build();
    }
}
