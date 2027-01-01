package cv.yuhatine.chae.ui;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.shared.communication.PushMode;
import com.vaadin.flow.shared.ui.Transport;
import cv.yuhatine.chae.ui.support.Locales;
import cv.yuhatine.chae.ui.support.Messages;
import jakarta.servlet.http.Cookie;
import java.util.Locale;

/**
 * Vaadin application shell: stylesheet, pre-paint theme script, server push,
 * and the SEO/GEO head (meta, Open Graph, Twitter Card, JSON-LD, hreflang)
 * present in the initial HTML served to crawlers. All SEO text follows the
 * language the user set: the NEXT_LOCALE cookie wins, then Accept-Language,
 * then the default locale.
 */
@StyleSheet("/chae/chae.css")
@Inline("META-INF/resources/chae/theme-init.js")
@Push(value = PushMode.AUTOMATIC, transport = Transport.WEBSOCKET_XHR)
public class ChaeAppShell implements AppShellConfigurator {

    static final String SITE = "https://chae.yuhatine.cv";

    /** Language for this request: cookie set by the UI, else Accept-Language. */
    static String requestTag() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request instanceof VaadinServletRequest servletRequest) {
            var http = servletRequest.getHttpServletRequest();
            String cookieValue = null;
            if (http.getCookies() != null) {
                for (Cookie cookie : http.getCookies()) {
                    if (Locales.COOKIE.equals(cookie.getName())) {
                        cookieValue = cookie.getValue();
                        break;
                    }
                }
            }
            return Locales.negotiate(cookieValue, http.getHeader("Accept-Language"));
        }
        return Locales.DEFAULT;
    }

    private static String ogLocale(String tag) {
        return tag.replace('-', '_');
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String jsonLd(String tag, String title, String description) {
        return """
                {
                  "@context": "https://schema.org",
                  "@graph": [
                    {
                      "@type": "WebSite",
                      "@id": "%1$s/#website",
                      "url": "%1$s/",
                      "name": "Chae",
                      "alternateName": "%3$s",
                      "description": "%4$s",
                      "inLanguage": "%2$s",
                      "publisher": { "@id": "%1$s/#organization" },
                      "potentialAction": {
                        "@type": "SearchAction",
                        "target": {
                          "@type": "EntryPoint",
                          "urlTemplate": "%1$s/search?q={search_term_string}"
                        },
                        "query-input": "required name=search_term_string"
                      }
                    },
                    {
                      "@type": "Organization",
                      "@id": "%1$s/#organization",
                      "name": "Chae",
                      "url": "%1$s/",
                      "logo": {
                        "@type": "ImageObject",
                        "url": "%1$s/chae/icon-512.png",
                        "width": 512,
                        "height": 512
                      },
                      "image": "%1$s/chae/og-image.png",
                      "description": "%4$s"
                    },
                    {
                      "@type": "WebApplication",
                      "name": "Chae",
                      "url": "%1$s/",
                      "applicationCategory": "EntertainmentApplication",
                      "operatingSystem": "Web",
                      "browserRequirements": "Requires JavaScript",
                      "inLanguage": "%2$s",
                      "offers": { "@type": "Offer", "price": "0", "priceCurrency": "IDR" },
                      "description": "%4$s"
                    }
                  ]
                }
                """.formatted(SITE, tag, jsonEscape(title), jsonEscape(description));
    }

    @Override
    public void configurePage(AppShellSettings settings) {
        String tag = requestTag();
        Locale locale = Locales.toLocale(tag);
        Messages messages = Messages.get();
        String title = messages.text(locale, "seo.title");
        String description = messages.text(locale, "seo.description");
        String keywords = messages.text(locale, "seo.keywords");
        String imageAlt = messages.text(locale, "seo.imageAlt");

        settings.setPageTitle(title);
        settings.addMetaTag("description", description);
        settings.addMetaTag("robots", "index, follow, max-image-preview:large, max-snippet:-1");
        settings.addMetaTag("theme-color", "#101010");
        settings.addMetaTag("application-name", "Chae");
        settings.addMetaTag("apple-mobile-web-app-capable", "yes");
        settings.addMetaTag("apple-mobile-web-app-title", "Chae");
        settings.addMetaTag("apple-mobile-web-app-status-bar-style", "default");
        settings.addMetaTag("mobile-web-app-capable", "yes");
        settings.addMetaTag("author", "Chae");
        settings.addMetaTag("keywords", keywords);
        settings.addLink("canonical", SITE + "/");
        // hreflang alternates: locale-prefixed URLs set the language cookie
        // and redirect to the canonical route (LocalePathFilter).
        StringBuilder head = new StringBuilder();
        head.append("<script>document.documentElement.lang=\"").append(tag).append("\";</script>");
        for (String alternate : Locales.TAGS) {
            head.append("<link rel=\"alternate\" hreflang=\"").append(alternate)
                    .append("\" href=\"").append(SITE).append('/').append(alternate).append("/\">");
        }
        head.append("<link rel=\"alternate\" hreflang=\"x-default\" href=\"")
                .append(SITE).append("/\">");
        settings.addInlineWithContents(Inline.Position.APPEND, head.toString(), Inline.Wrapping.NONE);
        settings.addLink("icon", "/favicon.svg");
        settings.addLink("icon", "/chae/icon-32.png");
        settings.addLink("apple-touch-icon", "/chae/icon-180.png");
        settings.addLink("manifest", "/manifest.webmanifest");
        // Open Graph uses property=, Twitter uses name=; emit both correctly.
        StringBuilder social = new StringBuilder();
        java.util.function.BiConsumer<String, String> og = (property, content) ->
                social.append("<meta property=\"").append(property).append("\" content=\"")
                        .append(content.replace("&", "&amp;").replace("\"", "&quot;"))
                        .append("\">");
        og.accept("og:type", "website");
        og.accept("og:site_name", "Chae");
        og.accept("og:locale", ogLocale(tag));
        for (String alternate : Locales.TAGS) {
            if (!alternate.equals(tag)) {
                og.accept("og:locale:alternate", ogLocale(alternate));
            }
        }
        og.accept("og:title", title);
        og.accept("og:description", description);
        og.accept("og:url", SITE + "/");
        og.accept("og:image", SITE + "/chae/og-image.png");
        og.accept("og:image:width", "1200");
        og.accept("og:image:height", "630");
        og.accept("og:image:alt", imageAlt);
        settings.addInlineWithContents(Inline.Position.APPEND, social.toString(), Inline.Wrapping.NONE);
        settings.addMetaTag("twitter:card", "summary_large_image");
        settings.addMetaTag("twitter:title", title);
        settings.addMetaTag("twitter:description", description);
        settings.addMetaTag("twitter:image", SITE + "/chae/og-image.png");
        settings.addMetaTag("twitter:image:alt", imageAlt);
        settings.addInlineWithContents(Inline.Position.APPEND,
                "<script type=\"application/ld+json\">" + jsonLd(tag, title, description) + "</script>",
                Inline.Wrapping.NONE);
    }
}
