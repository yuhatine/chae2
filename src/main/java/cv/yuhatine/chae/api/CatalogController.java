package cv.yuhatine.chae.api;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.FilterOptions;
import cv.yuhatine.chae.domain.Home;
import cv.yuhatine.chae.domain.PopularList;
import cv.yuhatine.chae.domain.Recommendation;
import cv.yuhatine.chae.domain.RecommendationList;
import cv.yuhatine.chae.domain.SeriesList;
import cv.yuhatine.chae.domain.TaxonomyList;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamParams;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Discovery, catalog, taxonomy and filter endpoints. */
@RestController
@RequestMapping("/v1")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/home")
    public ApiEnvelope.Success home(HttpServletRequest request) {
        int limit = QueryParser.intQuery(request, "limit", 10);
        Home home = catalog.home(limit);
        return ApiEnvelope.success(home);
    }

    @GetMapping("/series")
    public ApiEnvelope.Success series(HttpServletRequest request) {
        UpstreamParams.ListOptions options = QueryParser.listQuery(request);
        SeriesList list = catalog.list(options);
        return ApiEnvelope.success(list);
    }

    @GetMapping("/series/latest")
    public ApiEnvelope.Success latest(HttpServletRequest request) {
        UpstreamParams.ListOptions options = QueryParser.listQuery(request);
        if (options.sort() == null || options.sort().isEmpty()) {
            options = UpstreamParams.ListOptions.builder()
                    .q(options.q()).type(options.type()).status(options.status()).format(options.format())
                    .subformat(options.subformat()).genre(options.genre()).theme(options.theme())
                    .author(options.author()).artist(options.artist()).minChapters(options.minChapters())
                    .sort("latest").sortOrder(options.sortOrder()).page(options.page())
                    .offset(options.offset()).limit(options.limit()).build();
        }
        return ApiEnvelope.success(catalog.list(options));
    }

    @GetMapping("/series/new")
    public ApiEnvelope.Success newSeries(HttpServletRequest request) {
        UpstreamParams.ListOptions options = QueryParser.listQuery(request);
        if (options.sort() == null || options.sort().isEmpty()) {
            options = UpstreamParams.ListOptions.builder()
                    .q(options.q()).type(options.type()).status(options.status()).format(options.format())
                    .subformat(options.subformat()).genre(options.genre()).theme(options.theme())
                    .author(options.author()).artist(options.artist()).minChapters(options.minChapters())
                    .sort("new_manga").sortOrder(options.sortOrder()).page(options.page())
                    .offset(options.offset()).limit(options.limit()).build();
        }
        return ApiEnvelope.success(catalog.list(options));
    }

    @GetMapping("/series/popular")
    public ApiEnvelope.Success popular(HttpServletRequest request) {
        String period = request.getParameter("period");
        String cursor = request.getParameter("cursor");
        int limit = QueryParser.intQuery(request, "limit", 0);
        PopularList popular = catalog.popular(period, cursor, limit);
        return ApiEnvelope.success(popular);
    }

    @GetMapping("/series/recommendations/lists")
    public ApiEnvelope.Success recommendationLists() {
        List<RecommendationList> lists = catalog.recommendationLists();
        return ApiEnvelope.success(lists);
    }

    @GetMapping("/series/recommendations/{slug}")
    public ApiEnvelope.Success recommendation(@PathVariable("slug") String slug) {
        Recommendation recommendation = catalog.recommendations(slug);
        return ApiEnvelope.success(recommendation);
    }

    @GetMapping("/taxonomies/{type}")
    public ApiEnvelope.Success taxonomies(HttpServletRequest request, @PathVariable("type") String type) {
        int limit = QueryParser.intQuery(request, "limit", 0);
        int offset = QueryParser.intQuery(request, "offset", 0);
        TaxonomyList list = catalog.taxonomies(type, limit, offset);
        return ApiEnvelope.success(list);
    }

    @GetMapping("/filters")
    public ApiEnvelope.Success filters() {
        FilterOptions options = catalog.filters();
        return ApiEnvelope.success(options);
    }
}
