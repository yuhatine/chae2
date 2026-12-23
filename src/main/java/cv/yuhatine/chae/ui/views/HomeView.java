package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.Home;
import cv.yuhatine.chae.domain.RecommendationList;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.EmptyPanel;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.PageHeader;
import cv.yuhatine.chae.ui.components.SectionHeading;
import cv.yuhatine.chae.ui.components.SeriesCard;
import cv.yuhatine.chae.ui.components.SeriesGrid;
import cv.yuhatine.chae.ui.components.SeriesRow;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Discover view: hero, recommendations, popular today, projects and latest updates. */
@Route("")
public class HomeView extends MainLayout {

    private final CatalogService catalog;

    public HomeView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("home.title"));
        Div container = Dom.div("container-content", "chae-page");
        container.add(new PageHeader(Ui.tr("home.title"), Ui.tr("home.intro")));
        try {
            Home home = catalog.home(10);
            List<RecommendationList> collections = List.of();
            try {
                collections = catalog.recommendationLists();
            } catch (RuntimeException ignored) {
                collections = List.of();
            }

            if (home.hero() == null || home.hero().isEmpty()) {
                container.add(new EmptyPanel(Ui.tr("home.emptyHero"), Ui.tr("home.intro"),
                        "/search", Ui.tr("home.browseCatalog")));
            } else {
                container.add(buildHero(home.hero()));
            }
            container.add(discoveryGrid(Ui.tr("home.recommendations"), home.recommendations(),
                    collections.isEmpty() ? null : "/recommendations",
                    collections.isEmpty() ? null : Ui.tr("home.viewCollections")));
            container.add(buildPopular(home.popularDaily()));
            container.add(discoveryGrid(Ui.tr("home.projects"), home.projects(), null, null));
            container.add(buildLatest(home.latestUpdates()));
        } catch (RuntimeException ex) {
            container.add(new ErrorPanel(ex, this::refreshAll));
        }
        return container;
    }

    private Component buildHero(List<Series> items) {
        Series lead = items.get(0);
        Div grid = Dom.div("hero-grid");
        Anchor leadLink = new Anchor("/series/" + lead.id());
        leadLink.addClassName("hero-lead");
        Div cover = Dom.cover(lead.cover(), lead.title(),
                Ui.fmt("a11y.coverOf", Map.of("title", lead.title())), true, "hero-cover");
        leadLink.add(cover);
        Paragraph kicker = new Paragraph(Ui.tr("home.lead"));
        kicker.addClassName("section-kicker");
        leadLink.add(kicker);
        H2 title = new H2(lead.title());
        title.addClassName("hero-title");
        leadLink.add(title);
        if (lead.description() != null) {
            Paragraph description = new Paragraph(lead.description());
            description.addClassName("chae-muted");
            description.addClassName("hero-description");
            leadLink.add(description);
        }
        List<String> meta = new ArrayList<>();
        if (lead.format() != null) {
            meta.add(lead.format());
        }
        if (lead.status() != null) {
            meta.add(lead.status());
        }
        String updated = Ui.formatDate(lead.updatedAt());
        if (updated != null) {
            meta.add(updated);
        }
        if (lead.latestChapter() != null && lead.latestChapter().number() != null) {
            meta.add(Ui.chapterLabel(lead.latestChapter().number()));
        }
        if (!meta.isEmpty()) {
            Paragraph metaLine = new Paragraph(String.join(" · ", meta));
            metaLine.addClassName("chae-meta");
            leadLink.add(metaLine);
        }
        grid.add(leadLink);

        Div side = Dom.div("hero-side");
        if (items.size() > 1) {
            Div rows = Dom.div("hero-rows");
            int shown = 0;
            for (int i = 1; i < items.size() && shown < 4; i++) {
                rows.add(new SeriesRow(items.get(i)));
                shown++;
            }
            side.add(rows);
        }
        Anchor popular = new Anchor("/popular", Ui.tr("home.viewPopular"));
        popular.addClassName("chae-text-link");
        side.add(popular);
        grid.add(side);
        return grid;
    }

    private Component discoveryGrid(String title, List<Series> items, String href, String actionLabel) {
        Div section = Dom.div("chae-section");
        section.add(new SectionHeading(title, null, href, actionLabel));
        if (items == null || items.isEmpty()) {
            section.add(Dom.p(Ui.tr("home.emptySection"), "chae-muted"));
        } else {
            section.add(SeriesGrid.of(items, 12));
        }
        return section;
    }

    private Component buildPopular(List<Series> items) {
        Div section = Dom.div("chae-section");
        section.add(new SectionHeading(Ui.tr("home.popular"), null, "/popular",
                Ui.tr("home.viewPopular")));
        if (items == null || items.isEmpty()) {
            section.add(Dom.p(Ui.tr("home.emptySection"), "chae-muted"));
            return section;
        }
        Div list = Dom.div("popular-list");
        int shown = 0;
        for (int i = 0; i < items.size() && shown < 8; i++) {
            Series series = items.get(i);
            Anchor link = new Anchor("/series/" + series.id());
            link.addClassName("popular-row");
            Span rank = Dom.span(String.format("%02d", i + 1), "rank-num");
            link.add(rank);
            link.add(Dom.cover(series.cover(), series.title(),
                    Ui.fmt("a11y.coverOf", Map.of("title", series.title())), false,
                    "popular-cover"));
            Div body = Dom.div("popular-body");
            Span title = Dom.span(series.title(), "popular-title");
            body.add(title);
            List<String> meta = new ArrayList<>();
            if (series.format() != null) {
                meta.add(series.format());
            }
            if (series.status() != null) {
                meta.add(series.status());
            }
            body.add(Dom.span(String.join(" · ", meta), "chae-meta"));
            link.add(body);
            if (series.views() != null) {
                link.add(Dom.span(Ui.tr("series.views") + " " + Ui.formatNumber(series.views()),
                        "popular-views"));
            }
            list.add(link);
            shown++;
        }
        section.add(list);
        return section;
    }

    private Component buildLatest(List<Series> items) {
        Div section = Dom.div("chae-section");
        section.add(new SectionHeading(Ui.tr("home.latest"), null,
                "/search?sort=latest&sort_order=desc", Ui.tr("home.browseCatalog")));
        if (items == null || items.isEmpty()) {
            section.add(Dom.p(Ui.tr("home.emptySection"), "chae-muted"));
            return section;
        }
        Div list = Dom.div("latest-list");
        int shown = 0;
        for (Series series : items) {
            if (shown >= 8) {
                break;
            }
            Anchor link = new Anchor("/series/" + series.id());
            link.addClassName("latest-row");
            link.add(Dom.cover(series.cover(), series.title(),
                    Ui.fmt("a11y.coverOf", Map.of("title", series.title())), false,
                    "latest-cover"));
            Div body = Dom.div("latest-body");
            body.add(Dom.span(series.title(), "latest-title"));
            if (series.latestChapter() != null && series.latestChapter().number() != null) {
                body.add(Dom.span(Ui.chapterLabel(series.latestChapter().number()), "chae-meta"));
            } else {
                body.add(Dom.span(Ui.tr("series.details"), "chae-meta"));
            }
            link.add(body);
            String released = series.latestChapter() == null ? null
                    : Ui.formatDate(series.latestChapter().releasedAt());
            if (released != null) {
                link.add(Dom.span(released, "chae-meta latest-date"));
            }
            list.add(link);
            shown++;
        }
        section.add(list);
        return section;
    }
}
