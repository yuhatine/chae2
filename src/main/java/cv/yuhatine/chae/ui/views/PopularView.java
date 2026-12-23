package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.PopularList;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.EmptyPanel;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.PageHeader;
import cv.yuhatine.chae.ui.components.SeriesCard;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.List;

/** Popular comics by period with cursor-based load more. */
@Route("popular")
public class PopularView extends MainLayout implements BeforeEnterObserver {

    private static final List<String> PERIODS = List.of("daily", "weekly", "all_time");

    private final CatalogService catalog;
    private String period = "daily";
    private String cursor;
    private boolean hasNext;
    private Div gridHost;
    private Button loadMore;

    public PopularView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String requested = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault("period", List.of("daily")).get(0);
        period = PERIODS.contains(requested) ? requested : "daily";
    }

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("popular.title"));
        Div container = Dom.div("container-content", "chae-page");
        container.add(new PageHeader(Ui.tr("popular.title"), Ui.tr("popular.description")));

        Div tabs = Dom.div("period-tabs");
        tabs.getElement().setAttribute("aria-label", Ui.tr("popular.title"));
        for (String item : PERIODS) {
            Anchor link = new Anchor("daily".equals(item) ? "/popular" : "/popular?period=" + item,
                    periodLabel(item));
            link.addClassName("period-tab");
            if (item.equals(period)) {
                link.getElement().setAttribute("aria-current", "page");
            }
            tabs.add(link);
        }
        container.add(tabs);

        try {
            PopularList list = catalog.popular(period, null, 24);
            cursor = list.pagination().nextCursor();
            hasNext = list.pagination().hasNext() && cursor != null && !cursor.isEmpty();
            gridHost = Dom.div("series-grid");
            appendItems(list.items());
            container.add(gridHost);
            if (list.items().isEmpty()) {
                container.add(new EmptyPanel(Ui.tr("popular.emptyTitle"), Ui.tr("popular.emptyBody"),
                        "/search", Ui.tr("home.browseCatalog")));
            } else {
                loadMore = new Button(Ui.tr("popular.loadMore"), event -> loadMore());
                loadMore.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
                loadMore.addClassName("chae-button");
                loadMore.setVisible(hasNext);
                container.add(loadMore);
            }
            container.add(Dom.p(Ui.tr("common.localOnly"), "chae-meta"));
        } catch (RuntimeException ex) {
            container.add(new ErrorPanel(ex, this::refreshAll));
        }
        return container;
    }

    private void loadMore() {
        if (!hasNext || cursor == null) {
            return;
        }
        loadMore.setEnabled(false);
        try {
            PopularList list = catalog.popular(period, cursor, 24);
            appendItems(list.items());
            cursor = list.pagination().nextCursor();
            hasNext = list.pagination().hasNext() && cursor != null && !cursor.isEmpty();
        } catch (RuntimeException ex) {
            loadMore.getElement().insertChild(0, new Paragraph(Ui.errorTitle(ex)).getElement());
        } finally {
            loadMore.setEnabled(true);
            loadMore.setVisible(hasNext);
        }
    }

    private void appendItems(List<Series> items) {
        if (items == null) {
            return;
        }
        for (Series series : items) {
            gridHost.add(new SeriesCard(series, series.position(), false));
        }
    }

    private String periodLabel(String item) {
        return switch (item) {
            case "weekly" -> Ui.tr("popular.weekly");
            case "all_time" -> Ui.tr("popular.allTime");
            default -> Ui.tr("popular.daily");
        };
    }
}
