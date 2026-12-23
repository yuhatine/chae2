package cv.yuhatine.chae.api;

import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.infrastructure.proxy.ProxyPool;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Liveness and readiness probes. Root metadata is served by RootMetadataFilter. */
@RestController
public class MetaController {

    private final ProxyPool pool;
    private final CatalogService catalog;

    public MetaController(ProxyPool pool, CatalogService catalog) {
        this.pool = pool;
        this.catalog = catalog;
    }

    @GetMapping("/healthz")
    public Map<String, Object> liveness() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("status", "live");
        return body;
    }

    @GetMapping("/readyz")
    public ResponseEntity<Map<String, Object>> readiness() {
        Map<String, Object> body = new LinkedHashMap<>();
        if (!pool.ready()) {
            body.put("ok", false);
            body.put("status", "not_ready");
            body.put("reason", "no healthy outbound proxy");
            return ResponseEntity.status(503).body(body);
        }
        if (!catalog.upstream().ready()) {
            body.put("ok", false);
            body.put("status", "not_ready");
            body.put("reason", "upstream circuit open");
            return ResponseEntity.status(503).body(body);
        }
        body.put("ok", true);
        body.put("status", "ready");
        return ResponseEntity.ok(body);
    }
}
