package cv.yuhatine.chae.api;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.ChapterDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Chapter detail with validated page image references. */
@RestController
@RequestMapping("/v1/chapters")
public class ChapterController {

    private final CatalogService catalog;

    public ChapterController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}")
    public ApiEnvelope.Success chapter(@PathVariable("id") String id) {
        ChapterDetail chapter = catalog.chapter(id);
        return ApiEnvelope.success(chapter);
    }
}
