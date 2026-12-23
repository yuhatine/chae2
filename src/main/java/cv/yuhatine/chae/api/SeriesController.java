package cv.yuhatine.chae.api;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.ChapterList;
import cv.yuhatine.chae.domain.Reviews;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.domain.SimilarSeries;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Series detail, similar series, reviews and chapters. */
@RestController
@RequestMapping("/v1/series")
public class SeriesController {

    private final CatalogService catalog;

    public SeriesController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}")
    public ApiEnvelope.Success detail(@PathVariable("id") String id) {
        Series series = catalog.detail(id);
        return ApiEnvelope.success(series);
    }

    @GetMapping("/{id}/similar")
    public ApiEnvelope.Success similar(@PathVariable("id") String id) {
        SimilarSeries similar = catalog.similar(id);
        return ApiEnvelope.success(similar);
    }

    @GetMapping("/{id}/reviews")
    public ApiEnvelope.Success reviews(HttpServletRequest request, @PathVariable("id") String id) {
        String cursor = request.getParameter("cursor");
        int limit = QueryParser.intQuery(request, "limit", 10);
        Reviews reviews = catalog.reviews(id, cursor, limit);
        return ApiEnvelope.success(reviews);
    }

    @GetMapping("/{id}/chapters")
    public ApiEnvelope.Success chapters(HttpServletRequest request, @PathVariable("id") String id) {
        String cursor = request.getParameter("cursor");
        int limit = QueryParser.intQuery(request, "limit", 0);
        String sortOrder = request.getParameter("sort_order");
        if (sortOrder == null || sortOrder.isEmpty()) {
            sortOrder = request.getParameter("order");
        }
        if (sortOrder == null || sortOrder.isEmpty()) {
            sortOrder = "desc";
        }
        boolean all = false;
        String allParam = request.getParameter("all");
        if (allParam != null && (allParam.equals("1") || allParam.equals("true")
                || allParam.equals("yes") || allParam.equals("on"))) {
            all = true;
        }
        ChapterList chapters = catalog.chapters(id, cursor, limit, sortOrder, all);
        return ApiEnvelope.success(chapters);
    }
}
