package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.slider.IntegerSlider;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.application.CatalogService;
import cv.yuhatine.chae.domain.ChapterDetail;
import cv.yuhatine.chae.domain.ChapterImage;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.state.LibraryRecord;
import cv.yuhatine.chae.ui.state.Preferences;
import cv.yuhatine.chae.ui.state.ProgressRecord;
import cv.yuhatine.chae.ui.state.UiState;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reader with vertical/paged layouts, lazy images, resume banner, auto-scroll,
 * opt-in pinch zoom, data saver, prefetch and persisted progress.
 */
@Route("reader/:seriesId/:chapterId")
public class ReaderView extends MainLayout implements BeforeEnterObserver {

    private final CatalogService catalog;

    private String seriesId = "";
    private String chapterId = "";
    private ChapterDetail chapter;
    private Series series;
    private int totalPages;
    private int currentPage = 1;
    private String layout = "vertical";
    private String direction = "ltr";
    private String fit = "width";
    private boolean initializedChapter;
    private Integer resumePage;
    private boolean resumeDismissed = true;
    private boolean progressLoaded;
    private String autoScrollState = "idle";
    private Span progressLabel;
    private Span noticeLabel;
    private Div readerAreaHost;
    private Div resumeHost;
    private boolean verticalPagesObserved;

