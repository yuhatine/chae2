package cv.yuhatine.chae.api;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.Series;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dynamic sitemap for search engines: core pages, recommendation collections
 * and currently popular series. Catalog data is cached upstream, so building
 * the sitemap does not add meaningful load; failures degrade to core pages.
 */
@RestController
public class SeoController {

    private static final String SITE = "https://chae.yuhatine.cv";

    private final CatalogService catalog;

    public SeoController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemap() {
        Set<String> urls = new LinkedHashSet<>();
        urls.add(SITE + "/");
        urls.add(SITE + "/search");
        urls.add(SITE + "/popular");
        urls.add(SITE + "/recommendations");
        try {
            catalog.recommendationLists().forEach(list -> {
                if (list.slug() != null && !list.slug().isBlank()) {
                    urls.add(SITE + "/recommendations/" + escape(list.slug()));
                }
            });
        } catch (RuntimeException ignored) {
            // Sitemap still serves core pages when upstream is unavailable.
        }
        try {
            for (Series series : catalog.popular("week", null, 50).items()) {
                if (series.id() != null && !series.id().isBlank()) {
                    urls.add(SITE + "/series/" + escape(series.id()));
                }
            }
        } catch (RuntimeException ignored) {
            // Sitemap still serves core pages when upstream is unavailable.
        }
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\" ")
                .append("xmlns:xhtml=\"http://www.w3.org/1999/xhtml\">\n");
        for (String url : urls) {
            String path = url.substring(SITE.length());
            xml.append("  <url><loc>").append(url).append("</loc>");
            for (String tag : cv.yuhatine.chae.ui.support.Locales.TAGS) {
                xml.append("<xhtml:link rel=\"alternate\" hreflang=\"").append(tag)
                        .append("\" href=\"").append(SITE).append('/').append(tag)
                        .append(path).append("\"/>");
            }
            xml.append("<xhtml:link rel=\"alternate\" hreflang=\"x-default\" href=\"")
                    .append(url).append("\"/></url>\n");
        }
        xml.append("</urlset>\n");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .header("Cache-Control", "public, max-age=3600")
                .body(xml.toString());
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
