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
        Div toolbar = Dom.div("reader-toolbar");
        Div inner = Dom.div("reader-toolbar-inner");
        Anchor back = new Anchor("/series/" + seriesId, Ui.tr("reader.backToSeries"));
        back.addClassName("reader-back-link");
        inner.add(back);

        Div titleBlock = Dom.div("reader-title");
        String seriesTitle = series != null && series.title() != null
                ? series.title() : Ui.tr("reader.chapterUntitled");
        Span title = Dom.span(seriesTitle + " · " + Ui.readerChapterLabel(chapter.number()),
                "reader-title-main");
        titleBlock.add(title);
        if (chapter.title() != null && !chapter.title().isEmpty()) {
            titleBlock.add(Dom.span(chapter.title(), "chae-meta"));
        }
        inner.add(titleBlock);

        progressLabel = Dom.span(pageProgressText(), "reader-progress");
        inner.add(progressLabel);

        Div actions = Dom.div("reader-toolbar-actions");
        if (chapter.previous() != null) {
            actions.add(new Anchor("/reader/" + seriesId + "/" + chapter.previous().id(),
                    Ui.tr("reader.previousChapter")));
        } else {
            Span disabled = Dom.span(Ui.tr("reader.previousChapter"), "chae-disabled");
            actions.add(disabled);
        }
        if (chapter.next() != null) {
            actions.add(new Anchor("/reader/" + seriesId + "/" + chapter.next().id(),
                    Ui.tr("reader.nextChapter")));
        } else {
            actions.add(Dom.span(Ui.tr("reader.nextChapter"), "chae-disabled"));
        }
        Button controls = new Button(Ui.tr("reader.controls"), event -> openControls());
        controls.addClassName("chae-button");
        actions.add(controls);
        Button shortcuts = new Button(Ui.tr("reader.shortcuts"), event -> openShortcuts());
        shortcuts.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        shortcuts.addClassName("chae-button");
        actions.add(shortcuts);
        inner.add(actions);
        toolbar.add(inner);
        return toolbar;
    }

    private String pageProgressText() {
        return Ui.fmt("reader.pageProgress",
                Map.of("page", currentPage, "total", Math.max(totalPages, 0)));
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
            surface.add(buildPagedControls());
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

    private Component buildPagedControls() {
        Div controls = Dom.div("paged-controls", "container-content");
        Button previous = new Button(Ui.tr("reader.keyPreviousPage"), event -> previousPage());
        previous.addClassName("chae-button");
        previous.setEnabled(currentPage > 1 || chapter.previous() != null);
        controls.add(previous);
        controls.add(Dom.span(pageProgressText(), "chae-meta"));

        Button next;
        if (chapter.next() != null && currentPage >= totalPages) {
            next = new Button(Ui.tr("reader.nextChapter"), event -> gotoChapter(chapter.next().id()));
        } else {
            next = new Button(Ui.tr("reader.keyNextPage"), event -> nextPage());
            next.setEnabled(currentPage < totalPages);
        }
        next.addClassName("chae-button");
        controls.add(next);
        return controls;
    }

    private void setupReaderJs() {
        getElement().executeJs("delete this.dataset.chaeObserverReady;"
                + "window.chaeReader.setupPageErrors(this);"
                + "window.chaeReader.observePages(this);"
                + "window.chaeReader.setupKeyboard(this);"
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
        currentPage = 1;
        renderReaderArea();
        persistProgress();
    }

    @ClientCallable
    public void lastPage() {
        currentPage = Math.max(1, totalPages);
        renderReaderArea();
        persistProgress();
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