    public ReaderView(CatalogService catalog) {
        this.catalog = catalog;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        seriesId = event.getRouteParameters().get("seriesId").orElse("");
        chapterId = event.getRouteParameters().get("chapterId").orElse("");
    }

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("reader.help"));
        Div container = Dom.div("chae-reader");
        try {
            chapter = catalog.chapter(chapterId);
        } catch (RuntimeException ex) {
            container.add(new cv.yuhatine.chae.ui.components.ErrorPanel(ex, this::refreshAll));
            return container;
        }
        try {
            series = catalog.detail(seriesId);
        } catch (RuntimeException ignored) {
            series = null;
        }
        Preferences prefs = UiState.get().preferences();
        if (!initializedChapter || !chapterId.equals(initializedChapterId)) {
            initializedChapter = true;
            initializedChapterId = chapterId;
            layout = prefs.readerLayout();
            direction = prefs.readerDirection();
            fit = prefs.pageFit();
            currentPage = 1;
            autoScrollState = "idle";
            Optional<ProgressRecord> saved = UiState.get().chapterProgress(chapterId);
            totalPages = Math.max(chapter.images() == null ? 0 : chapter.images().size(),
                    chapter.pageCount());
            resumePage = saved.filter(record -> record.page() > 1 && record.page() <= totalPages)
                    .map(ProgressRecord::page).orElse(null);
            resumeDismissed = resumePage == null;
            progressLoaded = true;
            UiState.get().markSeenChapter(seriesId, chapterId, false);
        }
        totalPages = Math.max(chapter.images() == null ? 0 : chapter.images().size(), chapter.pageCount());
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        }
        setPageTitle(series != null && series.title() != null
                ? series.title() + " · " + Ui.readerChapterLabel(chapter.number())
                : Ui.readerChapterLabel(chapter.number()));

        container.add(buildToolbar());
        container.add(buildFloatingPill());
        container.add(buildSkipArrows());
        Div notices = Dom.div("reader-notices", "container-content");
        noticeLabel = Dom.span("", "reader-notice");
        noticeLabel.setVisible(false);
        if (prefs.dataSaver()) {
            noticeLabel.setText(Ui.tr("reader.dataSaver"));
            noticeLabel.setVisible(true);
        }
        notices.add(noticeLabel);
        Span offline = Dom.span(Ui.tr("reader.offline"), "reader-offline");
        offline.setId("chae-reader-offline");
        offline.setVisible(false);
        notices.add(offline);
        container.add(notices);

        resumeHost = Dom.div("resume-host", "container-content");
        container.add(resumeHost);
        readerAreaHost = Dom.div("reader-area-host");
        container.add(readerAreaHost);
        renderResume();
        renderReaderArea();
        return container;
    }

    private String initializedChapterId;

    private Component buildToolbar() {
        Div toolbar = Dom.div("reader-toolbar", "reader-chrome");
        Div inner = Dom.div("reader-toolbar-inner");
        Div titleBlock = Dom.div("reader-title");
        String seriesTitle = series != null && series.title() != null
                ? series.title() : Ui.tr("reader.chapterUntitled");
        titleBlock.add(Dom.span(seriesTitle, "reader-title-main"));
        String chapterLine = Ui.readerChapterLabel(chapter.number());
        if (chapter.title() != null && !chapter.title().isEmpty()) {
            chapterLine += " \u00b7 " + chapter.title();
        }
        titleBlock.add(Dom.span(chapterLine, "chae-meta", "reader-title-chapter"));
        inner.add(titleBlock);
        progressLabel = Dom.span(pageProgressText(), "reader-progress");
        inner.add(progressLabel);
        toolbar.add(inner);
        return toolbar;
    }

    private Component buildFloatingPill() {
        Div pill = Dom.div("reader-pill", "reader-chrome");
        pill.getElement().setAttribute("role", "navigation");
        pill.getElement().setAttribute("aria-label", Ui.tr("reader.controls"));
        if (chapter.previous() != null) {
            Anchor prev = new Anchor("/reader/" + seriesId + "/" + chapter.previous().id(), "\u2190");
            prev.addClassName("reader-pill-item");
            prev.getElement().setAttribute("aria-label", Ui.tr("reader.previousChapter"));
            prev.getElement().setAttribute("title", Ui.tr("reader.previousChapter"));
            pill.add(prev);
        } else {
            Span prev = Dom.span("\u2190", "reader-pill-item", "chae-disabled");
            prev.getElement().setAttribute("aria-label", Ui.tr("reader.previousChapter"));
            pill.add(prev);
        }
        Button prevPage = new Button("\u2039", event -> stepPage(-1));
        prevPage.addClassName("reader-pill-item");
        prevPage.getElement().setAttribute("aria-label", Ui.tr("reader.keyPreviousPage"));
        prevPage.getElement().setAttribute("title", Ui.tr("reader.keyPreviousPage"));
        pill.add(prevPage);
        Anchor seriesLink = new Anchor("/series/" + seriesId, "\u2630");
        seriesLink.addClassName("reader-pill-item");
        seriesLink.getElement().setAttribute("aria-label", Ui.tr("reader.backToSeries"));
        seriesLink.getElement().setAttribute("title", Ui.tr("reader.backToSeries"));
        pill.add(seriesLink);
        Anchor home = new Anchor("/", "\u2302");
        home.addClassName("reader-pill-item");
        home.getElement().setAttribute("aria-label", Ui.tr("nav.discover"));
        home.getElement().setAttribute("title", Ui.tr("nav.discover"));
        pill.add(home);
        Button controls = new Button("\u2699", event -> openControls());
        controls.addClassName("reader-pill-item");
        controls.getElement().setAttribute("aria-label", Ui.tr("reader.controls"));
        controls.getElement().setAttribute("title", Ui.tr("reader.controls"));
        pill.add(controls);
        Button nextPage = new Button("\u203a", event -> stepPage(1));
        nextPage.addClassName("reader-pill-item");
        nextPage.getElement().setAttribute("aria-label", Ui.tr("reader.keyNextPage"));
        nextPage.getElement().setAttribute("title", Ui.tr("reader.keyNextPage"));
        pill.add(nextPage);
        if (chapter.next() != null) {
            Anchor next = new Anchor("/reader/" + seriesId + "/" + chapter.next().id(), "\u2192");
            next.addClassName("reader-pill-item");
            next.getElement().setAttribute("aria-label", Ui.tr("reader.nextChapter"));
            next.getElement().setAttribute("title", Ui.tr("reader.nextChapter"));
            pill.add(next);
        } else {
            Span next = Dom.span("\u2192", "reader-pill-item", "chae-disabled");
            next.getElement().setAttribute("aria-label", Ui.tr("reader.nextChapter"));
            pill.add(next);
        }
        return pill;
    }

    private Component buildSkipArrows() {
        Div arrows = Dom.div("reader-skip-arrows", "reader-chrome");
        Button up = new Button("\u2191", event -> skipToPage(1));
        up.addClassName("reader-skip-arrow");
        up.getElement().setAttribute("aria-label", Ui.tr("reader.firstPage"));
        up.getElement().setAttribute("title", Ui.tr("reader.firstPage"));
        Button down = new Button("\u2193", event -> skipToPage(Math.max(1, totalPages)));
        down.addClassName("reader-skip-arrow");
        down.getElement().setAttribute("aria-label", Ui.tr("reader.lastPage"));
        down.getElement().setAttribute("title", Ui.tr("reader.lastPage"));
        arrows.add(up, down);
        return arrows;
    }

    private void stepPage(int delta) {
        if ("paged".equals(layout)) {
            if (delta > 0) {
                nextPage();
            } else {
                previousPage();
            }
            return;
        }
        skipToPage(Math.max(1, Math.min(Math.max(1, totalPages), currentPage + delta)));
    }

    private void skipToPage(int page) {
        currentPage = Math.max(1, Math.min(Math.max(1, totalPages), page));
        if ("paged".equals(layout)) {
            renderReaderArea();
        } else {
            getElement().executeJs("window.chaeReader.scrollToPage($0)", currentPage);
        }
        updateProgressLabel();
        persistProgress();
    }

    private String pageProgressText() {
        return currentPage + "/" + Math.max(totalPages, 0);
    }

    private void renderResume() {
        resumeHost.removeAll();
        if (resumePage == null || resumeDismissed) {
            return;
        }
        Div banner = Dom.div("reader-resume");
        banner.getElement().setAttribute("aria-label", Ui.tr("reader.resumeTitle"));
        Div text = Dom.div("reader-resume-text");
        text.add(Dom.span(Ui.tr("reader.resumeTitle"), "reader-resume-title"));
        text.add(Dom.span(Ui.fmt("reader.resumeBody",
                Map.of("page", resumePage, "total", totalPages)), "chae-meta"));
        banner.add(text);
        Div actions = Dom.div("reader-resume-actions");
        Button continueButton = new Button(Ui.fmt("reader.resumeContinue",
                Map.of("page", resumePage)), event -> {
                    int page = resumePage;
                    resumeDismissed = true;
                    resumePage = null;
                    currentPage = page;
                    renderResume();
                    renderReaderArea();
                    persistProgress();
                    getElement().executeJs("window.chaeReader.scrollToPage($0)", page);
                });
        continueButton.addClassName("chae-button");
        Button startButton = new Button(Ui.tr("reader.resumeStart"), event -> {
            resumeDismissed = true;
            resumePage = null;
            currentPage = 1;
            renderResume();
            renderReaderArea();
            persistProgress();
        });
        startButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        startButton.addClassName("chae-button");
        actions.add(continueButton, startButton);
        banner.add(actions);
        resumeHost.add(banner);
    }

    private void renderReaderArea() {
        if (readerAreaHost == null) {
            return;
        }
        readerAreaHost.removeAll();
        Div surface = Dom.div("reader-surface", "chae-reader-surface");
        surface.setId("chae-reader-surface");
        getElement().setAttribute("data-reader-mode", layout);
        getElement().setAttribute("data-reader-direction", direction);

        if (chapter.images() == null || chapter.images().isEmpty()) {
            surface.add(Dom.p(Ui.tr("reader.noPages"), "reader-no-pages"));
            readerAreaHost.add(surface);
            return;
        }
        if ("vertical".equals(layout)) {
            surface.add(buildVerticalPages());
        } else {
            surface.add(buildPagedPage());
            surface.add(buildPrefetch());
        }
        readerAreaHost.add(surface);
        setupReaderJs();
        updateProgressLabel();
    }

    private Component buildVerticalPages() {
        Div pages = Dom.div("chae-reader-pages", "vertical");
        boolean first = true;
        for (ChapterImage image : chapter.images()) {
            pages.add(buildPage(image, first));
            first = false;
        }
        return pages;
    }

    private Div buildPage(ChapterImage image, boolean eager) {
        Div page = Dom.div("chae-reader-page");
        page.getElement().setAttribute("data-chae-page", String.valueOf(image.page()));
        page.getElement().setAttribute("id", "page-" + image.page());
        if (image.width() != null && image.height() != null && image.width() > 0 && image.height() > 0) {
            page.getElement().getStyle().set("aspect-ratio", image.width() + " / " + image.height());
        } else {
            page.getElement().getStyle().set("aspect-ratio", "3 / 4");
        }
        String src = imageSource(image);
        if (src == null) {
            page.add(Dom.p(Ui.tr("reader.pageError"), "chae-muted"));
        } else {
            Element img = new Element("img");
            img.setAttribute("src", src);
            img.setAttribute("data-chae-src", src);
            img.setAttribute("alt", Ui.fmt("reader.pageLabel", Map.of("page", image.page())));
            if (image.width() != null) {
                img.setAttribute("width", String.valueOf(image.width()));
            }
            if (image.height() != null) {
                img.setAttribute("height", String.valueOf(image.height()));
            }
            img.setAttribute("loading", eager ? "eager" : "lazy");
            img.setAttribute("fetchpriority", eager ? "high" : "auto");
            img.setAttribute("decoding", "async");
            img.setAttribute("class", "chae-reader-image");
            page.getElement().appendChild(img);

            Div error = Dom.div("chae-page-error");
            error.getElement().setAttribute("hidden", true);
            error.add(Dom.p(Ui.tr("reader.pageError"), "chae-muted"));
            Element retry = Dom.button(Ui.tr("reader.pageRetry"), "chae-button", "chae-retry");
            error.getElement().appendChild(retry);
            page.add(error);
        }
        return page;
    }

    private Component buildPagedPage() {
        ChapterImage image = chapter.images().get(Math.max(0, Math.min(currentPage - 1,
                chapter.images().size() - 1)));
        Div wrapper = Dom.div("chae-paged-reader");
        wrapper.getElement().setAttribute("dir", "rtl".equals(direction) ? "rtl" : "ltr");
        wrapper.add(buildPage(image, true));
        wrapper.getElement().setAttribute("data-fit", fit);
        return wrapper;
    }

    private Component buildPrefetch() {
        Div host = Dom.div("chae-prefetch");
        Preferences prefs = UiState.get().preferences();
        int prefetch = prefs.effectivePrefetch();
        if (prefetch <= 0 || !"paged".equals(layout)) {
            return host;
        }
        for (int offset = 1; offset <= prefetch; offset++) {
            int index = currentPage + offset - 1;
            if (index >= chapter.images().size()) {
                break;
            }
            String src = imageSource(chapter.images().get(index));
            if (src == null) {
                continue;
            }
            Element img = new Element("img");
            img.setAttribute("src", src);
            img.setAttribute("alt", "");
            img.setAttribute("loading", "eager");
            img.setAttribute("aria-hidden", "true");
            host.getElement().appendChild(img);
        }
        return host;
    }

    private void setupReaderJs() {
        getElement().executeJs("delete this.dataset.chaeObserverReady;"
                + "window.chaeReader.setupPageErrors(this);"
                + "window.chaeReader.observePages(this);"
                + "window.chaeReader.setupKeyboard(this);"
                + "window.chaeReader.setupChrome(this);"
                + "window.chaeReader.enablePinchZoom(this, $0);"
                + "window.chaeReader.setZoom(window.chaeReader.pinch.zoom);",
                UiState.get().preferences().pinchZoom());
    }

    private String imageSource(ChapterImage image) {
        Preferences prefs = UiState.get().preferences();
        String src = prefs.dataSaver() && image.lowResUrl() != null && !image.lowResUrl().isEmpty()
                ? image.lowResUrl() : image.url();
        return Dom.isImageProxyPath(src) ? src : null;
    }

    private void updateProgressLabel() {
        if (progressLabel != null) {
            progressLabel.setText(pageProgressText());
        }
    }

    private void persistProgress() {
        if (!progressLoaded || (!resumeDismissed && resumePage != null)) {
            return;
        }
        UiState.get().saveProgress(new ProgressRecord(chapterId, seriesId,
                LibraryRecord.chapterNumberText(chapter.number()), currentPage,
                Math.max(totalPages, 0), System.currentTimeMillis()));
    }

    @ClientCallable
    public void pageVisible(int page) {
        if (page < 1 || (totalPages > 0 && page > totalPages)) {
            return;
        }
        if (page == currentPage) {
            return;
        }
        currentPage = page;
        updateProgressLabel();
        persistProgress();
    }

    @ClientCallable
    public void autoScrollEvent(String event) {
        if ("end".equals(event)) {
            autoScrollState = "idle";
            showNotice(Ui.tr("reader.autoScrollStopped"));
        } else if ("stopped".equals(event)) {
            autoScrollState = "idle";
        } else {
            autoScrollState = "paused";
            showNotice(Ui.tr("reader.autoScrollPaused"));
        }
    }

    private void showNotice(String text) {
        if (noticeLabel != null) {
            noticeLabel.setText(text);
            noticeLabel.setVisible(true);
        }
    }

    @ClientCallable
    public void nextPage() {
        if (!"paged".equals(layout)) {
            return;
        }
        if (currentPage < totalPages) {
            currentPage++;
            renderReaderArea();
            persistProgress();
        } else if (chapter.next() != null) {
            gotoChapter(chapter.next().id());
        }
    }

    @ClientCallable
    public void previousPage() {
        if (!"paged".equals(layout)) {
            return;
        }
        if (currentPage > 1) {
            currentPage--;
            renderReaderArea();
            persistProgress();
        } else if (chapter.previous() != null) {
            gotoChapter(chapter.previous().id());
        }
    }

    @ClientCallable
    public void firstPage() {
        skipToPage(1);
    }

    @ClientCallable
    public void lastPage() {
        skipToPage(Math.max(1, totalPages));
    }

    private void gotoChapter(String id) {
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.getPage().setLocation("/reader/" + seriesId + "/" + id);
        }
    }

    private void openControls() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Ui.tr("reader.layout"));
        dialog.add(Dom.p(Ui.tr("settings.readerDescription"), "chae-muted"));
        Div body = Dom.div("reader-controls");
        Preferences prefs = UiState.get().preferences();

        Map<String, String> layouts = new LinkedHashMap<>();
        layouts.put("vertical", Ui.tr("reader.vertical"));
        layouts.put("paged", Ui.tr("reader.paged"));
        Select<String> layoutSelect = select(layouts, layout, value -> {
            layout = value;
            currentPage = 1;
            dialog.close();
            renderReaderArea();
        });

        Map<String, String> fits = new LinkedHashMap<>();
        fits.put("width", Ui.tr("reader.fitWidth"));
        fits.put("height", Ui.tr("reader.fitHeight"));
        Select<String> fitSelect = select(fits, fit, value -> {
            fit = value;
            dialog.close();
            renderReaderArea();
        });
        fitSelect.setEnabled("paged".equals(layout));

        Map<String, String> directions = new LinkedHashMap<>();
        directions.put("ltr", Ui.tr("reader.ltr"));
        directions.put("rtl", Ui.tr("reader.rtl"));
        Select<String> directionSelect = select(directions, direction, value -> {
            direction = value;
            dialog.close();
            renderReaderArea();
        });
        directionSelect.setEnabled("paged".equals(layout));

        body.add(layoutSelect, fitSelect, directionSelect);

        IntegerSlider speed = new IntegerSlider();
        speed.setMin(20);
        speed.setMax(240);
        speed.setStep(10);
        speed.setValue(prefs.autoScrollSpeed());
        speed.setWidth("14rem");
        speed.addValueChangeListener(event -> {
            Integer value = event.getValue();
            if (value != null) {
                UiState.get().setPreferences(UiState.get().preferences()
                        .withAutoScrollSpeed(value), false);
                getElement().executeJs("window.chaeReader.setSpeed($0)", value);
            }
        });
        Div speedRow = Dom.div("reader-control-row");
        speedRow.add(Dom.span(Ui.tr("reader.speed"), "setting-title"), speed);
        body.add(speedRow);

        if ("vertical".equals(layout)) {
            Div autoRow = Dom.div("reader-control-row");
            autoRow.add(Dom.span(Ui.tr("reader.autoScroll"), "setting-title"));
            Div autoActions = Dom.div("reader-auto-actions");
            int speedValue = prefs.autoScrollSpeed();
            if (!"running".equals(autoScrollState)) {
                Button start = new Button("paused".equals(autoScrollState)
                        ? Ui.tr("reader.resume") : Ui.tr("reader.start"), event -> {
                            autoScrollState = "running";
                            Element root = getElement();
                            root.executeJs("window.chaeReader.resumeAutoScroll(this, $0)", speedValue);
                            dialog.close();
                        });
                start.addClassName("chae-button");
                autoActions.add(start);
            }
            if ("running".equals(autoScrollState)) {
                Button pause = new Button(Ui.tr("reader.pause"), event -> {
                    getElement().executeJs("window.chaeReader.pauseAutoScroll(this)");
                    dialog.close();
                });
                pause.addClassName("chae-button");
                autoActions.add(pause);
            }
            Button stop = new Button(Ui.tr("reader.stop"), event -> {
                getElement().executeJs("window.chaeReader.stopAutoScroll(this)");
                autoScrollState = "idle";
                dialog.close();
            });
            stop.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            stop.addClassName("chae-button");
            autoActions.add(stop);
            autoRow.add(autoActions);
            body.add(autoRow);
        }

        Checkbox pinch = new Checkbox(Ui.tr("reader.pinchZoom"), prefs.pinchZoom());
        pinch.addValueChangeListener(event -> {
            boolean enabled = Boolean.TRUE.equals(event.getValue());
            UiState.get().setPreferences(UiState.get().preferences().withPinchZoom(enabled));
        });
        body.add(pinch);

        Div zoomRow = Dom.div("reader-control-row");
        zoomRow.add(Dom.span(Ui.tr("reader.pinchZoom"), "setting-title"));
        Div zoomActions = Dom.div("reader-auto-actions");
        Button out = new Button(Ui.tr("reader.zoomOut"),
                event -> getElement().executeJs("window.chaeReader.zoomBy(-0.25)"));
        Button in = new Button(Ui.tr("reader.zoomIn"),
                event -> getElement().executeJs("window.chaeReader.zoomBy(0.25)"));
        Button reset = new Button(Ui.tr("reader.zoomReset"),
                event -> getElement().executeJs("window.chaeReader.resetZoom()"));
        Span zoomLabel = Dom.span("100%", "chae-meta");
        zoomLabel.setId("chae-zoom-label");
        out.addClassName("chae-button");
        in.addClassName("chae-button");
        reset.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        reset.addClassName("chae-button");
        zoomActions.add(out, in, reset, zoomLabel);
        zoomRow.add(zoomActions);
        body.add(zoomRow);

        Checkbox dataSaver = new Checkbox(Ui.tr("common.dataSaver"), prefs.dataSaver());
        dataSaver.addValueChangeListener(event ->
                UiState.get().setPreferences(UiState.get().preferences()
                        .withDataSaver(Boolean.TRUE.equals(event.getValue()))));
        body.add(dataSaver);

        Div footerActions = Dom.div("reader-control-footer");
        Button help = new Button(Ui.tr("reader.shortcuts"), event -> {
            dialog.close();
            openShortcuts();
        });
        help.addClassName("chae-button");
        Button close = new Button(Ui.tr("common.close"), event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        close.addClassName("chae-button");
        footerActions.add(help, close);
        body.add(footerActions);
        dialog.add(body);
        dialog.open();
    }

    private <T> Select<T> select(Map<T, String> options, T current, java.util.function.Consumer<T> onChange) {
        Select<T> select = new Select<>();
        List<T> items = new ArrayList<>(options.keySet());
        select.setItems(items);
        select.setItemLabelGenerator(item -> options.getOrDefault(item, String.valueOf(item)));
        select.setValue(options.containsKey(current) ? current : (items.isEmpty() ? null : items.get(0)));
        select.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                onChange.accept(event.getValue());
            }
        });
        return select;
    }

    private void openShortcuts() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Ui.tr("reader.shortcutsTitle"));
        dialog.add(Dom.p(Ui.tr("reader.help"), "chae-muted"));
        Div list = Dom.div("shortcut-list");
        addShortcut(list, Ui.tr("reader.keyNextPage"), "PageDown", "Space");
        addShortcut(list, Ui.tr("reader.keyPreviousPage"), "PageUp");
        addShortcut(list, Ui.tr("reader.keyScroll"), "←", "→", "Home", "End");
        addShortcut(list, Ui.tr("reader.keyZoomIn"), "+", "-", "0");
        addShortcut(list, Ui.tr("reader.keyClose"), "Escape");
        dialog.add(list);
        Button close = new Button(Ui.tr("common.close"), event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        dialog.getFooter().add(close);
        dialog.open();
    }

    private void addShortcut(Div host, String label, String... keys) {
        Div row = Dom.div("shortcut-row");
        row.add(Dom.span(label, "shortcut-label"));
        Div keyHost = Dom.div("shortcut-keys");
        for (String key : keys) {
            keyHost.add(Dom.span(key, "kbd"));
        }
        row.add(keyHost);
        host.add(row);
    }
}
