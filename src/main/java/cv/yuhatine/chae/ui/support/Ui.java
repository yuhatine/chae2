package cv.yuhatine.chae.ui.support;

import cv.yuhatine.chae.api.OverloadedException;
import cv.yuhatine.chae.infrastructure.images.ImageError;
import cv.yuhatine.chae.infrastructure.images.ImageException;
import cv.yuhatine.chae.infrastructure.proxy.ProxyException;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinService;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Map;

/** Localization, formatting and error classification helpers for views. */
public final class Ui {

    private Ui() {
    }

    public static Locale locale() {
        return Locales.current();
    }

    public static String tr(String key) {
        return Messages.get().text(locale(), key);
    }

    public static String fmt(String key, Map<String, ?> args) {
        return Messages.get().format(locale(), key, args);
    }

    public static String fmt(String key, Object... args) {
        return Messages.get().format(locale(), key, args);
    }

    public static String formatDate(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            Instant instant;
            try {
                instant = OffsetDateTime.parse(iso).toInstant();
            } catch (RuntimeException ex) {
                instant = Instant.parse(iso);
            }
            return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    .withLocale(locale())
                    .withZone(ZoneOffset.UTC)
                    .format(instant);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    public static String formatTime(long epochMillis) {
        return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                .withLocale(locale())
                .withZone(ZoneOffset.UTC)
                .format(Instant.ofEpochMilli(epochMillis));
    }

    public static String formatNumber(Number value) {
        if (value == null) {
            return "";
        }
        return NumberFormat.getNumberInstance(locale()).format(value);
    }

    public static String errorPrefix(Throwable error) {
        if (error instanceof UpstreamException upstream) {
            return switch (upstream.kind()) {
                case NOT_FOUND -> "notFound";
                case INVALID_QUERY, INVALID_ID -> "invalid";
                case CIRCUIT_OPEN, UPSTREAM, SCHEMA -> "upstream";
            };
        }
        if (error instanceof ProxyException) {
            return "upstream";
        }
        if (error instanceof ImageException image) {
            if (image.kind() == ImageError.UNKNOWN_HASH) {
                return "notFound";
            }
            if (image.kind() == ImageError.MALFORMED_HASH) {
                return "invalid";
            }
            return "upstream";
        }
        if (error instanceof OverloadedException) {
            return "upstream";
        }
        return "error";
    }

    public static String errorTitle(Throwable error) {
        return tr("errors." + errorPrefix(error) + "Title");
    }

    public static String errorBody(Throwable error) {
        return tr("errors." + errorPrefix(error) + "Body");
    }

    public static String chapterLabel(Object number) {
        if (number == null) {
            return tr("series.chapterUntitled");
        }
        return fmt("series.chapterLabel", Map.of("number", String.valueOf(number)));
    }

    public static String readerChapterLabel(Object number) {
        if (number == null) {
            return tr("reader.chapterUntitled");
        }
        return fmt("reader.chapter", Map.of("number", String.valueOf(number)));
    }

    public static <T> T bean(Class<T> type) {
        VaadinService service = VaadinService.getCurrent();
        if (service == null) {
            return null;
        }
        return service.getInstantiator().getOrCreate(type);
    }

    public static void runOnUi(Runnable runnable) {
        UI ui = UI.getCurrent();
        if (ui == null) {
            runnable.run();
            return;
        }
        ui.access(() -> runnable.run());
    }
}
