package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.RecommendationList;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.PageHeader;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.List;
import java.util.Map;

/** Curated recommendation collections. */
@Route("recommendations")
public class RecommendationsView extends MainLayout {

    private final CatalogService catalog;

    public RecommendationsView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("recommendations.title"));
        Div container = Dom.div("container-content", "chae-page");
        container.add(new PageHeader(Ui.tr("recommendations.title"),
                Ui.tr("recommendations.description")));
        try {
            List<RecommendationList> lists = catalog.recommendationLists();
            if (lists.isEmpty()) {
                Div empty = Dom.div("chae-state-panel", "chae-empty-panel");
                empty.add(Dom.h2(Ui.tr("recommendations.emptyTitle"), "chae-state-title"),
                        Dom.p(Ui.tr("recommendations.emptyBody"), "chae-muted"));
                container.add(empty);
                return container;
            }
            Div listHost = Dom.div("collection-list");
            for (RecommendationList collection : lists) {
                Anchor link = new Anchor("/recommendations/" + collection.slug());
                link.addClassName("collection-row");
                Div body = Dom.div("collection-body");
                H2 name = new H2(collection.name());
                name.addClassName("collection-name");
                body.add(name);
                if (collection.description() != null && !collection.description().isEmpty()) {
                    body.add(new Paragraph(collection.description()));
                }
                link.add(body);
                link.add(Dom.span(Ui.fmt("recommendations.items",
                        Map.of("count", collection.itemCount())), "chae-meta"));
                listHost.add(link);
            }
            container.add(listHost);
        } catch (RuntimeException ex) {
            container.add(new ErrorPanel(ex, this::refreshAll));
        }
        return container;
    }
}
