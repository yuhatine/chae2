package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.Recommendation;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.SeriesGrid;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;

/** One recommendation collection. */
@Route("recommendations/:slug")
public class RecommendationView extends MainLayout implements BeforeEnterObserver {

    private final CatalogService catalog;
    private String slug = "home";

    public RecommendationView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        slug = event.getRouteParameters().get("slug").orElse("home");
    }

    @Override
    protected Component buildContent() {
        Div container = Dom.div("container-content", "chae-page");
        Anchor back = new Anchor("/recommendations", Ui.tr("recommendations.backToCollections"));
        back.addClassName("chae-text-link");
        container.add(back);
        try {
            Recommendation recommendation = catalog.recommendations(slug);
            setPageTitle(recommendation.list().name());
            Div header = Dom.div("chae-page-header");
            header.add(Dom.p(Ui.tr("recommendations.collection"), "section-kicker"));
            header.add(Dom.h1(recommendation.list().name(), "page-title"));
            if (recommendation.list().description() != null) {
                header.add(Dom.p(recommendation.list().description(), "chae-muted"));
            }
            container.add(header);
            if (recommendation.items().isEmpty()) {
                container.add(Dom.p(Ui.tr("recommendations.emptyCollection"), "chae-muted"));
            } else {
                container.add(SeriesGrid.of(recommendation.items(), 100));
            }
        } catch (RuntimeException ex) {
            container.add(new ErrorPanel(ex, this::refreshAll));
        }
        return container;
    }
}
