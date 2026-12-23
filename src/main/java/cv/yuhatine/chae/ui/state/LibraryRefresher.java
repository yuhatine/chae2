package cv.yuhatine.chae.ui.state;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Refreshes saved comics through the shared CatalogService (no loopback HTTP). */
@Component
public class LibraryRefresher {

    public record Result(String mode, long runAt, int updatedCount, int failedCount,
            List<LibraryRecord> records) {
    }

    private final CatalogService catalog;

    public LibraryRefresher(CatalogService catalog) {
        this.catalog = catalog;
    }

    public Result refresh(List<LibraryRecord> records) {
        long now = System.currentTimeMillis();
        List<LibraryRecord> results = new ArrayList<>();
        int updated = 0;
        int failed = 0;
        for (LibraryRecord record : records) {
            try {
                Series series = catalog.detail(record.id());
                results.add(record.mergeRefresh(series, now));
                updated++;
            } catch (UpstreamException ex) {
                results.add(record.markChecked(ex.getMessage(), now));
                failed++;
            } catch (RuntimeException ex) {
                results.add(record.markChecked("refresh failed", now));
                failed++;
            }
        }
        String mode;
        if (failed == 0) {
            mode = "ok";
        } else if (failed < records.size()) {
            mode = "partial";
        } else {
            mode = "error";
        }
        return new Result(mode, now, updated, failed, results);
    }
}
