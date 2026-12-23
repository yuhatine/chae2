package cv.yuhatine.chae.ui.support;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.dom.Element;
import java.util.regex.Pattern;

/** Small builders that keep view code readable and always escape user data. */
public final class Dom {

    private static final Pattern IMAGE_PROXY_PATH = Pattern.compile("^/cdn-img/proxy/[A-Za-z0-9_-]{43}$");

    private Dom() {
    }

    public static Div div(String... classes) {
        Div div = new Div();
        if (classes.length > 0) {
            div.addClassNames(classes);
        }
        return div;
    }

    public static Span span(String text, String... classes) {
        Span span = new Span(text == null ? "" : text);
        if (classes.length > 0) {
            span.addClassNames(classes);
        }
        return span;
    }

    public static H1 h1(String text, String... classes) {
        H1 heading = new H1(text == null ? "" : text);
        if (classes.length > 0) {
            heading.addClassNames(classes);
        }
        return heading;
    }

    public static H2 h2(String text, String... classes) {
        H2 heading = new H2(text == null ? "" : text);
        if (classes.length > 0) {
            heading.addClassNames(classes);
        }
        return heading;
    }

    public static H3 h3(String text, String... classes) {
        H3 heading = new H3(text == null ? "" : text);
        if (classes.length > 0) {
            heading.addClassNames(classes);
        }
        return heading;
    }

    public static Paragraph p(String text, String... classes) {
        Paragraph paragraph = new Paragraph(text == null ? "" : text);
        if (classes.length > 0) {
            paragraph.addClassNames(classes);
        }
        return paragraph;
    }

    public static Anchor a(String href, String text, String... classes) {
        Anchor anchor = new Anchor(href, text == null ? "" : text);
        if (classes.length > 0) {
            anchor.addClassNames(classes);
        }
        return anchor;
    }

    public static Anchor link(String href, String... classes) {
        Anchor anchor = new Anchor();
        anchor.setHref(href);
        if (classes.length > 0) {
            anchor.addClassNames(classes);
        }
        return anchor;
    }

    public static boolean isImageProxyPath(String path) {
        return path != null && IMAGE_PROXY_PATH.matcher(path).matches();
    }

    /** Renders a cover frame with a lazy image, or a typographic placeholder. */
    public static Div cover(String src, String title, String alt, boolean eager, String... classes) {
        Div frame = div("cover-frame");
        if (classes.length > 0) {
            frame.addClassNames(classes);
        }
        if (isImageProxyPath(src)) {
            Element image = new Element("img");
            image.setAttribute("src", src);
            image.setAttribute("alt", alt == null ? "" : alt);
            image.setAttribute("width", "400");
            image.setAttribute("height", "600");
            image.setAttribute("loading", eager ? "eager" : "lazy");
            image.setAttribute("fetchpriority", eager ? "high" : "auto");
            image.setAttribute("decoding", "async");
            image.setAttribute("class", "cover-image");
            frame.getElement().appendChild(image);
        } else {
            Span placeholder = span(title == null ? "" : title, "cover-placeholder");
            placeholder.getElement().setAttribute("aria-hidden", "true");
            frame.add(placeholder);
        }
        return frame;
    }

    /** Creates a plain HTML button element with safe text and classes. */
    public static Element button(String text, String... classes) {
        Element button = new Element("button");
        button.setAttribute("type", "button");
        button.setText(text == null ? "" : text);
        if (classes.length > 0) {
            button.setAttribute("class", String.join(" ", classes));
        }
        return button;
    }

    public static Span rawSpan(String text, String... classes) {
        Span span = new Span();
        span.getElement().setText(text == null ? "" : text);
        if (classes.length > 0) {
            span.addClassNames(classes);
        }
        return span;
    }
}
