package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.ChapterList;
import cv.yuhatine.chae.domain.ChapterSummary;
import cv.yuhatine.chae.domain.ReviewEntry;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.EmptyPanel;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.SeriesGrid;
import cv.yuhatine.chae.ui.state.ProgressRecord;
import cv.yuhatine.chae.ui.state.UiState;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Series detail: metadata, reading actions, library, chapters, reviews, similar. */
@Route("series/:id")
public class SeriesView extends MainLayout implements BeforeEnterObserver {

    private final CatalogService catalog;
    private String seriesId = "";
    private Series series;
    private List<ChapterSummary> chapterItems = new ArrayList<>();
    private String chapterCursor;
    private boolean chapterHasNext;
    private String chapterSort = "desc";
    private Div chapterListHost;
    private Button chapterMoreButton;
    private Span chapterCount;

    public SeriesView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        seriesId = event.getRouteParameters().get("id").orElse("");
    }

    @Override
    protected Component buildContent() {
        Div container = Dom.div("container-content", "chae-page");
        Anchor back = new Anchor("/", Ui.tr("series.backToDiscover"));
        back.addClassName("chae-text-link");
        container.add(back);

        Series detail;
        try {
            detail = catalog.detail(seriesId);
        } catch (RuntimeException ex) {
            container.add(new ErrorPanel(ex, this::refreshAll));
            return container;
        }
        this.series = detail;
        setPageTitle(detail.title());

        ChapterList chapters = null;
        ChapterList firstChapter = null;
        List<ReviewEntry> reviews = null;
        List<Series> similar = null;
        try {
            chapters = catalog.chapters(seriesId, null, 30, "desc", false);
        } catch (RuntimeException ignored) {
            chapters = null;
        }
        try {
            firstChapter = catalog.chapters(seriesId, null, 1, "asc", false);
        } catch (RuntimeException ignored) {
            firstChapter = null;
        }
        try {
            reviews = catalog.reviews(seriesId, null, 10).items();
        } catch (RuntimeException ignored) {
            reviews = null;
        }
        try {
            similar = catalog.similar(seriesId).items();
        } catch (RuntimeException ignored) {
            similar = null;
        }

        ChapterSummary firstItem = null;
        if (firstChapter != null && firstChapter.items() != null && !firstChapter.items().isEmpty()) {
            firstItem = firstChapter.items().get(0);
        } else if (chapters != null && chapters.items() != null && !chapters.items().isEmpty()) {
            firstItem = chapters.items().get(chapters.items().size() - 1);
        }

        container.add(buildHeader(detail, firstItem));
        container.add(buildDetailsGrid(detail, chapters, firstItem, reviews, similar));
        return container;
    }

    private Component buildHeader(Series series, ChapterSummary firstItem) {
        Div header = Dom.div("series-header");
        Div cover = Dom.cover(series.cover(), series.title(),
                Ui.fmt("a11y.coverOf", Map.of("title", series.title())), true,
                "series-detail-cover", "shadow-raised");
        header.add(cover);

        Div info = Dom.div("series-info");
        info.add(Dom.h1(series.title(), "page-title", "series-title"));
        if (series.alternativeTitle() != null) {
            info.add(Dom.p(series.alternativeTitle(), "chae-muted", "series-alt-title"));
        }

        List<String> facts = new ArrayList<>();
        if (series.status() != null) {
            facts.add(Ui.tr("series.status") + ": " + series.status());
        }
        if (series.format() != null) {
            facts.add(Ui.tr("series.format") + ": " + series.format());
        }
        if (series.type() != null) {
            facts.add(Ui.tr("series.type") + ": " + series.type());
        }
        if (series.releaseYear() != null) {
            facts.add(Ui.tr("series.year") + ": " + series.releaseYear());
        }
        if (!facts.isEmpty()) {
            info.add(Dom.p(String.join("  ·  ", facts), "chae-meta"));
        }

        if (series.authors() != null && !series.authors().isEmpty()) {
            info.add(Dom.p(Ui.tr("series.authors") + ": " + joinNames(series.authors())));
        }
        if (series.artists() != null && !series.artists().isEmpty()) {
            info.add(Dom.p(Ui.tr("series.artists") + ": " + joinNames(series.artists())));
        }
        info.add(Dom.p(series.description() == null ? Ui.tr("series.noDescription") : series.description(),
                series.description() == null ? "chae-muted" : "prose-comic"));

        info.add(buildActions(series, firstItem));
        info.add(buildLibraryControl(series));
        info.add(buildStats(series));
        info.add(buildTags(series));
        header.add(info);
        return header;
    }

    private static String joinNames(List<cv.yuhatine.chae.domain.TaxonomyEntry> entries) {
        List<String> names = new ArrayList<>();
        for (cv.yuhatine.chae.domain.TaxonomyEntry entry : entries) {
            names.add(entry.name());
        }
        return String.join(", ", names);
    }

    private Component buildActions(Series series, ChapterSummary firstItem) {
        UiState state = UiState.get();
        Optional<ProgressRecord> progress = state.seriesProgress(series.id());
        Div actions = Dom.div("series-actions");
        String firstId = firstItem == null ? null : firstItem.id();
        String firstNumber = firstItem == null || firstItem.number() == null
                ? null : String.valueOf(firstItem.number());
        if (progress.isPresent()) {
            ProgressRecord record = progress.get();
            String label = record.chapterNumber() != null
                    ? Ui.fmt("series.continueReading", Map.of("number", record.chapterNumber()))
                    : Ui.tr("series.continueReadingPlain");
            Anchor primary = new Anchor("/reader/" + series.id() + "/" + record.chapterId(), label);
            primary.addClassName("chae-primary-link");
            actions.add(primary);
        } else if (firstId != null) {
            String label = firstNumber != null
                    ? Ui.fmt("series.readNow", Map.of("number", firstNumber))
                    : Ui.tr("series.startReading");
            Anchor primary = new Anchor("/reader/" + series.id() + "/" + firstId, label);
            primary.addClassName("chae-primary-link");
            actions.add(primary);
        }
        if (progress.isPresent() && firstId != null && !progress.get().chapterId().equals(firstId)) {
            Anchor start = new Anchor("/reader/" + series.id() + "/" + firstId,
                    Ui.tr("series.startReading"));
            start.addClassName("chae-secondary-link");
            actions.add(start);
        }
        return actions;
    }

    private Component buildLibraryControl(Series series) {
        UiState state = UiState.get();
        boolean saved = state.library().containsKey(series.id());
        Div row = Dom.div("series-library");
        Button button = new Button(saved ? Ui.tr("series.saved") : Ui.tr("series.save"), event -> {
            UiState current = UiState.get();
            if (current.library().containsKey(series.id())) {
                current.removeLibrary(series.id());
            } else {
                current.saveSeries(series);
            }
        });
        button.addClassName("chae-button");
        if (!saved) {
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        }
        button.getElement().setAttribute("aria-pressed", Boolean.toString(saved));
        row.add(button, Dom.span(Ui.tr("series.saveHint"), "chae-meta"));
        if (saved) {
            state.markSeen(series.id());
        }
        return row;
    }

    private Component buildStats(Series series) {
        Div stats = Dom.div("series-stats");
        if (series.rating() != null) {
            String value = Ui.formatNumber(series.rating());
            if (series.ratingCount() != null && series.ratingCount() > 0) {
                value += " (" + Ui.fmt("series.ratedBy", Map.of("count", series.ratingCount())) + ")";
            }
            stats.add(stat(Ui.tr("series.rating"), value));
        }
        if (series.views() != null) {
            stats.add(stat(Ui.tr("series.views"), Ui.formatNumber(series.views())));
        }
        if (series.bookmarks() != null) {
            stats.add(stat(Ui.tr("series.bookmarks"), Ui.formatNumber(series.bookmarks())));
        }
        if (series.totalChapters() != null) {
            stats.add(stat(Ui.tr("series.totalChapters"), Ui.formatNumber(series.totalChapters())));
        }
        return stats;
    }

    private Component stat(String label, String value) {
        Div div = Dom.div("series-stat");
        div.add(Dom.span(label, "chae-meta"), Dom.span(value, "series-stat-value"));
        return div;
    }

    private Component buildTags(Series series) {
        Div tags = Dom.div("series-tags");
        addTags(tags, series.genres(), "genre");
        addTags(tags, series.themes(), "theme");
        addTags(tags, series.subformats(), "subformat");
        return tags;
    }

    private void addTags(Div host, List<cv.yuhatine.chae.domain.TaxonomyEntry> entries, String key) {
        if (entries == null) {
            return;
        }
        for (cv.yuhatine.chae.domain.TaxonomyEntry entry : entries) {
            Anchor link = new Anchor("/search?" + key + "="
                    + URLEncoder.encode(entry.slug(), StandardCharsets.UTF_8), entry.name());
            link.addClassName("tag-link");
            host.add(link);
        }
    }

    private Component buildDetailsGrid(Series series, ChapterList chapters,
            ChapterSummary firstItem, List<ReviewEntry> reviews, List<Series> similar) {
        Div grid = Dom.div("series-details-grid");
        Div left = Dom.div("series-details-main");
        left.add(buildChaptersSection(series, chapters));
        left.add(buildReviewsSection(reviews));
        grid.add(left);

        Div aside = Dom.div("series-similar");
        aside.getElement().setAttribute("aria-label", Ui.tr("series.similar"));
        aside.add(new cv.yuhatine.chae.ui.components.SectionHeading(Ui.tr("series.similar"),
                null, null, null));
        if (similar == null) {
            aside.add(Dom.p(Ui.tr("series.similarUnavailable"), "chae-muted"));
        } else if (similar.isEmpty()) {
            aside.add(Dom.p(Ui.tr("series.noSimilar"), "chae-muted"));
        } else {
            aside.add(SeriesGrid.of(similar.subList(0, Math.min(8, similar.size())), 8));
        }
        grid.add(aside);
        return grid;
    }

    private Component buildChaptersSection(Series series, ChapterList chapters) {
        Div section = Dom.div("chapters-section");
        Div heading = Dom.div("chapters-heading");
        heading.add(Dom.h2(Ui.tr("series.chapters"), "chae-section-title"));
        Div sortGroup = Dom.div("chapter-sort");
        sortGroup.getElement().setAttribute("role", "group");
        Button newest = new Button(Ui.tr("series.newestFirst"), event -> loadFirstPage("desc"));
        newest.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        newest.addClassName("chae-button");
        Button oldest = new Button(Ui.tr("series.oldestFirst"), event -> loadFirstPage("asc"));
        oldest.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        oldest.addClassName("chae-button");
        sortGroup.add(newest, oldest);
        heading.add(sortGroup);
        section.add(heading);

        chapterListHost = Dom.div("chapter-list");
        chapterCount = Dom.span("", "chae-meta");
        chapterMoreButton = new Button(Ui.tr("series.loadMoreChapters"), event -> loadMoreChapters());
        chapterMoreButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        chapterMoreButton.addClassName("chae-button");

        if (chapters == null) {
            section.add(Dom.p(Ui.tr("series.chaptersUnavailable"), "chae-muted"));
            return section;
        }
        chapterItems = new ArrayList<>(chapters.items());
        chapterCursor = chapters.nextCursor();
        chapterHasNext = chapters.hasNext();
        chapterSort = "asc".equalsIgnoreCase(chapters.sortOrder()) ? "asc" : "desc";
        renderChapterList();
        section.add(chapterListHost);
        Div footer = Dom.div("chapter-list-footer");
        footer.add(chapterMoreButton, chapterCount);
        section.add(footer);
        return section;
    }

    private void renderChapterList() {
        chapterListHost.removeAll();
        if (chapterItems.isEmpty()) {
            chapterListHost.add(Dom.p(Ui.tr("series.noChapters"), "chae-muted"));
            chapterMoreButton.setVisible(false);
            chapterCount.setText(Ui.tr("series.chapters") + ": 0");
            return;
        }
        for (ChapterSummary chapter : chapterItems) {
            Anchor link = new Anchor("/reader/" + seriesId + "/" + chapter.id());
            link.addClassName("chapter-row");
            String label = chapter.number() == null ? Ui.tr("series.chapterUntitled")
                    : Ui.fmt("series.chapterLabel", Map.of("number", String.valueOf(chapter.number())));
            String title = chapter.title() == null ? "" : " · " + chapter.title();
            link.add(Dom.span(label + title, "chapter-row-title"));
            String released = Ui.formatDate(chapter.releasedAt());
            if (released != null) {
                link.add(Dom.span(released, "chae-meta"));
            }
            chapterListHost.add(link);
        }
        chapterMoreButton.setVisible(chapterHasNext);
        chapterMoreButton.setText(Ui.tr("series.loadMoreChapters"));
        chapterMoreButton.setEnabled(true);
        chapterCount.setText(Ui.tr("series.chapters") + ": " + chapterItems.size());
    }

    private void loadFirstPage(String order) {
        try {
            ChapterList result = catalog.chapters(seriesId, null, 30, order, false);
            chapterItems = new ArrayList<>(result.items());
            chapterCursor = result.nextCursor();
            chapterHasNext = result.hasNext();
            chapterSort = "asc".equals(order) ? "asc" : "desc";
            renderChapterList();
        } catch (RuntimeException ex) {
            chapterListHost.add(new ErrorPanel(ex, () -> loadFirstPage(order), true));
        }
    }

    private void loadMoreChapters() {
        if (!chapterHasNext || chapterCursor == null || chapterCursor.isEmpty()) {
            return;
        }
        chapterMoreButton.setEnabled(false);
        try {
            ChapterList result = catalog.chapters(seriesId, chapterCursor, 30, chapterSort, false);
            Set<String> seen = new LinkedHashSet<>();
            for (ChapterSummary item : chapterItems) {
                seen.add(item.id());
            }
            for (ChapterSummary item : result.items()) {
                if (seen.add(item.id())) {
                    chapterItems.add(item);
                }
            }
            chapterCursor = result.nextCursor();
            chapterHasNext = result.hasNext();
            renderChapterList();
        } catch (RuntimeException ex) {
            chapterMoreButton.setEnabled(true);
            chapterListHost.add(new ErrorPanel(ex, this::loadMoreChapters, true));
        }
    }

    private Component buildReviewsSection(List<ReviewEntry> reviews) {
        Div section = Dom.div("reviews-section");
        section.add(new cv.yuhatine.chae.ui.components.SectionHeading(Ui.tr("series.reviews"),
                null, null, null));
        if (reviews == null) {
            section.add(Dom.p(Ui.tr("series.reviewsUnavailable"), "chae-muted"));
            return section;
        }
        if (reviews.isEmpty()) {
            section.add(Dom.p(Ui.tr("series.noReviews"), "chae-muted"));
            return section;
        }
        Div list = Dom.div("review-list");
        int shown = 0;
        for (ReviewEntry review : reviews) {
            if (shown >= 6) {
                break;
            }
            Div row = Dom.div("review-row");
            String authorName = review.author() != null && review.author().name() != null
                    && !review.author().name().isEmpty()
                    ? review.author().name()
                    : review.author() != null && review.author().username() != null
                            && !review.author().username().isEmpty()
                            ? review.author().username() : Ui.tr("series.anonymous");
            String meta = authorName + (review.score() != null ? "  " + Ui.formatNumber(review.score()) : "");
            Div header = Dom.div("review-header");
            header.add(Dom.span(meta, "review-author"));
            String created = Ui.formatDate(review.createdAt());
            if (created != null) {
                header.add(Dom.span(created, "chae-meta"));
            }
            row.add(header);
            if (review.isSpoiler()) {
                Details details = new Details();
                details.setSummaryText(Ui.tr("series.spoiler"));
                details.add(Dom.p(review.text(), "chae-muted"));
                row.add(details);
            } else {
                row.add(Dom.p(review.text(), "chae-muted"));
            }
            list.add(row);
            shown++;
        }
        section.add(list);
        return section;
    }
}
