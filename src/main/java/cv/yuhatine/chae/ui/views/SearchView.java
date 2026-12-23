package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.FilterOptions;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.domain.SeriesList;
import cv.yuhatine.chae.domain.TaxonomyEntry;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamParams;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.EmptyPanel;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.PageHeader;
import cv.yuhatine.chae.ui.components.SeriesGrid;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Search and filtered catalog browsing. */
@Route("search")
public class SearchView extends MainLayout implements BeforeEnterObserver {

    private final CatalogService catalog;
    private Map<String, List<String>> query = Map.of();

    public SearchView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        query = event.getLocation().getQueryParameters().getParameters();
    }

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("search.title"));
        Div container = Dom.div("container-content", "chae-page");
        container.add(new PageHeader(Ui.tr("search.title"), Ui.tr("search.description")));

        int page;
        int limit;
        try {
            page = intParam("page", 1);
            limit = intParam("limit", 24);
        } catch (NumberFormatException ex) {
            container.add(new EmptyPanel(Ui.tr("search.noResultsTitle"), Ui.tr("search.noResultsBody"),
                    "/search", Ui.tr("search.clearFilters")));
            return container;
        }

        UpstreamParams.ListOptions options = UpstreamParams.ListOptions.builder()
                .q(first("q"))
                .type(first("type"))
                .status(first("status"))
                .format(first("format"))
                .subformat(values("subformat"))
                .genre(values("genre"))
                .theme(values("theme"))
                .author(values("author"))
                .artist(values("artist"))
                .minChapters(nullableInt("min_chapters"))
                .sort(first("sort"))
                .sortOrder(first("sort_order"))
                .page(page)
                .limit(limit)
                .build();

        FilterOptions filterOptions;
        SeriesList list;
        List<TaxonomyEntry> authors = List.of();
        List<TaxonomyEntry> artists = List.of();
        try {
            filterOptions = catalog.filters();
            try {
                authors = catalog.taxonomies("author", 100, 0).items();
            } catch (RuntimeException ignored) {
                authors = List.of();
            }
            try {
                artists = catalog.taxonomies("artist", 100, 0).items();
            } catch (RuntimeException ignored) {
                artists = List.of();
            }
            list = catalog.list(options);
        } catch (RuntimeException ex) {
            container.add(new ErrorPanel(ex, this::refreshAll));
            return container;
        }

        Div grid = Dom.div("search-layout");
        grid.add(buildFilterPanel(filterOptions, authors, artists));
        grid.add(buildResults(list, page));
        container.add(grid);
        return container;
    }

    private Component buildResults(SeriesList list, int page) {
        Div section = Dom.div("search-results");
        section.getElement().setAttribute("aria-live", "polite");
        Div summary = Dom.div("results-summary");
        String q = first("q");
        summary.add(Dom.p(q == null || q.isEmpty()
                ? Ui.fmt("search.results", Map.of("count", list.pagination().count()))
                : Ui.fmt("search.resultsFor", Map.of("query", q)), "chae-muted"));
        summary.add(Dom.p(Ui.fmt("search.pageIndicator", Map.of("page", page)), "chae-meta"));
        section.add(summary);

        List<Series> items = dedupe(list.items());
        if (items.isEmpty()) {
            section.add(new EmptyPanel(
                    query.isEmpty() ? Ui.tr("search.emptyCatalog") : Ui.tr("search.noResultsTitle"),
                    Ui.tr("search.noResultsBody"), "/search", Ui.tr("search.clearFilters")));
            return section;
        }
        section.add(SeriesGrid.of(items, 100));

        Div pagination = Dom.div("pagination");
        if (page > 1) {
            pagination.add(new Anchor(pageHref(page - 1), Ui.tr("search.previousPage")));
        } else {
            pagination.add(Dom.span(Ui.tr("search.previousPage"), "chae-disabled"));
        }
        pagination.add(Dom.span(Ui.fmt("search.pageIndicator", Map.of("page", page)), "chae-meta"));
        if (list.pagination().hasNext()) {
            pagination.add(new Anchor(pageHref(page + 1), Ui.tr("search.nextPage")));
        } else {
            pagination.add(Dom.span(Ui.tr("search.nextPage"), "chae-disabled"));
        }
        section.add(pagination);
        return section;
    }

    private Component buildFilterPanel(FilterOptions options, List<TaxonomyEntry> authors,
            List<TaxonomyEntry> artists) {
        Div panel = Dom.div("filter-panel");
        panel.add(Dom.h2(Ui.tr("search.filters"), "chae-section-title"));

        Button open = new Button(Ui.tr("search.openFilters"),
                event -> openFilterDialog(options, authors, artists));
        open.addClassName("mobile-filter-button");
        panel.add(open);

        Div desktop = Dom.div("filter-form-desktop");
        desktop.add(filterForm(options, authors, artists));
        panel.add(desktop);
        return panel;
    }

    private void openFilterDialog(FilterOptions options, List<TaxonomyEntry> authors,
            List<TaxonomyEntry> artists) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Ui.tr("search.filters"));
        dialog.add(Dom.p(Ui.tr("search.description"), "chae-muted"));
        dialog.add(filterForm(options, authors, artists));
        dialog.open();
    }

    private Component filterForm(FilterOptions options, List<TaxonomyEntry> authors,
            List<TaxonomyEntry> artists) {
        Div form = Dom.div("filter-form");

        TextField q = new TextField(Ui.tr("search.queryLabel"));
        q.setPlaceholder(Ui.tr("search.queryPlaceholder"));
        q.setMaxLength(256);
        q.setValue(firstOr(first("q"), ""));
        form.add(q);

        Select<String> format = stringSelect(Ui.tr("search.format"), List.of("", "manhwa", "manga", "manhua"),
                first("format"), Ui.tr("search.all"));
        Select<String> status = stringSelect(Ui.tr("search.status"), List.of("", "ongoing", "completed", "hiatus"),
                first("status"), Ui.tr("search.any"));
        Select<String> type = stringSelect(Ui.tr("search.type"), List.of("", "project", "mirror"),
                first("type"), Ui.tr("search.any"));
        Select<String> min = stringSelect(Ui.tr("search.minChapters"),
                List.of("", "10", "50", "100", "200"), first("min_chapters"), Ui.tr("search.any"));
        Select<String> sort = stringSelect(Ui.tr("search.sort"), List.of("", "latest", "new_manga",
                "popularity", "rating", "title"), first("sort"), Ui.tr("search.sortLatest"));
        Select<String> order = stringSelect(Ui.tr("search.sortOrder"), List.of("desc", "asc"),
                firstOr(first("sort_order"), "desc"), null);
        form.add(format, status, type, min, sort, order);

        Select<String> genre = taxonomySelect(Ui.tr("search.genre"), options.genre(), first("genre"));
        Select<String> theme = taxonomySelect(Ui.tr("search.theme"), options.theme(), first("theme"));
        Select<String> subformat = taxonomySelect(Ui.tr("search.subformat"), options.subformat(),
                first("subformat"));
        form.add(genre, theme, subformat);
        Select<String> author = null;
        if (!authors.isEmpty()) {
            author = taxonomySelect(Ui.tr("search.author"), authors, first("author"));
            form.add(author);
        }
        Select<String> artist = null;
        if (!artists.isEmpty()) {
            artist = taxonomySelect(Ui.tr("search.artist"), artists, first("artist"));
            form.add(artist);
        }

        final Select<String> authorSelect = author;
        final Select<String> artistSelect = artist;
        Div actions = Dom.div("filter-actions");
        Button apply = new Button(Ui.tr("search.applyFilters"), event -> {
            Map<String, String> params = new LinkedHashMap<>();
            put(params, "q", q.getValue());
            put(params, "format", format.getValue());
            put(params, "status", status.getValue());
            put(params, "type", type.getValue());
            put(params, "min_chapters", min.getValue());
            put(params, "sort", sort.getValue());
            put(params, "sort_order", order.getValue());
            put(params, "genre", genre.getValue());
            put(params, "theme", theme.getValue());
            put(params, "subformat", subformat.getValue());
            if (authorSelect != null) {
                put(params, "author", authorSelect.getValue());
            }
            if (artistSelect != null) {
                put(params, "artist", artistSelect.getValue());
            }
            navigateWith(params);
        });
        apply.addClassName("chae-button");
        Button clear = new Button(Ui.tr("search.clearFilters"), event -> navigate("/search"));
        clear.addClassName("chae-button");
        actions.add(apply, clear);
        form.add(actions);
        return form;
    }

    private Select<String> taxonomySelect(String label, List<TaxonomyEntry> entries, String initial) {
        List<String> slugs = new ArrayList<>();
        slugs.add("");
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("", Ui.tr("search.any"));
        if (entries != null) {
            for (TaxonomyEntry entry : entries) {
                slugs.add(entry.slug());
                labels.put(entry.slug(), entry.name());
            }
        }
        String value = initial != null && labels.containsKey(initial) ? initial : "";
        Select<String> select = new Select<>();
        select.setLabel(label);
        select.setItems(slugs);
        select.setItemLabelGenerator(item -> labels.getOrDefault(item, item));
        select.setValue(value);
        select.addClassName("taxonomy-select");
        return select;
    }

    private Select<String> stringSelect(String label, List<String> items, String initial,
            String emptyLabel) {
        Select<String> select = new Select<>();
        select.setLabel(label);
        select.setItems(items);
        if (emptyLabel != null) {
            select.setItemLabelGenerator(item -> item == null || item.isEmpty() ? emptyLabel : item);
        } else {
            select.setItemLabelGenerator(item -> item == null ? "" : item);
        }
        String value = initial != null && items.contains(initial) ? initial : items.get(0);
        select.setValue(value);
        return select;
    }

    private void navigateWith(Map<String, String> params) {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            parts.add(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8) + "="
                    + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }
        navigate(parts.isEmpty() ? "/search" : "/search?" + String.join("&", parts));
    }

    private static void navigate(String location) {
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.getPage().setLocation(location);
        }
    }

    private static void put(Map<String, String> params, String key, String value) {
        if (value != null && !value.isEmpty()) {
            params.put(key, value);
        }
    }

    private List<Series> dedupe(List<Series> items) {
        Map<String, Series> seen = new LinkedHashMap<>();
        if (items != null) {
            for (Series series : items) {
                seen.putIfAbsent(series.id(), series);
            }
        }
        return new ArrayList<>(seen.values());
    }

    private String pageHref(int target) {
        Map<String, List<String>> copy = new LinkedHashMap<>(query);
        if (target > 1) {
            copy.put("page", List.of(Integer.toString(target)));
        } else {
            copy.remove("page");
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : copy.entrySet()) {
            for (String value : entry.getValue()) {
                if (value == null || value.isEmpty()) {
                    continue;
                }
                parts.add(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(value, StandardCharsets.UTF_8));
            }
        }
        return parts.isEmpty() ? "/search" : "/search?" + String.join("&", parts);
    }

    private String first(String key) {
        List<String> values = query.get(key);
        return values == null || values.isEmpty() ? null : values.get(0);
    }

    private List<String> values(String key) {
        return query.getOrDefault(key, List.of());
    }

    private int intParam(String key, int fallback) {
        String raw = first(key);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return Integer.parseInt(raw.trim());
    }

    private Integer nullableInt(String key) {
        String raw = first(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String firstOr(String value, String fallback) {
        return value == null || value.isEmpty() ? fallback : value;
    }
}
