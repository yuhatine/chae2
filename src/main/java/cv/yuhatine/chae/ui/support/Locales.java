package cv.yuhatine.chae.ui.support;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.VaadinServletRequest;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Supported locales, negotiation and the NEXT_LOCALE cookie compatible with the old app. */
public final class Locales {

    public static final List<String> TAGS = List.of("en-US", "id-ID", "ja-JP", "es-ES");
    public static final String DEFAULT = "en-US";
    public static final String COOKIE = "NEXT_LOCALE";
    public static final String SESSION_KEY = "chae.locale";
    public static final Map<String, String> NAMES = Map.of(
            "en-US", "English",
            "id-ID", "Bahasa Indonesia",
            "ja-JP", "日本語",
            "es-ES", "Español");

    private Locales() {
    }

    public static String normalize(String tag) {
        if (tag == null) {
            return DEFAULT;
        }
        String value = tag.trim().replace('_', '-');
        for (String supported : TAGS) {
            if (supported.equalsIgnoreCase(value)) {
                return supported;
            }
        }
        int dash = value.indexOf('-');
        String language = (dash >= 0 ? value.substring(0, dash) : value).toLowerCase(Locale.ROOT);
        for (String supported : TAGS) {
            if (supported.toLowerCase(Locale.ROOT).startsWith(language + "-")) {
                return supported;
            }
        }
        return DEFAULT;
    }

    public static Locale toLocale(String tag) {
        return Locale.forLanguageTag(normalize(tag));
    }

    public static String tag(Locale locale) {
        return locale == null ? DEFAULT : normalize(locale.toLanguageTag());
    }

    public static String negotiate(String cookie, String acceptLanguage) {
        if (cookie != null && TAGS.contains(normalize(cookie))) {
            return normalize(cookie);
        }
        if (acceptLanguage != null && !acceptLanguage.isBlank()) {
            for (String part : acceptLanguage.split(",")) {
                String value = part.split(";")[0].trim();
                if (!value.isEmpty() && !value.equals("*")) {
                    String normalized = normalize(value);
                    if (!normalized.equals(DEFAULT) || value.toLowerCase(Locale.ROOT).startsWith("en")) {
                        return normalized;
                    }
                }
            }
        }
        return DEFAULT;
    }

    public static Locale current() {
        UI ui = UI.getCurrent();
        if (ui != null && ui.getLocale() != null) {
            return ui.getLocale();
        }
        String stored = sessionLocale();
        return stored == null ? toLocale(DEFAULT) : toLocale(stored);
    }

    public static String currentTag() {
        return tag(current());
    }

    public static void set(String tag) {
        String normalized = normalize(tag);
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_KEY, normalized);
        }
        VaadinRequest currentRequest = VaadinService.getCurrentRequest();
        if (currentRequest instanceof VaadinServletRequest servletRequest) {
            servletRequest.getHttpServletRequest().getSession(true).setAttribute(SESSION_KEY, normalized);
        }
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.setLocale(toLocale(normalized));
        }
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response != null) {
            Cookie cookie = new Cookie(COOKIE, normalized);
            cookie.setPath("/");
            cookie.setMaxAge(60 * 60 * 24 * 365);
            cookie.setHttpOnly(false);
            cookie.setAttribute("SameSite", "Lax");
            response.addCookie(cookie);
        }
    }

    public static String sessionLocale() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            Object stored = session.getAttribute(SESSION_KEY);
            if (stored instanceof String tag) {
                return tag;
            }
        }
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request instanceof VaadinServletRequest servletRequest) {
            var httpSession = servletRequest.getHttpServletRequest().getSession(false);
            if (httpSession != null) {
                Object stored = httpSession.getAttribute(SESSION_KEY);
                if (stored instanceof String tag) {
                    return tag;
                }
            }
        }
        return null;
    }

    public static void storeSessionLocale(String tag) {
        String normalized = normalize(tag);
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_KEY, normalized);
        }
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.setLocale(toLocale(normalized));
        }
    }

    /** Stores the locale in the servlet session before Vaadin has created its session. */
    public static void storeHttpSessionLocale(jakarta.servlet.http.HttpServletRequest request, String tag) {
        request.getSession(true).setAttribute(SESSION_KEY, normalize(tag));
    }

    /** Returns the path without a leading supported locale segment, or empty when absent. */
    public static java.util.Optional<String> stripLocalePrefix(String path) {
        if (path == null) {
            return java.util.Optional.empty();
        }
        for (String tag : TAGS) {
            if (path.equals("/" + tag)) {
                return java.util.Optional.of("/");
            }
            if (path.startsWith("/" + tag + "/")) {
                return java.util.Optional.of(path.substring(tag.length() + 1));
            }
        }
        return java.util.Optional.empty();
    }
}
